package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.Level;
import com.tradexpress.monitor.dto.RawError;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Turns a raw error into the only form that may be stored: approved fields, masked and shortened.
 */
@Component
@Profile("api")
public class PrivacyFilter {
  private static final int MAX_MESSAGE = 8_000;
  private static final int MAX_STACKTRACE = 100_000;
  private static final int MAX_VALUE = AttributeFilter.MAX_VALUE;

  private final AttributeFilter safe;
  private final Clock clock;

  public PrivacyFilter(AttributeFilter safe, Clock clock) {
    this.safe = safe;
    this.clock = clock;
  }

  public ErrorMessage filter(long projectId, RawError raw) {
    Map<String, String> source = raw.attributes();
    Instant now = clock.instant();
    String type = safe.clean(raw.exceptionType(), MAX_VALUE);
    String message = safe.clean(raw.message(), MAX_MESSAGE);
    return new ErrorMessage(
        ErrorMessage.TYPE,
        ErrorMessage.VERSION,
        ErrorIds.create(projectId, raw, type, message),
        projectId,
        raw.source(),
        Level.fromSeverity(raw.severity()),
        type,
        message,
        safe.clean(raw.stacktrace(), MAX_STACKTRACE),
        raw.traceId(),
        raw.spanId(),
        safe.clean(source.get("service.name"), MAX_VALUE),
        safe.clean(
            AttributeFilter.first(source, "deployment.environment.name", "deployment.environment"),
            MAX_VALUE),
        safe.clean(source.get("service.version"), MAX_VALUE),
        safe.clean(source.get("telemetry.sdk.language"), MAX_VALUE),
        safe.approved(source),
        occurredAt(raw.occurredAtNanos(), now),
        now);
  }

  /** A missing or impossible device time is replaced by the server time. */
  static Instant occurredAt(long nanos, Instant now) {
    if (nanos <= 0) {
      return now;
    }
    Instant time = Instant.ofEpochSecond(0, nanos);
    boolean plausible =
        time.isBefore(now.plus(Duration.ofHours(1))) && time.isAfter(now.minus(Duration.ofDays(7)));
    return plausible ? time : now;
  }
}
