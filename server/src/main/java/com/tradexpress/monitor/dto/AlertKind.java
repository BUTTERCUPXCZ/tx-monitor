package com.tradexpress.monitor.dto;

/** What an alert watches. The limit is in milliseconds for SLOW and in percent for FAILING. */
public enum AlertKind {
  SLOW,
  FAILING
}
