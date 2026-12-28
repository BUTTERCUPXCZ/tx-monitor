package com.tradexpress.monitor.exception;

/** ClickHouse did not do what was asked. */
public class TelemetryException extends RuntimeException {
  private final boolean temporary;

  private TelemetryException(String message, boolean temporary, Throwable cause) {
    super(message, cause);
    this.temporary = temporary;
  }

  public static TelemetryException unavailable(Throwable cause) {
    return new TelemetryException("ClickHouse is not reachable", true, cause);
  }

  public static TelemetryException busy() {
    return new TelemetryException("Too many queries are waiting", true, null);
  }

  public static TelemetryException refused(String code, boolean temporary) {
    return new TelemetryException("ClickHouse refused with code " + code, temporary, null);
  }

  /** True when the same request can succeed later. */
  public boolean isTemporary() {
    return temporary;
  }
}
