(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def barcodes (str/split (str/trim (slurp "input.txt")) #"\n"))
(def single-barcode (str/join "" barcodes))

(defn extract [barcode]
  (filter some? (map-indexed (fn [i letter] (if (not= letter \?) [i letter])) barcode)))

(defn is-valid? [length positions]
  (first (reduce (fn [[valid tally] [i letter]]
                   (let [j (mod i length)]
                     (if (= letter (get tally j letter)) [valid (assoc tally j letter)] [false tally])))
                 [true {}]
                 positions)))

(defn find-min-valid [barcode]
  (let [positions (extract barcode)]
    (loop [i 1]
      (if (or (= i (count barcode)) (is-valid? i positions)) i
        (recur (inc i))))))

(println (format "The total number of required instructions is %d." (reduce + (map find-min-valid barcodes))))
(println (format "The number of instructions required for the single barcode is %d." (find-min-valid single-barcode)))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

