(ns main
  (:require [clojure.string :as str]
            [clojure.math :as math]))

(def start-time (System/currentTimeMillis))

(def coordinates (->> (str/split (str/trim (slurp "input.txt")) #"\n")
                      (mapv (fn [line] (vec line)))
                      (map-indexed (fn [i line]
                                     (filter some? (map-indexed (fn [j cell] (if (= \# cell) [i j])) line))))
                      (apply concat)
                      vec))

(def coordinate-map (reduce (fn [acc [i j]] (assoc-in acc [i j] true)) {} coordinates))

(defn is-square? [[a b] [c d]]
  (and (= (- c a) (- d b))
       (get (get coordinate-map a) d)
       (get (get coordinate-map c) b)))

(defn count-squares [[a b] coord]
  (reduce + (map (fn [[c d]]
                   (if (and (< a c) (< b d) (is-square? [a b] [c d])) 1 0)) coord)))

(defn distance [[a b] [c d]]
  (+ (math/pow (- a c) 2)
                (math/pow (- b d) 2)))

(defn is-rotated-square? [[a b] [c d]]
  (let [x-dis (/ (- c a) 2) y-dis (/ (- d b) 2)
        x-mid (+ a x-dis) y-mid (+ b y-dis)
        e (- x-mid y-dis) f (+ y-mid x-dis)
        g (+ x-mid y-dis) h (- y-mid x-dis)]
  (and (not (is-square? [a b] [c d]))
       (= (distance [a b] [e f]) (distance [a b] [g h]))
       (get (get coordinate-map e) f)
       (get (get coordinate-map g) h))))

(defn count-rotated-squares [[a b] coord]
  (reduce + (map (fn [[c d]]
                   (if (and (<= a c) (< b d) (is-rotated-square? [a b] [c d])) 1 0)) coord)))

(def square-counts (map-indexed (fn [i curr] (count-squares curr (subvec coordinates i))) coordinates))
(def rotated-square-counts (map-indexed (fn [i curr] (count-rotated-squares curr (subvec coordinates i))) coordinates))

(def total (reduce + square-counts))
(def total-rotated (reduce + rotated-square-counts))

(println (format "Ignoring rotations, the map contains %d squares." total))
(println (format "Including rotations, the map contains %d squares." (+ total total-rotated)))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

