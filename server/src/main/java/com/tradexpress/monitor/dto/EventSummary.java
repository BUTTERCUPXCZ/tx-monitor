package com.tradexpress.monitor.dto;

import java.time.Instant;

public record EventSummary(
    long id,
    Long issueId,
    String projectName,
    String exceptionType,
    String message,
    String environment,
    String release,
    String traceId,
    Instant occurredAt) {}
