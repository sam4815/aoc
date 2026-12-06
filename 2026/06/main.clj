(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def lights (->> (str/split (str/trim (slurp "input.txt")) #"\n")
                 (map #(map Integer/parseInt (re-seq #"\d+" %)))
                 (reduce (fn [outer [a & other]]
                           (reduce
                             (fn [inner b]
                               (assoc (assoc inner b (conj (get inner b []) a)) a (conj (get inner a []) b)))
                             outer
                             other))
                         {})))

(def corners (filter #(= 2 (count (val %))) lights))

(defn permutations [corners]
  (if (empty? corners) '(())
    (for [x corners y (permutations (remove #{x} corners))]
      (cons x y))))

(defn count-steps [lights start]
  (loop [queue [{ :light start :steps 0 }] seen {}]
    (if (empty? queue) seen
      (let [{:keys [light steps]} (first queue)]
        (if (>= steps (get seen light Integer/MAX_VALUE))
          (recur (rest queue) seen)
          (recur (concat (rest queue)
                         (map (fn [l] { :light l :steps (inc steps)}) (get lights light)))
                 (assoc seen light steps)))))))

(def corner-steps (map #(count-steps lights (key %)) corners))
(def minimum-steps (apply merge-with min corner-steps))
(def grid-size (apply max (vals minimum-steps)))

(defn get-grid [[bl br tl tr]]
  (let [coords (for [x (range (inc grid-size)) y (range (inc grid-size))] [x y]) candidates (keys bl)]
    (reduce (fn [grid [x y]]
              (assoc grid (first (filter (fn [light]
                                           (and (= (+ x y) (get bl light))
                                                (= (+ (- grid-size x) y) (get br light))
                                                (= (+ x (- grid-size y)) (get tl light))
                                                (= (+ (- grid-size x) (- grid-size y)) (get tr light))))
                                         candidates)) [x y]))
            {}
            coords)))

(def grids (filter #(= (count (keys %)) (count (keys lights))) (map get-grid (permutations corner-steps))))

(def adjusted-grids (map (fn [grid]
                           (let [[x1 y1] (get grid 1)
                                 [x-offset y-offset] [(- 47 x1) (- 30 y1)]]
                             (update-vals grid (fn [[x y]] [(+ x x-offset) (+ y y-offset)]))))
                         grids))

(def correct-grid (first (filter (fn [grid]
                                   (let [[x2 y2] (get grid 2)
                                         [x3 y3] (get grid 3)]
                                     (and (= x2 29) (= y2 59) (= x3 56) (= y3 35))))
                                 adjusted-grids)))

(println (format "The middle of the grid is %d." (key (apply max-key val minimum-steps))))
(println (format "The 2026 light is located at %s." (str/join "," (get correct-grid 2026))))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

