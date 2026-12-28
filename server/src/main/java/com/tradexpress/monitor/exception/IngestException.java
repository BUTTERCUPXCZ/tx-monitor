package com.tradexpress.monitor.exception;

import org.springframework.http.HttpStatus;

/** A refused request. The message goes to the sender, so it must never contain received data. */
public class IngestException extends RuntimeException {
  private final HttpStatus status;
  private final long retryAfterSeconds;

  private IngestException(HttpStatus status, String message, long retryAfterSeconds, Exception e) {
    super(message, e);
    this.status = status;
    this.retryAfterSeconds = retryAfterSeconds;
  }

  public static IngestException invalid(String message) {
    return new IngestException(HttpStatus.BAD_REQUEST, message, 0, null);
  }

  public static IngestException unauthorized() {
    return new IngestException(
        HttpStatus.UNAUTHORIZED, "The project key is missing, wrong or disabled", 0, null);
  }

  public static IngestException tooLarge() {
    return new IngestException(HttpStatus.CONTENT_TOO_LARGE, "The request is too large", 0, null);
  }

  public static IngestException unsupportedType() {
    return new IngestException(
        HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use OTLP protobuf or JSON, plain or gzip", 0, null);
  }

  public static IngestException rateLimited(long retryAfterSeconds) {
    return new IngestException(
        HttpStatus.TOO_MANY_REQUESTS, "Too many errors", retryAfterSeconds, null);
  }

  public static IngestException unavailable(Exception cause) {
    return new IngestException(
        HttpStatus.SERVICE_UNAVAILABLE, "Temporarily unavailable, try again", 5, cause);
  }

  public HttpStatus status() {
    return status;
  }

  public long retryAfterSeconds() {
    return retryAfterSeconds;
  }
}
