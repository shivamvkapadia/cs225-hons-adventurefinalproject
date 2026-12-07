(ns adventure.core
  (:require [clojure.string :as str]
            [clojure.core.match :refer [match]]))

(def init-rooms
  {:foyer {:desc "The walls are freshly painted but do not have any pictures.  You get the feeling it was just created for a game or something.  A hallway is to the north and a dark doorway leads south."
           :title "in the foyer"
           :dir {:south :grue-pen
                 :north :hallway}
           :contents #{:raw-egg}}
   :grue-pen {:desc "It is very dark.  Something large is breathing in the corner.  It is a grue, and it sounds hungry.  The foyer is back north."
              :title "in the grue pen"
              :dir {:north :foyer}
              :contents #{}}
   :hallway {:desc "A long hallway with a creaky wooden floor.  The kitchen is to the west, the library is to the east, and a door to the north opens onto the garden.  The foyer is south."
             :title "in the hallway"
             :dir {:south :foyer
                   :west :kitchen
                   :east :library
                   :north :garden}
             :contents #{}}
   :kitchen {:desc "An old kitchen with a gas stove that still works.  It smells like someone made toast here a long time ago.  There is a pantry to the north and the hallway is east."
             :title "in the kitchen"
             :dir {:east :hallway
                   :north :pantry}
             :contents #{}}
   :pantry {:desc "Shelves full of empty jars and one dusty frying pan.  The kitchen is back south."
            :title "in the pantry"
            :dir {:south :kitchen}
            :contents #{:frying-pan}}
   :garden {:desc "An overgrown garden.  Weeds everywhere, but one flower is still blooming.  The hallway is south."
            :title "in the garden"
            :dir {:south :hallway}
            :contents #{:flower}}
   :library {:desc "Bookshelves go all the way up to the ceiling.  Most of the books are falling apart, but one cookbook on the table looks okay.  A small study is to the north and the hallway is west."
             :title "in the library"
             :dir {:west :hallway
                   :north :study}
             :contents #{:cookbook}}
   :study {:desc "A tiny room with a desk and a chair.  Someone left a note on the desk.  The library is south."
           :title "in the study"
           :dir {:south :library}
           :contents #{:note}}})

(def init-items
  {:raw-egg {:desc "This is a raw egg.  You probably want to cook it before eating it."
             :name "a raw egg"}
   :cooked-egg {:desc "A perfectly fried egg.  It smells really good."
                :name "a fried egg"}
   :frying-pan {:desc "A heavy iron frying pan.  Good for cooking things on a stove."
                :name "a frying pan"}
   :flower {:desc "A small yellow flower.  It doesn't do anything, but it's nice."
            :name "a flower"}
   :cookbook {:desc "The cookbook is open to a page that says: \"FRIED EGG: Put pan on stove.  Add egg.  Cook.\"  Someone wrote \"grues love these\" in the margin."
              :name "a cookbook"}
   :note {:desc "The note says: \"Whatever you do, don't go in the grue pen without a snack for it.\""
          :name "a note"}})

(def init-adventurer
  {:location :foyer
   :inventory #{}
   :tick 0
   :seen #{}})

(def init-state
  {:rooms init-rooms
   :items init-items
   :adventurer init-adventurer})

(defn canonicalize
  [input]
  (->> (str/split (str/lower-case input) #"[^a-z0-9]+")
       (remove str/blank?)
       (mapv keyword)))

(defn wrap [text]
  (->> (str/split text #"\s+")
       (reduce (fn [lines word]
                 (let [line (peek lines)]
                   (if (> (+ (count line) (count word) 1) 70)
                     (conj lines word)
                     (conj (pop lines) (if (empty? line) word (str line " " word))))))
               [""])
       (str/join "\n")))

(defn say [text]
  (println (wrap text)))

(defn here [state]
  (get-in state [:adventurer :location]))

(defn has-item? [state item]
  (contains? (get-in state [:adventurer :inventory]) item))

(defn item-name [state item]
  (get-in state [:items item :name]))

(defn find-item
  [state word]
  (let [room-items (get-in state [:rooms (here state) :contents])
        inv-items (get-in state [:adventurer :inventory])
        matches? (fn [item]
                   (or (= item word)
                       (some #(= (name word) %) (str/split (name item) #"-"))))]
    (first (filter matches? (concat inv-items room-items)))))

(defn status
  [state]
  (let [location (get-in state [:adventurer :location])
        room (get-in state [:rooms location])]
    (if (contains? (get-in state [:adventurer :seen]) location)
      (say (str "You are " (:title room) "."))
      (say (str "You are " (:title room) ". " (:desc room))))
    (when (seq (:contents room))
      (say (str "You see " (str/join ", " (map #(item-name state %) (:contents room))) ".")))
    (update-in state [:adventurer :seen] conj location)))

(defn go
  [state dir]
  (let [location (get-in state [:adventurer :location])
        dest (get-in state [:rooms location :dir dir])]
    (if (nil? dest)
      (do (println "You can't go that way.")
          state)
      (assoc-in state [:adventurer :location] dest))))

(defn look
  [state]
  (let [room (get-in state [:rooms (here state)])]
    (say (:desc room))
    (println (str "Exits: " (str/join ", " (map name (keys (:dir room)))) "."))
    state))

(defn examine
  [state word]
  (let [item (find-item state word)]
    (if item
      (say (get-in state [:items item :desc]))
      (println (str "You don't see any " (name word) " here.")))
    state))

(defn inventory [state]
  (let [items (get-in state [:adventurer :inventory])]
    (if (empty? items)
      (println "You aren't carrying anything.")
      (say (str "You are carrying: " (str/join ", " (map #(item-name state %) items)) ".")))
    state))

(defn take-item
  [state word]
  (let [item (find-item state word)
        location (here state)]
    (cond
      (nil? item) (do (println (str "There is no " (name word) " here.")) state)
      (has-item? state item) (do (println "You already have that.") state)
      :else (do (println (str "You take " (item-name state item) "."))
                (-> state
                    (update-in [:rooms location :contents] disj item)
                    (update-in [:adventurer :inventory] conj item))))))

(defn drop-item
  [state word]
  (let [item (find-item state word)
        location (here state)]
    (if (and item (has-item? state item))
      (do (println (str "You drop " (item-name state item) "."))
          (-> state
              (update-in [:adventurer :inventory] disj item)
              (update-in [:rooms location :contents] conj item)))
      (do (println (str "You aren't carrying any " (name word) "."))
          state))))

(defn cook
  [state]
  (cond
    (has-item? state :cooked-egg) (do (println "The egg is already cooked.") state)
    (not (has-item? state :raw-egg)) (do (println "You don't have anything to cook.") state)
    (not= (here state) :kitchen) (do (println "You need a stove to cook on.") state)
    (not (has-item? state :frying-pan)) (do (println "You need something to cook the egg in.") state)
    :else (do (say "You put the pan on the stove and fry the egg.  It smells amazing.")
              (-> state
                  (update-in [:adventurer :inventory] disj :raw-egg)
                  (update-in [:adventurer :inventory] conj :cooked-egg)))))

(defn feed-grue
  [state]
  (cond
    (not= (here state) :grue-pen) (do (println "There is no grue here.") state)
    (has-item? state :cooked-egg)
    (do (say "You hold out the fried egg.  The grue gobbles it up, burps, and falls fast asleep.")
        (println "You fed the grue!  You win!")
        (println (str "It took you " (inc (get-in state [:adventurer :tick])) " moves."))
        (-> state
            (update-in [:adventurer :inventory] disj :cooked-egg)
            (assoc :done true)))
    (has-item? state :raw-egg)
    (do (say "The grue sniffs the raw egg and looks offended.  Maybe cook it first.") state)
    :else (do (say "You have nothing to feed the grue.  It growls at you.") state)))

(defn help [state]
  (println "Commands: n, s, e, w (or north, go north, ...), look, examine egg,")
  (println "i (inventory), take egg, drop egg, cook egg, feed grue, quit")
  state)

(defn quit [state]
  (println "Goodbye!")
  (assoc state :done true))

(defn respond
  [state command]
  (let [command (vec (remove #{:the :a :an} command))]
    (match command
      [:n]               (go state :north)
      [:north]           (go state :north)
      [:go :north]       (go state :north)
      [:s]               (go state :south)
      [:south]           (go state :south)
      [:go :south]       (go state :south)
      [:e]               (go state :east)
      [:east]            (go state :east)
      [:go :east]        (go state :east)
      [:w]               (go state :west)
      [:west]            (go state :west)
      [:go :west]        (go state :west)
      [:look]            (look state)
      [:examine]         (look state)
      [:examine thing]   (examine state thing)
      [:look :at thing]  (examine state thing)
      [:x thing]         (examine state thing)
      [:i]               (inventory state)
      [:inventory]       (inventory state)
      [:take thing]      (take-item state thing)
      [:get thing]       (take-item state thing)
      [:drop thing]      (drop-item state thing)
      [:cook]            (cook state)
      [:cook _]          (cook state)
      [:fry _]           (cook state)
      [:feed :grue]      (feed-grue state)
      [:give :egg]       (feed-grue state)
      [:give :egg :to :grue] (feed-grue state)
      [:help]            (help state)
      [:quit]            (quit state)
      :else              (do (println "I don't understand.") state))))

(defn -main
  [& args]
  (println "Welcome to the adventure!")
  (println)
  (println "You wake up in an old house.  Somewhere to the south, a grue is growling.")
  (println "It sounds hungry.  Find it something to eat before it finds you.")
  (println)
  (println "How to play:")
  (println "  move with n, s, e, w (or north, go north, ...)")
  (println "  look around with look, check things with examine egg")
  (println "  pick things up with take egg, see what you have with i")
  (println "  type help to see all commands, quit to stop")
  (println)
  (loop [state init-state]
    (let [state (status state)
          _ (println "What do you want to do?")
          _ (print "> ")
          _ (flush)
          line (read-line)]
      (if (nil? line)
        (quit state)
        (let [new-state (respond state (canonicalize line))]
          (when-not (:done new-state)
            (recur (update-in new-state [:adventurer :tick] inc))))))))