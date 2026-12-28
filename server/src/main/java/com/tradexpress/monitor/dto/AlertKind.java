package com.tradexpress.monitor.dto;

/**
 * What an alert watches. The limit is in milliseconds for SLOW, in percent for FAILING, and a
 * number of failed checks in a row for DOWN, which belongs to an uptime check.
 */
public enum AlertKind {
  SLOW,
  FAILING,
  DOWN
}
