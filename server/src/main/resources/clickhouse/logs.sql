CREATE TABLE IF NOT EXISTS logs
(
    project_id  UInt64,
    logged_at   DateTime64(6, 'UTC'),
    log_id      String,
    severity    UInt8,
    message     String,
    logger      LowCardinality(String),
    trace_id    String,
    span_id     String,
    service     LowCardinality(String),
    environment LowCardinality(String),
    release     LowCardinality(String),
    attributes  Map(LowCardinality(String), String),
    INDEX by_trace trace_id TYPE bloom_filter(0.01) GRANULARITY 4
)
-- An app that gets no answer sends its data again. This engine keeps one row for each log.
ENGINE = ReplacingMergeTree
PARTITION BY toDate(logged_at)
ORDER BY (project_id, logged_at, log_id)
TTL toDateTime(logged_at) + INTERVAL {days} DAY
SETTINGS ttl_only_drop_parts = 1, do_not_merge_across_partitions_select_final = 1
