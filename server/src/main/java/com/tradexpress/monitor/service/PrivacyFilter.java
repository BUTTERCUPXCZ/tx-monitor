package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.Level;
import com.tradexpress.monitor.dto.RawError;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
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
  private static final int MAX_VALUE = 1_000;
  private static final int MAX_STEPS = 4_000;

  /** What the user did before the error, sent by our React package as one line per step. */
  private static final String STEPS = "txmonitor.steps";

  private static final Pattern PATH_ID = Pattern.compile("(?<=/)[^/\\d]*+\\d[^/]*+");

  private static final Set<String> APPROVED =
      Set.of(
          "browser.language",
          "browser.mobile",
          "browser.platform",
          "code.file.path",
          "code.function.name",
          "code.line.number",
          "error.type",
          "host.name",
          "http.request.method",
          "http.response.status_code",
          "http.route",
          "logger.name",
          "os.name",
          "os.type",
          "os.version",
          "process.runtime.name",
          "process.runtime.version",
          "telemetry.sdk.name",
          "telemetry.sdk.version",
          "thread.name",
          "txmonitor.components",
          "txmonitor.fingerprint",
          STEPS,
          "user_agent.original");

  /** Older attribute names that some libraries still send, mapped to the current ones. */
  private static final Map<String, String> RENAMED =
      Map.of(
          "http.method", "http.request.method",
          "http.status_code", "http.response.status_code",
          "http.user_agent", "user_agent.original");

  private final TextMasker masker;
  private final Clock clock;

  public PrivacyFilter(TextMasker masker, Clock clock) {
    this.masker = masker;
    this.clock = clock;
  }

  public ErrorMessage filter(long projectId, RawError raw) {
    Map<String, String> source = raw.attributes();
    Instant now = clock.instant();
    String type = clean(raw.exceptionType(), MAX_VALUE);
    String message = clean(raw.message(), MAX_MESSAGE);
    return new ErrorMessage(
        ErrorMessage.TYPE,
        ErrorMessage.VERSION,
        ErrorIds.create(projectId, raw, type, message),
        projectId,
        raw.source(),
        Level.fromSeverity(raw.severity()),
        type,
        message,
        clean(raw.stacktrace(), MAX_STACKTRACE),
        raw.traceId(),
        raw.spanId(),
        clean(source.get("service.name"), MAX_VALUE),
        clean(first(source, "deployment.environment.name", "deployment.environment"), MAX_VALUE),
        clean(source.get("service.version"), MAX_VALUE),
        clean(source.get("telemetry.sdk.language"), MAX_VALUE),
        attributes(source),
        occurredAt(raw.occurredAtNanos(), now),
        now);
  }

  private Map<String, String> attributes(Map<String, String> source) {
    Map<String, String> kept = new TreeMap<>();
    source.forEach((key, value) -> {
      String name = RENAMED.getOrDefault(key, key);
      if (APPROVED.contains(name) && !value.isEmpty()) {
        kept.put(name, clean(value, name.equals(STEPS) ? MAX_STEPS : MAX_VALUE));
      }
    });
    String path = path(source);
    if (path != null) {
      kept.put("url.path", clean(path, MAX_VALUE));
    }
    return kept;
  }

  /** Keeps the path only, and hides path parts that contain digits because they are often IDs. */
  private static String path(Map<String, String> source) {
    String path = first(source, "url.path", "http.target", "url.full", "http.url");
    if (path == null) {
      return null;
    }
    path = cut(path, MAX_VALUE);
    int end = path.replace('#', '?').indexOf('?');
    path = end < 0 ? path : path.substring(0, end);
    if (path.contains("://")) {
      try {
        path = URI.create(path).getPath();
      } catch (IllegalArgumentException e) {
        return null;
      }
    }
    return path == null ? null : PATH_ID.matcher(path).replaceAll("[id]");
  }

  private String clean(String text, int max) {
    if (text == null) {
      return null;
    }
    // Cut before masking to bound the work, and again after it because masks can be longer.
    // PostgreSQL cannot store the zero character.
    return cut(masker.mask(cut(text, max).replace("\u0000", "")), max);
  }

  private static String cut(String text, int max) {
    if (text.length() <= max) {
      return text;
    }
    int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
    return text.substring(0, end);
  }

  private static String first(Map<String, String> source, String... keys) {
    for (String key : keys) {
      String value = source.get(key);
      if (value != null) {
        return value;
      }
    }
    return null;
  }

  /** A missing or impossible device time is replaced by the server time. */
  private static Instant occurredAt(long nanos, Instant now) {
    if (nanos <= 0) {
      return now;
    }
    Instant time = Instant.ofEpochSecond(0, nanos);
    boolean plausible =
        time.isBefore(now.plus(Duration.ofHours(1))) && time.isAfter(now.minus(Duration.ofDays(7)));
    return plausible ? time : now;
  }
}
