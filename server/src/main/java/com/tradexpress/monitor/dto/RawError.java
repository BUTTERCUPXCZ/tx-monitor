package com.tradexpress.monitor.dto;

import java.util.Map;

/** An error found in OTLP data, before the privacy filter. Never store or log it. */
public record RawError(
    Source source,
    int severity,
    String exceptionType,
    String message,
    String stacktrace,
    String traceId,
    String spanId,
    long occurredAtNanos,
    Map<String, String> attributes) {}
