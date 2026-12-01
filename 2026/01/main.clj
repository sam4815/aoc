(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def ids (->> (str/split-lines (slurp "input.txt"))
              (mapv parse-long)
              frequencies
              (sort-by val)
              keys))

(println (format "The product of the 3 most common IDs is %d." (apply * (take-last 3 ids))))
(println (format "The product of the 3 lest common IDs is %d." (apply * (take 3 ids))))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

