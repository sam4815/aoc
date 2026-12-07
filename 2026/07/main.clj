(ns main
  (:require [clojure.string :as str]))

(def start-time (System/currentTimeMillis))

(defn parse-instruction [string]
  (let [locations (re-seq #"[A-Z]+" string) [x y] (map Integer/parseInt (re-seq #"-?\d+" string))]
    (condp re-find string
      #"is at" [{ :kind :at :target (first locations) :offset [x y] }]
      #"from" [{ :kind :from :target (first locations) :reference (last locations) :offset [x y] }
               { :kind :from :target (last locations) :reference (first locations) :offset [(- x) (- y)] }]
      #"between" [{ :kind :between :target (first locations) :references (rest locations) }
                  { :kind :start :target (second locations) :middle (first locations) :end (last locations) }
                  { :kind :start :target (last locations) :middle (first locations) :end (second locations) }])))

(defn add-offset [[x y] [dx dy]]
  [(+ x dx) (+ y dy)])

(defn find-between [references]
  (let [[[x1 y1] [x2 y2]] (sort-by first references)
        x-diff (- x2 x1) y-diff (- y2 y1)]
    [(+ x1 (/ x-diff 2)) (+ y1 (/ y-diff 2))]))

(defn find-start [[x1 y1] [x2 y2]]
  (let [x-diff (- x2 x1) y-diff (- y2 y1)]
    [(- x1 x-diff) (- y1 y-diff)]))

(defn get-combos [betweens]
  (for [[i x] (map-indexed vector betweens)
        [j y] (map-indexed vector betweens)
        :when (< i j)]
    [x y]))

(defn find-between-match [[a b]]
  (let [[c d] (get a :references)
        [e f] (get b :references)]
    (if (= c e) [{ :kind :equal :target d :reference f } { :kind :equal :target f :reference d }]
      (if (= c f) [{ :kind :equal :target d :reference e } { :kind :equal :target e :reference d }]
        (if (= d e) [{ :kind :equal :target c :reference f } { :kind :equal :target f :reference c }]
          (if (= d f) [{ :kind :equal :target c :reference e } { :kind :equal :target e :reference c }]))))))

(defn find-start-match [[a b]]
  (if (= (get a :end) (get b :end))
    [{ :kind :equal :target (get a :middle) :reference (get b :middle) }
     { :kind :equal :target (get b :middle) :reference (get a :middle) }]
    (if (= (get a :middle) (get b :middle))
      [{ :kind :equal :target (get a :end) :reference (get b :end) }
       { :kind :equal :target (get b :end) :reference (get a :end) }])))

(defn find-from-match [[a b]]
  (if (= (get a :offset) (get b :offset))
    [{ :kind :equal :target (get a :reference) :reference (get b :reference) }
     { :kind :equal :target (get b :reference) :reference (get a :reference) }]))


(def instructions (->> (str/split-lines (str/trim (slurp "input.txt")))
                       (map parse-instruction)
                       flatten
                       (reduce (fn [acc instruction] (assoc acc (get instruction :target)
                                                            (conj (get acc (get instruction :target) []) instruction)))
                               {})))

