package com.tradexpress.monitor.dto;

public enum Level {
  INFO,
  WARNING,
  ERROR,
  FATAL;

  /** Maps an OpenTelemetry severity number; 0 means the sender did not set one. */
  public static Level fromSeverity(int severity) {
    if (severity >= 21) {
      return FATAL;
    }
    if (severity >= 17 || severity == 0) {
      return ERROR;
    }
    return severity >= 13 ? WARNING : INFO;
  }
}
