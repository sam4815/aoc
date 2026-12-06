(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def lights (->> (str/split (str/trim (slurp "input.txt")) #"\n")
                 (map #(map Integer/parseInt (re-seq #"\d+" %)))
                 (reduce (fn [g [a & bs]]
                           (reduce #(-> %
                                        (update %2 (fnil conj []) a)
                                        (update a (fnil conj []) %2))
                                   g bs))
                         {})))

(defn permutations [xs]
  (if (seq xs)
    (for [x xs, p (permutations (remove #{x} xs))] (cons x p))
    [[]]))

(defn count-steps [lights start]
  (loop [queue [{ :light start :steps 0 }] seen {}]
    (if (empty? queue) seen
      (let [{:keys [light steps]} (first queue)]
        (if (>= steps (get seen light Integer/MAX_VALUE))
          (recur (rest queue) seen)
          (recur (concat (rest queue)
                         (map (fn [l] { :light l :steps (inc steps)}) (get lights light)))
                 (assoc seen light steps)))))))

(defn get-grid [size [bl br tl tr]]
  (reduce (fn [grid light]
            (assoc grid light [(/ (+ (- (get bl light) (get br light)) size) 2)
                               (/ (+ (- (get bl light) (get tl light)) size) 2)]))
          {}
          (keys bl)))

(def corner-steps (map #(count-steps lights (key %))
                       (filter #(= 2 (count (val %))) lights)))

(def minimum-steps (apply merge-with min corner-steps))

(def grids (filter #(= (count (keys %)) (count (keys lights)))
                   (map (partial get-grid (apply max (vals minimum-steps))) (permutations corner-steps))))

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

