(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def seed (str/trim (re-find #"\w+\n" (slurp "input.txt"))))
(def numbers (map Integer/parseInt (re-seq #"\d+" (slurp "input.txt"))))

(def start (first numbers))
(def true-start (+ 100000000000000 start))
(def length (second numbers))

(defn find-dest-index [src-index seed]
  (let [sum (/ (*' (dec src-index) src-index) 2)]
    (+' sum (count seed) 1)))

(defn find-src-index [dest-index seed]
  (let [S (*' 2 (-' dest-index (count seed) 1))
        radical (Math/sqrt (+ 1 (* 4 S)))
        result (/ (inc radical) 2)]
      (let [floor (Math/floor result)
            nearest (find-dest-index floor seed)
            difference (- dest-index nearest)]
    (int (+ floor (- (dec floor) difference))))))

(defn find-original-index [index seed]
  (loop [i index]
    (if (<= i (count seed)) i
      (recur (find-src-index i seed)))))

(defn find-password [start length seed]
  (let [indices (range start (+ start length))]
    (apply str (map (fn [i] (get seed (dec (find-original-index i seed)))) indices))))

(println (format "The password is %s." (find-password start length seed)))
(println (format "The new password is %s." (find-password true-start length seed)))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

