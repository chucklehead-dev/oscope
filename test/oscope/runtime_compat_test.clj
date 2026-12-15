(ns oscope.runtime-compat-test
  "Portable runtime upgrade checks, including native Hegel stateful swarms."
  (:require [clojure.test :as test :refer [deftest is]]
            [hegel.core :as h]
            [hegel.generator :as g]
            [hegel.stateful :as hs]
            [oscope.config :as config]
            [oscope.config-property-test]
            [oscope.plotje-property-test]
            [oscope.query-expression-property-test]))

(def ^:private sources [:file :environment :cli])

(defn- resolved [layers]
  (config/resolve-config
   (mapv (fn [source] [source (get layers source {})]) sources)))

(defn- matches-model? [{:keys [layers]}]
  (let [source (or (last (filter #(contains? layers %) sources)) :default)
        port (if (= :default source)
               (get-in config/defaults [:server :port])
               (get-in layers [source :server :port]))
        actual (resolved layers)]
    (and (= port (get-in actual [:config :server :port]))
         (= source (get-in actual [:provenance [:server :port]]))
         (= (:config actual) (config/parse (config/encode (:config actual)))))))

(defn- set-layer [state source]
  (assoc-in state [:layers source] {:server {:port (h/draw! (g/integer 0 65535))}}))

(deftest config-precedence-and-serialization-swarm
  (let [seed (System/getenv "HEGEL_SEED")
        result
        (h/run-test!
         (cond-> {:name "oscope/runtime-config-swarm-v1"
                  :test-cases 60 :stateful-step-count 20
                  :database "" :verbosity :quiet :derandomize? true}
           (seq seed) (assoc :seed (bigint seed)))
         (fn [_]
           (hs/run!
            {:initial-state {:layers {}}
             :rules
             [(hs/rule :set-file #(set-layer % :file))
              (hs/rule :set-environment #(set-layer % :environment))
              (hs/rule :set-cli #(set-layer % :cli))
              (hs/rule :remove-layer
                       (fn [state]
                         (update state :layers dissoc
                                 (h/draw! (g/sampled-from sources)))))]
             :invariants [(hs/invariant :precedence-provenance-roundtrip matches-model?)]})))]
    (println "config swarm seed" (:seed result) "valid" (:valid-test-cases result))
    (is (:passed? result) (pr-str (select-keys result [:status :seed :failures :error])))
    (is (pos? (:valid-test-cases result)))
    (is (false? (:flaky? result)))))

(deftest mandatory-precedence-witnesses
  ;; Swarm selection may omit any rule. These fixed histories guarantee the
  ;; important boundary and removal transitions are checked on every run.
  (doseq [layers [{}
                  {:file {:server {:port 0}}}
                  {:file {:server {:port 0}} :environment {:server {:port 65535}}}
                  {:file {:server {:port 0}} :environment {:server {:port 65535}}
                   :cli {:server {:port 1}}}]]
    (is (matches-model? {:layers layers})))
  (let [all {:file {:server {:port 0}} :environment {:server {:port 65535}}
             :cli {:server {:port 1}}}]
    (doseq [layers [(dissoc all :cli) (dissoc all :cli :environment) {}]]
      (is (matches-model? {:layers layers}))))
  (let [resolve config/resolve-config]
    (with-redefs [config/resolve-config
                  (fn [layers]
                    (assoc-in (resolve layers) [:provenance [:server :port]] :wrong))]
      (is (false? (matches-model? {:layers {}}))
          "the model rejects incorrect provenance"))
    (with-redefs [config/resolve-config
                  (fn [layers]
                    (assoc-in (resolve layers) [:config :server :port] 4318))]
      (is (false? (matches-model? {:layers {:cli {:server {:port 7}}}}))
          "the model rejects a higher-precedence value being ignored"))))

(defn -main [& _]
  (let [{:keys [fail error]}
        (test/run-tests 'oscope.config-property-test
                        'oscope.plotje-property-test
                        'oscope.query-expression-property-test
                        'oscope.runtime-compat-test)]
    (shutdown-agents)
    (System/exit (if (zero? (+ fail error)) 0 1))))
