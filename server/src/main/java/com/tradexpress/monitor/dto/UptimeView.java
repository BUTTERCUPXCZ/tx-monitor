package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/** A check with its history. Steps in which nothing was checked have a count of zero. */
public record UptimeView(UptimeCheck check, List<Point> points) {
  public record Point(Instant time, long count, long failed, Double typicalMs) {}
}
