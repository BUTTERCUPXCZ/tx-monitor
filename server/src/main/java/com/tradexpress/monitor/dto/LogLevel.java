package com.tradexpress.monitor.dto;

import java.util.Arrays;
import java.util.Comparator;

/** How serious a log is, with the lowest OpenTelemetry severity number of each level. */
public enum LogLevel {
  DEBUG(1),
  INFO(9),
  WARNING(13),
  ERROR(17),
  FATAL(21);

  private final int lowest;

  LogLevel(int lowest) {
    this.lowest = lowest;
  }

  public int lowest() {
    return lowest;
  }

  public static LogLevel fromSeverity(int severity) {
    return Arrays.stream(values())
        .filter(level -> severity >= level.lowest)
        .max(Comparator.naturalOrder())
        .orElse(INFO);
  }
}
