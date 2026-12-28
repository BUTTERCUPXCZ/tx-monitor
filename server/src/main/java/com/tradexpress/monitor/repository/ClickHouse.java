package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.exception.TelemetryException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Talks to ClickHouse over HTTP and creates its tables before the first use. */
@Component
@Profile({"api", "telemetry"})
public class ClickHouse {
  private static final String[] TABLES = {"spans", "logs", "metrics"};
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
  private static final Duration ANSWER_TIMEOUT = Duration.ofSeconds(20);

  /** ClickHouse refuses more than 20 at once. The others are left for saving and for alerts. */
  static final int QUERIES_AT_ONCE = 12;

  /** Each waiting query keeps a server thread, and incoming errors need most of the 200. */
  static final int MOST_WAITING = 60;

  private static final long WAIT_SECONDS = 3;

  /** Too slow, too many queries, not enough memory or too many parts: these pass. */
  private static final Set<String> TEMPORARY = Set.of("159", "202", "209", "210", "241", "252");

  private final MonitorProperties.Telemetry settings;
  private final JsonMapper json;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
  private final Semaphore turns = new Semaphore(QUERIES_AT_ONCE, true);
  private final Map<Question, CompletableFuture<String>> running = new ConcurrentHashMap<>();
  private volatile boolean ready;

  public ClickHouse(MonitorProperties properties, JsonMapper json) {
    this.settings = properties.telemetry();
    this.json = json;
  }

  private record Question(String sql, Map<String, ?> parameters) {}

  /**
   * Runs a query with named parameters, written as {@code {name:Type}} in the SQL. When many come
   * at once, the same ones share one answer and the others wait for their turn.
   */
  public <T> List<T> query(String sql, Map<String, ?> parameters, Class<T> type) {
    prepare();
    String answer = shared(new Question(sql + " FORMAT JSONEachRow", parameters));
    return answer.lines().map(line -> json.readValue(line, type)).toList();
  }

  public void execute(String sql, Map<String, ?> parameters) {
    prepare();
    send(sql, parameters, BodyPublishers.noBody());
  }

  /** Saves rows that are already JSON objects with the column names. */
  public void insert(String table, List<String> rows) {
    prepare();
    send(
        "INSERT INTO " + table + " FORMAT JSONEachRow",
        Map.of(),
        BodyPublishers.ofString(String.join("\n", rows)));
  }

  /** Many people look at the same screen, and calculating its numbers is the slow part. */
  private String shared(Question question) {
    var mine = new CompletableFuture<String>();
    CompletableFuture<String> theirs = running.putIfAbsent(question, mine);
    if (theirs != null) {
      try {
        return theirs.join();
      } catch (CompletionException e) {
        throw TelemetryException.unavailable(e.getCause());
      }
    }
    try {
      mine.complete(
          inTurn(() -> send(question.sql(), question.parameters(), BodyPublishers.noBody())));
    } catch (RuntimeException | Error e) {
      mine.completeExceptionally(e);
      throw e;
    } finally {
      running.remove(question, mine);
    }
    return mine.join();
  }

  private String inTurn(Supplier<String> query) {
    try {
      boolean full = turns.getQueueLength() >= MOST_WAITING;
      if (full || !turns.tryAcquire(WAIT_SECONDS, TimeUnit.SECONDS)) {
        throw TelemetryException.busy();
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw TelemetryException.unavailable(e);
    }
    try {
      return query.get();
    } finally {
      turns.release();
    }
  }

  /** The form ClickHouse reads for a time in a parameter. */
  static String epoch(Instant time) {
    return "%d.%06d".formatted(time.getEpochSecond(), time.getNano() / 1000);
  }

  /** Parameters are read as tab-separated values, where a backslash starts a special character. */
  static String escape(String text) {
    return text.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
  }

  private void prepare() {
    if (ready) {
      return;
    }
    synchronized (this) {
      for (String table : TABLES) {
        send(createStatement(table), Map.of(), BodyPublishers.noBody());
      }
      ready = true;
    }
  }

  private String createStatement(String table) {
    try {
      return new ClassPathResource("clickhouse/" + table + ".sql")
          .getContentAsString(StandardCharsets.UTF_8)
          .replace("{days}", Integer.toString(settings.retentionDays()))
          .replace("{metricDays}", Integer.toString(settings.metricRetentionDays()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private String send(String sql, Map<String, ?> parameters, BodyPublisher body) {
    HttpRequest request =
        HttpRequest.newBuilder(address(sql, parameters))
            .timeout(ANSWER_TIMEOUT)
            .header("X-ClickHouse-User", settings.username())
            .header("X-ClickHouse-Key", settings.password())
            .POST(body)
            .build();
    try {
      HttpResponse<String> response = http.send(request, BodyHandlers.ofString());
      if (response.statusCode() != 200) {
        String code = response.headers().firstValue("X-ClickHouse-Exception-Code").orElse("none");
        throw TelemetryException.refused(code, TEMPORARY.contains(code));
      }
      return response.body();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw TelemetryException.unavailable(e);
    } catch (IOException e) {
      throw TelemetryException.unavailable(e);
    }
  }

  private URI address(String sql, Map<String, ?> parameters) {
    StringBuilder query = new StringBuilder("?wait_end_of_query=1");
    append(query, "date_time_input_format", "best_effort");
    append(query, "date_time_output_format", "iso");
    append(query, "output_format_json_quote_64bit_integers", "0");
    append(query, "input_format_skip_unknown_fields", "1");
    parameters.forEach((name, value) -> append(query, "param_" + name, value.toString()));
    append(query, "query", sql);
    return URI.create(settings.url() + "/" + query);
  }

  private static void append(StringBuilder query, String name, String value) {
    query
        .append('&')
        .append(name)
        .append('=')
        .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
  }
}
