package com.tradexpress.monitor.messaging;

public final class Topics {
  public static final String RECEIVED = "events.received";
  public static final String RETRY = "events.retry";
  public static final String FAILED = "events.failed";

  public static final String ISSUES = "issues.changed";

  private Topics() {}
}
