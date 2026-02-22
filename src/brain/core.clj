(ns brain.core
  (:require [datomic.client.api :as d]
            [clojure.data.json :as json]
            [clojure.edn :as edn]
            [brain.schema :as schema])
  (:import [java.util Date])
  (:gen-class))

(def storage-dir (str (System/getProperty "user.home") "/.datomic-brain"))

(defn get-client []
  (d/client {:server-type :datomic-local
             :storage-dir storage-dir
             :system "brain"}))

(defn ensure-db
  "Create the database and transact schema if needed."
  []
  (let [client (get-client)]
    (d/create-database client {:db-name "knowledge"})
    (let [conn (d/connect client {:db-name "knowledge"})]
      (d/transact conn {:tx-data schema/knowledge-schema})
      conn)))

(defn store
  "Store a knowledge entry. Upserts on :knowledge/key."
  [conn {:keys [key content topic tags source confidence]}]
  (let [tx-data (cond-> {:knowledge/key key
                          :knowledge/content content
                          :knowledge/created-at (Date.)}
                  topic      (assoc :knowledge/topic topic)
                  tags       (assoc :knowledge/tags (set tags))
                  source     (assoc :knowledge/source source)
                  confidence (assoc :knowledge/confidence (keyword confidence)))]
    (d/transact conn {:tx-data [tx-data]})
    {:status "ok" :key key}))

(defn query-by-key
  "Retrieve a single entry by key."
  [conn key]
  (let [db (d/db conn)
        result (d/pull db '[*] [:knowledge/key key])]
    (when (:knowledge/key result)
      result)))

(defn query-by-topic
  "Find all entries for a topic."
  [conn topic]
  (let [db (d/db conn)]
    (d/q '[:find (pull ?e [*])
           :in $ ?topic
           :where [?e :knowledge/topic ?topic]]
         db topic)))

(defn query-by-tag
  "Find all entries with a given tag."
  [conn tag]
  (let [db (d/db conn)]
    (d/q '[:find (pull ?e [*])
           :in $ ?tag
           :where [?e :knowledge/tags ?tag]]
         db tag)))

(defn search
  "Full-text-ish search across keys and content."
  [conn pattern]
  (let [db (d/db conn)
        pat (re-pattern (str "(?i)" pattern))]
    (->> (d/q '[:find (pull ?e [*])
                :where [?e :knowledge/key _]]
              db)
         (map first)
         (filter (fn [entry]
                   (or (re-find pat (or (:knowledge/key entry) ""))
                       (re-find pat (or (:knowledge/content entry) ""))
                       (re-find pat (or (:knowledge/topic entry) ""))))))))

(defn list-topics
  "List all distinct topics."
  [conn]
  (let [db (d/db conn)]
    (->> (d/q '[:find ?topic
                :where [_ :knowledge/topic ?topic]]
              db)
         (map first)
         sort)))

(defn list-keys
  "List all keys, optionally filtered by topic."
  [conn & [topic]]
  (let [db (d/db conn)]
    (if topic
      (->> (d/q '[:find ?key
                  :in $ ?topic
                  :where
                  [?e :knowledge/topic ?topic]
                  [?e :knowledge/key ?key]]
                db topic)
           (map first)
           sort)
      (->> (d/q '[:find ?key
                  :where [_ :knowledge/key ?key]]
                db)
           (map first)
           sort))))

(defn retract-entry
  "Retract a knowledge entry by key."
  [conn key]
  (let [db (d/db conn)
        result (d/q '[:find ?e
                      :in $ ?key
                      :where [?e :knowledge/key ?key]]
                    db key)
        eid (ffirst result)]
    (when eid
      (d/transact conn {:tx-data [[:db/retractEntity eid]]})
      {:status "ok" :retracted key})))

(defn history-for-key
  "Get the transaction history for a knowledge entry."
  [conn key]
  (let [db (d/db conn)
        result (d/q '[:find ?e
                      :in $ ?key
                      :where [?e :knowledge/key ?key]]
                    db key)
        eid (ffirst result)]
    (when eid
      (let [hist (d/history db)]
        (->> (d/q '[:find ?tx ?op ?attr ?val
                    :in $ ?e
                    :where
                    [?e ?a ?val ?tx ?op]
                    [?a :db/ident ?attr]]
                  hist eid)
             (sort-by first))))))

(defn serialize-key
  "Serialize a map key — strip leading colon, preserve namespace."
  [k]
  (cond
    (keyword? k) (if (namespace k)
                   (str (namespace k) "/" (name k))
                   (name k))
    :else (str k)))

(defn serialize-result
  "Prepare a result for JSON serialization."
  [x]
  (cond
    (instance? Date x) (str (.toInstant x))
    (keyword? x) (str x)
    (map? x) (into {} (map (fn [[k v]] [(serialize-key k) (serialize-result v)]) x))
    (set? x) (vec (map serialize-result x))
    (sequential? x) (vec (map serialize-result x))
    :else x))

(defn handle-command [{:keys [command] :as cmd}]
  (let [conn (ensure-db)]
    (case command
      "store"        (store conn cmd)
      "get"          (or (query-by-key conn (:key cmd)) {:status "not-found"})
      "topic"        (query-by-topic conn (:topic cmd))
      "tag"          (query-by-tag conn (:tag cmd))
      "search"       (search conn (:pattern cmd))
      "topics"       (list-topics conn)
      "keys"         (list-keys conn (:topic cmd))
      "retract"      (or (retract-entry conn (:key cmd)) {:status "not-found"})
      "history"      (or (history-for-key conn (:key cmd)) {:status "not-found"})
      {:status "error" :message (str "Unknown command: " command)})))

(defn -main [& args]
  (let [input (slurp *in*)
        cmd (json/read-str input :key-fn keyword)
        result (handle-command cmd)]
    (println (json/write-str (serialize-result result)))))
