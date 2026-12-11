(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def grid (mapv vec (str/split-lines (str/trim (slurp "input.txt")))))

(def allows-top (set [\| \7 \F \.]))
(def allows-right (set [\- \7 \J \.]))
(def allows-bottom (set [\| \J \L \.]))
(def allows-left (set [\- \L \F \.]))
(def forces-top (set [\| \7 \F]))
(def forces-right (set [\- \7 \J]))
(def forces-bottom (set [\| \J \L]))
(def forces-left (set [\- \L \F]))

(defn get-print-time [mainboard]
  (reduce + (map-indexed (fn [y row]
                           (reduce + (map-indexed (fn [x cell]           
                                                    (let [base (case cell \| 2 \- 3 \F 5 \7 7 \L 11 \J 13 0)]
                                                      (* base (+ 1 (* 1000 x) y))))
                                                  row))) mainboard)))

(defn find-damaged [grid]
  (filter some? (apply concat (map-indexed (fn [y row]
                                             (map-indexed (fn [x cell] (if (= cell \.) [x y \.])) row)) grid))))

(defn get-cell [grid [x y]]
  (get (get grid y []) x \#))

(defn get-adjacent [grid [x y]]
  (let [adjacent { :left [(dec x) y] :top [x (dec y)] :right [(inc x) y] :bottom [x (inc y)] }]
    (update-vals adjacent (fn [[i j]] [i j (get-cell grid [i j])]))))

(defn find-candidates [grid [x y]]
  (let [{:keys [left bottom right top]} (get-adjacent grid [x y])
        [[_ _ left-val] [_ _ bottom-val] [_ _ right-val] [_ _ top-val]] [left bottom right top]]
    (filter #(some? %) [(if (and (contains? allows-left left-val) (contains? allows-bottom bottom-val)
                                 (not (contains? forces-top top-val)) (not (contains? forces-right right-val))) \7)
                        (if (and (contains? allows-left left-val) (contains? allows-top top-val)
                                 (not (contains? forces-bottom bottom-val)) (not (contains? forces-right right-val))) \J)
                        (if (and (contains? allows-right right-val) (contains? allows-top top-val)
                                 (not (contains? forces-bottom bottom-val)) (not (contains? forces-left left-val))) \L)
                        (if (and (contains? allows-right right-val) (contains? allows-bottom bottom-val)
                                 (not (contains? forces-top top-val)) (not (contains? forces-left left-val))) \F)
                        (if (and (contains? allows-top top-val) (contains? allows-bottom bottom-val)
                                 (not (contains? forces-left left-val)) (not (contains? forces-right right-val))) \|)
                        (if (and (contains? allows-left left-val) (contains? allows-right right-val)
                                 (not (contains? forces-top top-val)) (not (contains? forces-bottom bottom-val))) \-)])))

(defn get-direction [character]
  (case character \L :left \F :left \- :left \| :up \J :down \7 :right))

(defn get-possible-directions [character]
  (case character \L [:down :left] \F [:up :left] \J [:down :right] \7 [:up :right] \- [:left :right] \| [:up :down]))

(defn get-next-direction [character direction]
  (case [character direction]
    [\L :down] :right [\L :left] :up
    [\F :left] :down [\F :up] :right
    [\J :down] :left [\J :right] :up
    [\7 :up] :left [\7 :right] :down
    [\- :left] :left [\- :right] :right
    [\| :up] :up [\| :down] :down nil))

(defn get-next-move [[x y] direction]
  (case direction
    :down [x (inc y)]
    :right [(inc x) y]
    :left [(dec x) y]
    :up [x (dec y)]))

(defn find-loop [grid start]
  (loop [position start value (get-cell grid start) direction (get-direction value) visited []]
    (if (= \. value) nil 
      (if (and (not (empty? visited)) (= position start)) (count visited)
        (let [next-direction (get-next-direction value direction)
              next-position (get-next-move position next-direction)
              next-value (get-cell grid next-position)]
          (recur next-position next-value next-direction (conj visited position)))))))

(defn count-traces [grid]
  (reduce (fn [sum row] (+ sum (reduce (fn [sum-x cell] (+ sum-x (if (not= cell \#) 1 0))) 0 row))) 0 grid))

(defn count-empties [{:keys [grid]}]
  (reduce (fn [sum row] (+ sum (reduce (fn [sum-x cell] (+ sum-x (if (= cell \.) 1 0))) 0 row))) 0 grid))

(def memo-count-traces (memoize count-traces))

(defn is-broken-loop [grid start]
  (let [loopy (find-loop grid start)]
    (and loopy (< loopy (memo-count-traces grid)))))

(def memo-is-broken-loop (memoize is-broken-loop))

(defn find-tile [grid [x y]]
  (let [candidates (find-candidates grid [x y])]
    (if (= (count candidates) 1) (first candidates) nil)))

(defn good-grid [grid]
  (loop [index 0]
    (let [x (rem index (count (first grid))) y (quot index (count (first grid)))]
      (if (and (= x (dec (count (first grid)))) (= y (dec (count grid)))) true
        (if (and (= \. (get-cell grid [x y])) (empty? (find-candidates grid [x y]))) false (recur (inc index)))))))

(defn is-valid [{:keys [grid position]}]
  (let [[x y] (identity position)
        offsets (for [x (range -2 3) y (range -2 3)] [x y])
        diffs (map (fn [[offx offy]] [(+ x offx) (+ y offy)]) offsets)
        filtered (filter (fn [[x y]] (and (not= \# (get-cell grid [x y])) (not= \. (get-cell grid [x y])) (>= x 0) (>= y 0) (< x (count (first grid))) (< y (count grid)))) diffs)
        valid (and (nil? (first (filter #(memo-is-broken-loop grid %) filtered))) (good-grid grid))
        ]
    valid))

(defn find-next-damaged [grid [x y]]
  (loop [index (+ x (* y (count (first grid))))]
    (let [x (rem index (count (first grid))) y (quot index (count (first grid)))]
      (if (and (= x (dec (count (first grid)))) (= y (dec (count grid)))) nil
        (if (= \. (get-cell grid [x y])) [x y] (recur (inc index)))))))

(defn fill-grid [grid]
  (loop [queue (find-damaged grid) grid grid]
    (if (empty? queue) grid
      (let [[x y cell] (first queue)]
        (if (= (get-cell grid [x y]) \.)
          (let [match (find-tile grid [x y])]
            (if (some? match)
              (recur (concat (vals (get-adjacent grid [x y])) (rest queue)) (assoc grid y (assoc (get grid y) x match)))
              (recur (rest queue) grid)))
          (recur (rest queue) grid))))))

(defn fill-grid-backtrack [init-grid]
  (loop [queue [{ :position [0 0] :grid init-grid }]]
    (let [{:keys [position grid direction distance]} (first queue)
          next-position (find-next-damaged grid position)]
      (if (nil? next-position) grid
        (let [[x y] next-position
              candidates (map (fn [candidate] (do {:position next-position
                                                   :grid (fill-grid (assoc grid y (assoc (get grid y) x candidate)))}))
                              (find-candidates grid next-position))]
          (recur (sort-by count-empties (concat (rest queue) (filter is-valid candidates)))))))))

(def filled (fill-grid grid))
(def circuit (fill-grid-backtrack filled))

(println (format "The mainboard takes %d microseconds to print." (get-print-time filled)))
(println (format "The repaired mainboard takes %d microseconds to print." (get-print-time circuit)))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

