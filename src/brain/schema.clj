(ns brain.schema)

(def knowledge-schema
  [;; A knowledge entry — the atomic unit of stored information
   {:db/ident       :knowledge/key
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/one
    :db/unique      :db.unique/identity
    :db/doc         "Unique key for this knowledge entry (e.g. 'kibana/pr-conventions')"}

   {:db/ident       :knowledge/content
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/one
    :db/doc         "The actual knowledge content — facts, patterns, decisions, etc."}

   {:db/ident       :knowledge/topic
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/one
    :db/doc         "Primary topic area (e.g. 'kibana', 'typescript', 'architecture')"}

   {:db/ident       :knowledge/tags
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/many
    :db/doc         "Categorization tags for filtering and discovery"}

   {:db/ident       :knowledge/source
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/one
    :db/doc         "Where this knowledge came from (PR URL, doc, conversation, etc.)"}

   {:db/ident       :knowledge/confidence
    :db/valueType   :db.type/keyword
    :db/cardinality :db.cardinality/one
    :db/doc         "How confident: :verified, :observed, :inferred, :speculative"}

   {:db/ident       :knowledge/supersedes
    :db/valueType   :db.type/ref
    :db/cardinality :db.cardinality/many
    :db/doc         "References to knowledge entries this one replaces"}

   {:db/ident       :knowledge/related
    :db/valueType   :db.type/ref
    :db/cardinality :db.cardinality/many
    :db/doc         "References to related knowledge entries"}

   {:db/ident       :knowledge/created-at
    :db/valueType   :db.type/instant
    :db/cardinality :db.cardinality/one
    :db/doc         "When this knowledge was recorded"}])
