package com.tradexpress.monitor.exception;

/** A Kafka message that can never be processed, so retrying is pointless. */
public class InvalidMessageException extends RuntimeException {
  public InvalidMessageException(String message) {
    super(message);
  }
}
