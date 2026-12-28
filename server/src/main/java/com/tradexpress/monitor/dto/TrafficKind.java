package com.tradexpress.monitor.dto;

/**
 * What the performance page measures. DATABASE and EXTERNAL split the calls that an app makes:
 * queries, and requests to other services.
 */
public enum TrafficKind {
  PAGE,
  SERVER,
  CLIENT,
  DATABASE,
  EXTERNAL
}
