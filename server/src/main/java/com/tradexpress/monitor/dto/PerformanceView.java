package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/** Everything the performance page shows for one app and period. Times are in milliseconds. */
public record PerformanceView(
    Totals total, long stepSeconds, List<Point> points, List<Endpoint> endpoints) {

  /**
   * @param typicalMs half of the requests are faster
   * @param slowMs 95 of 100 requests are faster
   */
  public record Totals(long count, long failed, double typicalMs, double slowMs) {}

  /** One step of the graphs. Without requests there are no times. */
  public record Point(
      Instant time, long count, long failed, double perMinute, Double typicalMs, Double slowMs) {}

  public record Endpoint(
      String endpoint, long count, long failed, double typicalMs, double slowMs) {}
}