(def equivalents (->> (map (fn [[target instructions]] (filter #(= (get % :kind) :between) instructions)) instructions)
                      (filter (fn [betweens] (>= (count betweens) 2)))
                      (map get-combos)
                      (map #(map find-between-match %))
                      flatten
                      distinct
                      (filter #(some? %))))

(defn get-offsets [source_id]
 (let [froms (filter #(= (get % :kind) :from) (get instructions source_id))]
    (map :offset froms)))

(defn get-first-from [source_id]
  (let [froms (filter #(= (get % :kind) :from) (get instructions source_id))]
      (first  froms)))

(defn find-offset [source_id offset]
  (let [froms (filter #(= (get % :kind) :from) (get instructions source_id))]
    (first (filter #(= (get % :offset) offset) froms))))

(defn count-froms [source_id]
 (let [froms (filter #(= (get % :kind) :from) (get instructions source_id))]
   (count froms)))

(def betweens (->> (map (fn [[target instructions]] (filter #(= (get % :kind) :between) instructions)) instructions)
                        (filter (fn [betweens] (>= (count betweens) 1)))
                        flatten
                        (map (fn [{:keys [target references]}]
                               (let [[a b] (sort-by count-froms references)
                                     matching (if (= 1 (count-froms a)) (find-offset b (first (get-offsets a))))]
                                 (if matching [target (get (get-first-from a) :reference) (get matching :reference) (get matching :offset)]))))
                        (filter #(some? %))))

(def more-offsets (->> (map (fn [[target instructions]] (filter #(= (get % :kind) :between) instructions)) instructions)
                       (filter (fn [betweens] (>= (count betweens) 1)))
                       flatten
                       (map (fn [{:keys [target references]}]
                              (let [matches (map (fn [[replacement a b offset]]
                                                      (if (= (sort (vec references)) (sort [a b]))
                                                        [{:kind :from :target replacement :reference target :offset offset}
                                                         {:kind :from :target target :reference replacement
                                                          :offset [(- (first offset)) (- (second offset))]}]))
                                                    betweens)]
                                (if matches matches))))
                       flatten
                        (filter #(some? %))))

(def equivs (->> (map (fn [[target instructions]] (filter #(= (get % :kind) :start) instructions)) instructions)
                 (filter (fn [betweens] (>= (count betweens) 2)))
                 (map get-combos)
                 (map #(map find-start-match %))
                 flatten
                 distinct
                 (filter #(some? %))))

(def eqs (->> (map (fn [[target instructions]] (filter #(= (get % :kind) :from) instructions)) instructions)
              (filter (fn [betweens] (>= (count betweens) 2)))
              (map get-combos)
              (map #(map find-from-match %))
              flatten
              distinct
              (filter #(some? %))))

(def combined (reduce (fn [acc instruction] (assoc acc (get instruction :target)
                                                   (conj (get acc (get instruction :target [])) instruction)))
                      instructions
                      (concat eqs equivs equivalents more-offsets)))


(defn find-locations [instructions located]
  (reduce (fn [located {:keys [kind target offset reference references middle end]}]
            (case kind
              :at (assoc located target offset)
              :from (if (contains? located reference)
                      (assoc located target (add-offset (get located reference) offset))
                      located)
              :equal (if (contains? located reference)
                       (assoc located target (get located reference))
                       located)
              :between (if (and (contains? located (first references)) (contains? located (last references)))
                         (assoc located target (find-between (map #(get located %) references)))
                         located)
              :start (if (and (contains? located middle) (contains? located end))
                       (assoc located target (find-start (get located middle) (get located end)))
                       located)))
          located
          instructions))

(defn find-location [id]
  (loop [located {}]
    (if (contains? located id)
      (get located id)
      (let [limited (sort-by :target (apply concat (vals (filter (fn [[a b]] (not (contains? located a))) combined))))
            next-located (find-locations limited located)
            new-locations (remove (set (keys located)) (keys next-located))
            te (map (fn [ins] (update-vals ins (fn [a]
                                                 (if (contains? located a)
                                                  (str a " (MATCHED)" (str/join "," (get located a)))
                                                  (if (seq? a)
                                                    (map #(if (contains? located %)
                                                            (str % " (MATCHED)" (str/join "," (get located %)))
                                                            %)
                                                         a) a))))) limited)]
        (if (= (count located) (count next-located)) nil
          (recur next-located))))))

(println (format "The location of the shovel is %s." (str/join "," (find-location "SHOVEL"))))
(println (format "The location of X is %s." (str/join "," (find-location "X"))))
(println (format "Solution generated in %.3fs." (float (/ (- (System/currentTimeMillis) start-time) 1000))))

