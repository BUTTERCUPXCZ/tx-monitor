package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Everything that happened in one request, across apps. */
public record TraceView(List<Step> steps, List<EventSummary> errors) {
  public record Step(
      String spanId,
      String parentId,
      long projectId,
      String projectName,
      SpanKind kind,
      String name,
      String endpoint,
      Instant startedAt,
      double durationMs,
      boolean failed,
      int status,
      Map<String, String> attributes) {}
}
