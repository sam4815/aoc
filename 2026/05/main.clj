(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(def buttons (conj (map (comp str/join drop-last rest) (str/split (str/trim (slurp "input.txt")) #" ")) ""))

(defn octal [value]
  (let [decimal (Integer/parseInt (apply str value))]
    (vec (Integer/toOctalString decimal))))

(defn multiply [value mult]
  (vec (str (* (Integer/parseInt (subs mult 1)) (Integer/parseInt (apply str value))))))

(defn divide [value divisor]
  (vec (str (quot (Integer/parseInt (apply str value)) (Integer/parseInt (subs divisor 1))))))

(defn substitute [value button]
  (let [a (first button) b (last button)]
    (mapv #(if (= a %) b %) value)))

(defn press [value button]
  (let [output (condp re-find button
                 #"bksp" (if (= (count value) 1) [\0] (vec (drop-last value)))
                 #"oct" (octal value)
                 #"\*\d" (multiply value button)
                 #"/\d" (divide value button)
                 #"\d->\d" (substitute value button)
                 #"\d" (if (= value [\0]) (vec button) (concat value (vec button)))
                 #"" value)]
    (if (> (count output) 4) value output)))

(defn find-combos [buttons max-presses]
  (loop [queue (conj clojure.lang.PersistentQueue/EMPTY {:value [\0] :presses 0}) seen #{}]
    (if (empty? queue) seen
      (let [{:keys [value presses]} (peek queue)]
        (if (or (get seen value) (= presses max-presses))
          (recur (pop queue) (conj seen value))
          (recur (into queue (map (fn [button] {:value (press value button) :presses (inc presses)}) buttons))
                 (conj seen value)))))))

(defn sum-distinct [seen]
  (reduce + (map (comp Integer/parseInt str/join) seen)))

(println (format "The sum of every possible number within 3 button presses is %d." (sum-distinct (find-combos buttons 3))))
(println (format "The sum of every possible number is %d." (sum-distinct (find-combos buttons 100))))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

