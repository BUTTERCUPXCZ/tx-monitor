package com.tradexpress.monitor.messaging;

public final class Topics {
  public static final String RECEIVED = "events.received";
  public static final String RETRY = "events.retry";
  public static final String FAILED = "events.failed";

  public static final String ISSUES = "issues.changed";
  public static final String SPANS = "telemetry.spans";
  public static final String LOGS = "telemetry.logs";
  public static final String METRICS = "telemetry.metrics";

  private Topics() {}
}
