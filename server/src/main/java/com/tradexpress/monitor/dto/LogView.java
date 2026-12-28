package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.Map;

public record LogView(
    String id,
    String projectName,
    Instant loggedAt,
    LogLevel level,
    String message,
    String logger,
    String traceId,
    String environment,
    String release,
    Map<String, String> attributes) {}
