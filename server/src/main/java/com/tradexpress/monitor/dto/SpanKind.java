package com.tradexpress.monitor.dto;

/** What a span measures. PAGE is a page load, which only our React package sends. */
public enum SpanKind {
  PAGE,
  SERVER,
  CLIENT,
  CONSUMER,
  PRODUCER,
  INTERNAL
}
