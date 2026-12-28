CREATE TABLE IF NOT EXISTS metrics
(
    project_id  UInt64,
    metric      LowCardinality(String),
    kind        LowCardinality(String),
    unit        LowCardinality(String),
    instance    String,
    started_at  DateTime64(6, 'UTC'),
    measured_at DateTime64(6, 'UTC'),
    cumulative  Bool,
    value       Float64,
    samples     UInt64
)
-- An app that gets no answer sends its data again. This engine keeps one row for each measurement.
ENGINE = ReplacingMergeTree
PARTITION BY toDate(measured_at)
ORDER BY (project_id, metric, measured_at, instance)
TTL toDateTime(measured_at) + INTERVAL {metricDays} DAY
SETTINGS ttl_only_drop_parts = 1, do_not_merge_across_partitions_select_final = 1
