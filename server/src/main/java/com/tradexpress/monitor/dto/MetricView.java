package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/**
 * One metric over time. Steps without measurements have no value. COUNTER values are per minute.
 */
public record MetricView(MetricKind kind, String unit, List<Point> points) {
  public record Point(Instant time, Double value) {}
}
