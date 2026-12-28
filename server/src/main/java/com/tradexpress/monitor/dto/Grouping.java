package com.tradexpress.monitor.dto;

/** How an error is grouped and shown. Raise {@code VERSION} when the rules change. */
public record Grouping(String fingerprint, String title, String location) {
  public static final int VERSION = 1;
}
