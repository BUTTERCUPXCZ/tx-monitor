package com.tradexpress.monitor.dto;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

/** The periods the graphs offer, each cut into equal steps. */
public enum TimeRange {
  /** The last two minutes, for graphs that move. */
  LIVE(Duration.ofSeconds(2), 60),
  HOUR(Duration.ofMinutes(1), 60),
  DAY(Duration.ofMinutes(15), 96),
  WEEK(Duration.ofHours(2), 84),
  MONTH(Duration.ofHours(8), 90);

  private final Duration step;
  private final int steps;

  TimeRange(Duration step, int steps) {
    this.step = step;
    this.steps = steps;
  }

  public Duration step() {
    return step;
  }

  public int steps() {
    return steps;
  }

  /** The start of the first step, so that the last one contains the given time. */
  public Instant start(Instant now) {
    long seconds = step.toSeconds();
    long current = Math.floorDiv(now.getEpochSecond(), seconds) * seconds;
    return Instant.ofEpochSecond(current - seconds * (steps - 1));
  }

  /** The start of every step, oldest first. */
  public List<Instant> starts(Instant now) {
    Instant first = start(now);
    return IntStream.range(0, steps)
        .mapToObj(index -> first.plus(step.multipliedBy(index)))
        .toList();
  }

  /**
   * Seconds to divide a count by. The current step is not over yet, but counts for a minute or a
   * whole step.
   */
  public long passed(Instant stepStart, Instant now) {
    long passed = Duration.between(stepStart, now).toSeconds();
    long whole = step.toSeconds();
    return Math.clamp(passed, Math.min(Duration.ofMinutes(1).toSeconds(), whole), whole);
  }
}
