package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/**
 * Everything the performance page shows for one app and period. Times are in milliseconds.
 *
 * @param goalMs an answer within this time counts as good for the Apdex score
 */
public record PerformanceView(
    Totals total, long stepSeconds, long goalMs, List<Point> points, List<Endpoint> endpoints) {

  /**
   * @param typicalMs half of the requests are faster
   * @param slowMs 95 of 100 requests are faster
   * @param slowestMs 99 of 100 requests are faster
   * @param apdex 1 when all were good, 0 when all were far too slow or failed
   */
  public record Totals(
      long count, long failed, double typicalMs, double slowMs, double slowestMs, double apdex) {}

  /** One step of the graphs. Without requests there are no times and no score. */
  public record Point(
      Instant time,
      long count,
      long failed,
      double perMinute,
      Double typicalMs,
      Double slowMs,
      Double slowestMs,
      Double apdex) {}

  public record Endpoint(
      String endpoint,
      long count,
      long failed,
      double typicalMs,
      double slowMs,
      double slowestMs) {}
}
