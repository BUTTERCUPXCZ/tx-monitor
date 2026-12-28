package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/**
 * One request in the search, described by its first step.
 *
 * @param steps all saved steps, in every app that took part
 * @param failedSteps also counts failures that the first step recovered from
 */
public record TraceSummary(
    String traceId,
    String endpoint,
    SpanKind kind,
    Instant startedAt,
    double durationMs,
    boolean failed,
    int status,
    List<String> apps,
    long steps,
    long failedSteps) {}
