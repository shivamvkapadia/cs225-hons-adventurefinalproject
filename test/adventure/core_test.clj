(ns adventure.core-test
  (:require [clojure.test :refer [deftest testing is]]
            [adventure.core :as a]))

(defn run
  [state & lines]
  (binding [*out* (java.io.StringWriter.)]
    (reduce (fn [s line] (a/respond s (a/canonicalize line))) state lines)))

(deftest canonicalize-test
  (is (= [:go :north] (a/canonicalize "Go North!")))
  (is (= [:take :the :egg] (a/canonicalize "  take  the egg. "))))

(deftest go-test
  (testing "moving through an exit"
    (is (= :grue-pen
           (get-in (a/go a/init-state :south) [:adventurer :location]))))
  (testing "no exit that way"
    (is (= a/init-state
           (binding [*out* (java.io.StringWriter.)]
             (a/go a/init-state :east))))))

(deftest directions-test
  (is (= :hallway (get-in (run a/init-state "n") [:adventurer :location])))
  (is (= :hallway (get-in (run a/init-state "north") [:adventurer :location])))
  (is (= :hallway (get-in (run a/init-state "go north") [:adventurer :location])))
  (is (= :kitchen (get-in (run a/init-state "n" "w") [:adventurer :location])))
  (is (= :library (get-in (run a/init-state "n" "east") [:adventurer :location]))))

(deftest take-drop-test
  (let [s (run a/init-state "take the egg")]
    (is (contains? (get-in s [:adventurer :inventory]) :raw-egg))
    (is (not (contains? (get-in s [:rooms :foyer :contents]) :raw-egg)))
    (let [s2 (run s "drop egg")]
      (is (not (contains? (get-in s2 [:adventurer :inventory]) :raw-egg)))
      (is (contains? (get-in s2 [:rooms :foyer :contents]) :raw-egg)))))

(deftest cook-test
  (testing "need the pan"
    (let [s (run a/init-state "take egg" "n" "w" "cook egg")]
      (is (contains? (get-in s [:adventurer :inventory]) :raw-egg))))
  (testing "egg turns into a cooked egg"
    (let [s (run a/init-state "take egg" "n" "w" "n" "take pan" "s" "cook egg")]
      (is (contains? (get-in s [:adventurer :inventory]) :cooked-egg))
      (is (not (contains? (get-in s [:adventurer :inventory]) :raw-egg))))))

(deftest win-test
  (testing "raw egg doesn't win"
    (is (not (:done (run a/init-state "take egg" "s" "feed grue")))))
  (testing "cooked egg wins"
    (let [s (run a/init-state "take egg" "n" "w" "n" "take pan" "s" "cook egg"
                 "e" "s" "s" "feed the grue")]
      (is (:done s)))))

(deftest examine-test
  (is (re-find #"raw egg" (with-out-str (a/respond a/init-state [:examine :egg]))))
  (is (re-find #"freshly painted" (with-out-str (a/respond a/init-state [:look])))))
