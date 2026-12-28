package com.tradexpress.monitor.dto;

import java.time.Instant;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/**
 * One measurement of one app instance, summed over all attributes. The JSON names are the column
 * names in ClickHouse.
 *
 * @param instance a fingerprint of the running copy of the app
 * @param startedAt when the instance began to count
 * @param cumulative true when the value grew since then, false when since the last measurement
 * @param samples how many values an AVERAGE was made of
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record MetricRow(
    long projectId,
    String metric,
    MetricKind kind,
    String unit,
    String instance,
    Instant startedAt,
    Instant measuredAt,
    boolean cumulative,
    double value,
    long samples) {}
