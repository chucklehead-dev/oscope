(ns oscope.chdb-test-runner
  "Each chDB fixture needs a new process. Closing a connection leaves both
  the native storage path and in-memory tables live."
  (:require [clojure.test :as test]
            [oscope.child-support :as child]))

(def suites
  '[oscope.chdb-integration-test
    oscope.http-export-integration-test
    oscope.server-integration-test
    oscope.typed-schema-chdb-integration-test
    oscope.typed-standalone-restart-integration-test])

(defn- fixtures [suite]
  (require suite)
  (let [names (for [[id v] (ns-publics suite) :when (:test (meta v))]
                (symbol (str suite) (str id)))]
    (when-not (seq names)
      (throw (ex-info "No chDB tests discovered" {:suite suite})))
    (sort-by str names)))

(defn- run-one! [id]
  (let [suite (symbol (namespace id))]
    (when-not (and (some #{suite} suites) (some #{id} (fixtures suite)))
      (throw (ex-info "Unknown chDB fixture" {:fixture id})))
    (let [counts (ref test/*initial-report-counters*)]
      (binding [test/*report-counters* counts]
        (test/test-vars [(ns-resolve suite (symbol (name id)))]))
      (let [{:keys [test pass fail error]} @counts]
        (println :chdb-result id test pass fail error)
        (System/exit (if (and (= 1 test) (pos? pass) (zero? (+ fail error))) 0 1))))))

(defn- isolated! [id]
  (let [executable (or (System/getenv "JOLT_TEST_CHILD_EXECUTABLE")
                       (System/getenv "JOLT_BIN") "jolt")
        result (child/run! [executable "-Srepro" (child/test-alias "test-chdb")
                            "-m" "oscope.chdb-test-runner" "--fixture" (str id)]
                           {:out :string :err :string} {})
        receipts (re-seq #"(?m)^:chdb-result (\S+) 1 ([1-9][0-9]*) 0 0$" (:out result))]
    (if (and (= 0 (:exit result)) (= 1 (count receipts))
             (= (str id) (second (first receipts))))
      (do (println (ffirst receipts)) (Long/parseLong (nth (first receipts) 2)))
      (do (println :chdb-failure id (:exit result) (:child/primary result))
          (print (:out result))
          (when-not (:child/terminal? result)
            (throw (ex-info "Unsettled chDB fixture" {:fixture id})))
          0))))

(defn -main [& args]
  (cond
    (empty? args)
    (let [results (mapv isolated! (mapcat fixtures suites))]
      (println :chdb-total (count results) :passed-assertions (reduce + results))
      (System/exit (if (every? pos? results) 0 1)))

    (and (= 2 (count args)) (= "--fixture" (first args)))
    (run-one! (symbol (second args)))

    :else (throw (ex-info "Unexpected chDB runner arguments" {}))))
