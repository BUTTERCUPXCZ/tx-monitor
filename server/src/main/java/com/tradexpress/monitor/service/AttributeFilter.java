package com.tradexpress.monitor.service;

import static java.util.Map.entry;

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

  private static final String MODEL = "gen_ai.request.model";
  private static final String ANSWERING_MODEL = "gen_ai.response.model";

  /** Model names often end with a date, which the masker would take for a private number. */
  private static final Pattern MODEL_NAME = Pattern.compile("[\\w./:+-]{1,200}(?:@[\\d-]{1,20})?");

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
          "gen_ai.operation.name",
          "gen_ai.provider.name",
          MODEL,
          ANSWERING_MODEL,
          "gen_ai.usage.input_tokens",
          "gen_ai.usage.output_tokens",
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
      Map.ofEntries(
          entry("db.operation", "db.operation.name"),
          entry("db.sql.table", "db.collection.name"),
          entry("db.statement", SQL),
          entry("db.system", "db.system.name"),
          entry("http.method", "http.request.method"),
          entry("http.status_code", "http.response.status_code"),
          entry("http.user_agent", "user_agent.original"),
          entry("net.peer.name", "server.address"),
          entry("gen_ai.system", "gen_ai.provider.name"),
          entry("gen_ai.usage.prompt_tokens", "gen_ai.usage.input_tokens"),
          entry("gen_ai.usage.completion_tokens", "gen_ai.usage.output_tokens"));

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
        kept.put(name, value(name, value));
      }
    });
    String path = path(source);
    if (path != null) {
      kept.put("url.path", clean(path, MAX_VALUE));
    }
    return kept;
  }

  private String value(String name, String value) {
    boolean isModel = name.equals(MODEL) || name.equals(ANSWERING_MODEL);
    if (isModel && MODEL_NAME.matcher(value).matches()) {
      return value;
    }
    String text = name.equals(SQL) ? SqlMasker.mask(value) : value;
    return clean(text, name.equals(STEPS) ? MAX_STEPS : MAX_VALUE);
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
