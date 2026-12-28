package com.tradexpress.monitor.dto;

import java.time.Instant;

/** One request in the list of slow requests. */
public record RequestView(
    String traceId,
    String endpoint,
    Instant startedAt,
    double durationMs,
    boolean failed,
    int status,
    String environment) {}
