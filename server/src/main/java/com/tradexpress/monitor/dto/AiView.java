package com.tradexpress.monitor.dto;

import java.time.Instant;
import java.util.List;

/** Calls of AI models in one period. Times are in milliseconds. */
public record AiView(Numbers total, long stepSeconds, List<Point> points, List<Model> models) {

  /**
   * @param typicalMs half of the calls are faster, null without calls
   * @param slowMs 95 of 100 calls are faster, null without calls
   */
  public record Numbers(
      long count,
      long failed,
      long inputTokens,
      long outputTokens,
      Double typicalMs,
      Double slowMs) {
    public static final Numbers NONE = new Numbers(0, 0, 0, 0, null, null);
  }

  public record Point(Instant time, Numbers numbers) {}

  public record Model(String model, String provider, Numbers numbers) {}
}
