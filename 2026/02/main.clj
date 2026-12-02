(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def colours {\r 6 \v 5 \b 4 \g 3 \y 2 \o 1})

(def program (vec (str/trim (slurp "input.txt"))))
(def sorted-program (sort-by colours > program))

(defn measure [[a b]]
  (if (= a b) 6
    (mod (- (get colours b) (get colours a)) 6)))

(defn find-distance [program]
  (->> (cons \r program)
       (partition 2 1)
       (map measure)
       (reduce +)))

(println (format "The robot travels a distance of %d." (find-distance program)))
(println (format "The maximum distance the robot can travel is %d." (find-distance sorted-program)))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

