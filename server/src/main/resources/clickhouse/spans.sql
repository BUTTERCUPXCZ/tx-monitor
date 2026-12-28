CREATE TABLE IF NOT EXISTS spans (
  project_id UInt64,
  kind LowCardinality(String),
  started_at DateTime64(6, 'UTC'),
  trace_id String,
  span_id String,
  parent_id String,
  name LowCardinality(String),
  endpoint LowCardinality(String),
  duration_us UInt64,
  failed Bool,
  status UInt16,
  service LowCardinality(String),
  environment LowCardinality(String),
  release LowCardinality(String),
  attributes Map(LowCardinality(String), String),
  INDEX by_trace trace_id TYPE bloom_filter(0.01) GRANULARITY 4
)
-- An app that gets no answer sends its data again. This engine keeps one row for each span.
ENGINE = ReplacingMergeTree
PARTITION BY toDate(started_at)
ORDER BY (project_id, kind, started_at, trace_id, span_id)
TTL toDateTime(started_at) + INTERVAL {days} DAY
SETTINGS ttl_only_drop_parts = 1, do_not_merge_across_partitions_select_final = 1
