package com.tradexpress.monitor.service;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** The privacy rules for attributes, shared by errors and performance data. */
@Component
@Profile("api")
public class AttributeFilter {
  static final int MAX_VALUE = 1_000;
  private static final int MAX_STEPS = 4_000;

  /** What the user did before the error, sent by our React package as one line per step. */
  private static final String STEPS = "txmonitor.steps";

  private static final String SQL = "db.query.text";

  private static final Pattern PATH_ID =
      Pattern.compile("(?<=/)(?!v\\d{1,2}(?:/|$))[^/\\d]*+\\d[^/]*+");

  private static final Set<String> APPROVED =
      Set.of(
          "browser.language",
          "browser.mobile",
          "browser.platform",
          "code.file.path",
          "code.function.name",
          "code.line.number",
          "db.collection.name",
          "db.namespace",
          "db.operation.name",
          SQL,
          "db.system.name",
          "error.type",
          "host.name",
          "http.request.method",
          "http.response.status_code",
          "http.route",
          "logger.name",
          "messaging.destination.name",
          "messaging.system",
          "os.name",
          "os.type",
          "os.version",
          "process.runtime.name",
          "process.runtime.version",
          "server.address",
          "server.port",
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
          "db.operation", "db.operation.name",
          "db.sql.table", "db.collection.name",
          "db.statement", SQL,
          "db.system", "db.system.name",
          "http.method", "http.request.method",
          "http.status_code", "http.response.status_code",
          "http.user_agent", "user_agent.original",
          "net.peer.name", "server.address");

  private final TextMasker masker;

  public AttributeFilter(TextMasker masker) {
    this.masker = masker;
  }

  /** Keeps approved attributes only, cleaned, and the path of the address. */
  Map<String, String> approved(Map<String, String> source) {
    Map<String, String> kept = new TreeMap<>();
    source.forEach((key, value) -> {
      String name = RENAMED.getOrDefault(key, key);
      if (APPROVED.contains(name) && !value.isEmpty()) {
        String text = name.equals(SQL) ? SqlMasker.mask(value) : value;
        kept.put(name, clean(text, name.equals(STEPS) ? MAX_STEPS : MAX_VALUE));
      }
    });
    String path = path(source);
    if (path != null) {
      kept.put("url.path", clean(path, MAX_VALUE));
    }
    return kept;
  }

  /** Keeps the path only, and hides path parts that contain digits because they are often IDs. */
  static String path(Map<String, String> source) {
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

  /** Cleans a span name, which some libraries fill with a whole address. */
  String name(String name, int max) {
    int query = name.indexOf('?');
    String text = query < 0 ? name : name.substring(0, query);
    return PATH_ID.matcher(clean(text, max)).replaceAll("[id]");
  }

  /** Masks and shortens a text. */
  String clean(String text, int max) {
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

  static String first(Map<String, String> source, String... keys) {
    for (String key : keys) {
      String value = source.get(key);
      if (value != null) {
        return value;
      }
    }
    return null;
  }
}
