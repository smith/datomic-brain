(ns brain.server
  "A socket-based server for brain commands.
   Reads newline-delimited JSON commands, writes JSON responses.
   Keeps JVM warm to avoid cold-start penalty."
  (:require [datomic.client.api :as d]
            [clojure.data.json :as json]
            [brain.core :as core])
  (:import [java.net ServerSocket Socket]
           [java.io BufferedReader InputStreamReader PrintWriter])
  (:gen-class))

(defn handle-client [^Socket socket]
  (try
    (let [in (BufferedReader. (InputStreamReader. (.getInputStream socket)))
          out (PrintWriter. (.getOutputStream socket) true)]
      (loop []
        (when-let [line (.readLine in)]
          (let [result (try
                         (let [cmd (json/read-str line :key-fn keyword)]
                           (core/handle-command cmd))
                         (catch Exception e
                           {:status "error" :message (.getMessage e)}))]
            (.println out (json/write-str (core/serialize-result result)))
            (recur)))))
    (catch Exception _)
    (finally
      (.close socket))))

(defn -main [& args]
  (let [port (Integer/parseInt (or (first args) "19876"))]
    (core/ensure-db)
    (let [server (ServerSocket. port)]
      (println (json/write-str {"status" "listening" "port" port}))
      (flush)
      (loop []
        (let [client (.accept server)]
          (future (handle-client client))
          (recur))))))
