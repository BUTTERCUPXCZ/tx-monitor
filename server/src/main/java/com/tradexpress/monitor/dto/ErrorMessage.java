package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.Map;

/** One filtered error, as stored in Kafka. Change {@code VERSION} when the shape changes. */
public record ErrorMessage(
    String type,
    int version,
    String errorId,
    long projectId,
    Source source,
    Level level,
    String exceptionType,
    String message,
    String stacktrace,
    String traceId,
    String spanId,
    String serviceName,
    String environment,
    String release,
    String language,
    Map<String, String> attributes,
    Instant occurredAt,
    Instant receivedAt) {
  public static final String TYPE = "error.received";
  public static final int VERSION = 1;
}
