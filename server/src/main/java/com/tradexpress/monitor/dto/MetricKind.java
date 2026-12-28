package com.tradexpress.monitor.dto;

/** How the values of a metric become a graph. */
public enum MetricKind {
  /** The value itself, such as memory in use. */
  LEVEL,
  /** How fast a count grows, such as orders per minute. */
  COUNTER,
  /** The mean of many measured values, such as the length of a pause. */
  AVERAGE
}
