package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.Map;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/**
 * One timed piece of work, such as a request or a database query, after the privacy filter. The
 * JSON names are the column names in ClickHouse, so the worker can store messages as they are.
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record SpanRow(
    long projectId,
    SpanKind kind,
    Instant startedAt,
    String traceId,
    String spanId,
    String parentId,
    String name,
    String endpoint,
    long durationUs,
    boolean failed,
    int status,
    String service,
    String environment,
    String release,
    Map<String, String> attributes) {}
