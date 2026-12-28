package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.Map;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/** One log line after the privacy filter. The JSON names are the column names in ClickHouse. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record LogRow(
    long projectId,
    Instant loggedAt,
    String logId,
    int severity,
    String message,
    String logger,
    String traceId,
    String spanId,
    String service,
    String environment,
    String release,
    Map<String, String> attributes) {}
