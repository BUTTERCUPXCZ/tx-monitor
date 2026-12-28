package com.tradexpress.monitor.dto;

/**
 * What a span measures. PAGE is a page load, which only our React package sends. AI is a call of an
 * AI model, whose endpoint is the name of the model.
 */
public enum SpanKind {
  PAGE,
  SERVER,
  CLIENT,
  CONSUMER,
  PRODUCER,
  INTERNAL,
  AI
}
