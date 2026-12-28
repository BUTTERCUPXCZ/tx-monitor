package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Sends known traffic through the API, Kafka and ClickHouse, and checks the numbers of the page.
 */
@TestPropertySource(
    properties = {
      "tx-monitor.telemetry.spans-per-day=500",
      "tx-monitor.bootstrap[0].name=Orders",
      "tx-monitor.bootstrap[0].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[0].key=txm_0000000000000000000000000000000a",
      "tx-monitor.bootstrap[1].name=Limited",
      "tx-monitor.bootstrap[1].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[1].key=txm_0000000000000000000000000000000b",
      "tx-monitor.bootstrap[2].name=Broken",
      "tx-monitor.bootstrap[2].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[2].key=txm_0000000000000000000000000000000c",
      "tx-monitor.bootstrap[3].name=Logging",
      "tx-monitor.bootstrap[3].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[3].key=txm_0000000000000000000000000000000d",
      "tx-monitor.bootstrap[4].name=Calls",
      "tx-monitor.bootstrap[4].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[4].key=txm_0000000000000000000000000000000e",
      "tx-monitor.bootstrap[5].name=Quiet",
      "tx-monitor.bootstrap[5].platform=REACT",
      "tx-monitor.bootstrap[5].key=txm_0000000000000000000000000000000f"
    })
class TelemetryFlowTest extends TelemetryTestBase {
  @Test
  void calculatesTheNumbersOfKnownTrafficAndCountsRepeatsOnce() {
    // 100 requests of 1 to 100 ms, every tenth failed, all sent twice.
    String body =
        spans(
            IntStream.rangeClosed(1, 100)
                .mapToObj(i -> span(id(i), i, i % 10 == 0 ? 500 : 200, "/quotes"))
                .collect(Collectors.joining(",")));
    assertThat(send('a', body)).isEqualTo(200);
    assertThat(send('a', body)).isEqualTo(200);
    String slow = id(900);
    send('a', spans(span(slow, 2_000, 200, "/slow")));

    JsonNode view = awaitCount("Orders", 101);
    assertThat(view.get("total").get("failed").asInt()).isEqualTo(10);
    assertThat(view.get("points")).hasSize(60);
    int inGraph = 0;
    for (JsonNode point : view.get("points")) {
      inGraph += point.get("count").asInt();
    }
    assertThat(inGraph).isEqualTo(101);
    assertThat(view.get("endpoints").get(0).get("endpoint").asString()).isEqualTo("GET /slow");
    JsonNode quotes = view.get("endpoints").get(1);
    assertThat(quotes.get("typicalMs").asDouble()).isCloseTo(50, within(2.0));
    assertThat(quotes.get("slowMs").asDouble()).isCloseTo(95, within(2.0));
    assertThat(quotes.get("slowestMs").asDouble()).isCloseTo(99, within(2.0));
    // 90 fast answers count fully; 10 failures and one of 2 seconds count 0 and a half.
    assertThat(view.get("total").get("apdex").asDouble()).isCloseTo(90.5 / 101, within(0.001));

    JsonNode orders = app("Orders");
    assertThat(orders.get("kind").asString()).isEqualTo("SERVER");
    assertThat(orders.get("count").asInt()).isEqualTo(101);
    assertThat(orders.get("failed").asInt()).isEqualTo(10);
    assertThat(orders.get("perSecond").asDouble()).isCloseTo(101 / 3570.0, within(0.001));
    assertThat(orders.get("slowestMs")).isEqualTo(view.get("total").get("slowestMs"));
    assertThat(orders.get("apdex")).isEqualTo(view.get("total").get("apdex"));
    JsonNode quiet = app("Quiet");
    assertThat(quiet.get("kind").asString()).isEqualTo("PAGE");
    assertThat(quiet.get("count").asInt()).isZero();
    assertThat(quiet.get("slowestMs").isNull()).isTrue();

    String period =
        "&kind=SERVER&from=" + Instant.now().minusSeconds(3600) + "&to=" + Instant.now();
    JsonNode slowest = get("/performance/requests?projectId=" + project("Orders") + period);
    assertThat(slowest).hasSize(50);
    assertThat(slowest.get(0).get("traceId").asString()).isEqualTo(slow);
    assertThat(get("/performance/requests?failedOnly=true&projectId=" + project("Orders") + period))
        .hasSize(10);

    String traces = "/traces?range=HOUR&projectId=" + project("Orders");
    JsonNode slowestTrace = get(traces + "&slowestFirst=true").get(0);
    assertThat(slowestTrace.get("traceId").asString()).isEqualTo(slow);
    assertThat(slowestTrace.get("apps").get(0).asString()).isEqualTo("Orders");
    assertThat(get(traces)).hasSize(50);
    assertThat(get(traces + "&offset=100")).hasSize(1);
    assertThat(get(traces + "&failedOnly=true")).hasSize(10);
    assertThat(get(traces + "&minMs=1000")).hasSize(1);
    assertThat(get(traces + "&q=SLOW")).hasSize(1);
    assertThat(get(traces + "&q=" + slow)).hasSize(1);
    assertThat(get(traces + "&q=%27%5C")).isEmpty();
  }

  private JsonNode app(String name) {
    for (JsonNode app : get("/performance/apps?range=HOUR")) {
      if (app.get("name").asString().equals(name)) {
        return app;
      }
    }
    throw new AssertionError("Not in the list: " + name);
  }

  @Test
  void splitsCallsIntoQueriesAndOtherServicesAndFindsARequestOnce() {
    String root = span(id(700), 100, 200, "/orders");
    String query =
        child(700, "00000000000000a1", "SELECT orders", 20, "db.system.name", "postgresql");
    String call = child(700, "00000000000000a2", "GET", 30, "server.address", "rates.internal");
    assertThat(send('e', spans(root + "," + query + "," + call))).isEqualTo(200);
    awaitCount("Calls", 1);
    long project = project("Calls");

    assertThat(get("/performance?kind=DATABASE&range=LIVE&projectId=" + project).get("points"))
        .hasSize(60);
    JsonNode database = get("/performance?kind=DATABASE&range=HOUR&projectId=" + project);
    assertThat(database.get("total").get("count").asInt()).isEqualTo(1);
    assertThat(database.get("endpoints").get(0).get("endpoint").asString())
        .isEqualTo("SELECT orders");
    JsonNode external = get("/performance?kind=EXTERNAL&range=HOUR&projectId=" + project);
    assertThat(external.get("total").get("count").asInt()).isEqualTo(1);
    assertThat(external.get("endpoints").get(0).get("endpoint").asString())
        .isEqualTo("rates.internal");
    String period = "&from=" + Instant.now().minusSeconds(3600) + "&to=" + Instant.now();
    String requests = "/performance/requests?projectId=" + project + period;
    assertThat(get(requests + "&kind=EXTERNAL&endpoint=rates.internal")).hasSize(1);
    assertThat(get(requests + "&kind=DATABASE&endpoint=rates.internal")).isEmpty();

    for (String filter : List.of("", "&projectId=" + project)) {
      JsonNode found = get("/traces?range=HOUR&q=/orders" + filter);
      assertThat(found).hasSize(1);
      assertThat(found.get(0).get("steps").asInt()).isEqualTo(3);
      assertThat(found.get(0).get("failedSteps").asInt()).isZero();
    }
  }

  @Test
  void savesNoMoreThanTheDailyLimit() {
    String many =
        IntStream.range(0, 600)
            .mapToObj(i -> span(id(10_000 + i), 5, 200, "/many"))
            .collect(Collectors.joining(","));
    assertThat(sendForText('b', spans(many))).contains("\"rejectedSpans\": \"100\"");
    awaitCount("Limited", 500);
  }

  @Test
  void waitsForClickHouseAndDeletesWithTheProject() {
    CLICKHOUSE.getDockerClient().pauseContainerCmd(CLICKHOUSE.getContainerId()).exec();
    try {
      assertThat(send('c', spans(span(id(1), 5, 200, "/late")))).isEqualTo(200);
      assertThat(send('c', logs(logRecord("still works", 0, 17)), "/v1/logs")).isEqualTo(200);
      await()
          .atMost(Duration.ofSeconds(15))
          .until(() ->
              jdbc.sql("SELECT count(*) FROM events WHERE message = 'still works'")
                      .query(Integer.class)
                      .single()
                  == 1);
    } finally {
      CLICKHOUSE.getDockerClient().unpauseContainerCmd(CLICKHOUSE.getContainerId()).exec();
    }
    long project = project("Broken");
    awaitCount("Broken", 1);
    assertThat(get("/traces/" + id(1)).get("steps").size()).isPositive();
    assertThat(call("DELETE", "/api/v1/projects/" + project).statusCode()).isEqualTo(204);
    await()
        .atMost(Duration.ofSeconds(10))
        .until(() -> overview(project).get("total").get("count").asInt() == 0);
  }

  @Test
  void savesLogsOnlyAfterTheProjectTurnsThemOn() {
    long project = project("Logging");
    assertThat(send('d', logs(logRecord("before", 0, 9)), "/v1/logs")).isEqualTo(200);
    String on = "{\"name\":\"Logging\",\"appPackages\":[],\"storeLogs\":true}";
    send("PATCH", "/projects/" + project, on, 200);
    String many =
        IntStream.range(0, 120)
            .mapToObj(i -> logRecord("Line " + i + (i == 7 ? " 100%_\\\\n 'x'" : ""), i, 9))
            .collect(Collectors.joining(","));
    String body = logs(many + "," + logRecord("Disk is full", 200, 17));
    assertThat(send('d', body, "/v1/logs")).isEqualTo(200);
    assertThat(send('d', body, "/v1/logs")).isEqualTo(200);

    String all = "/logs?range=HOUR&projectId=" + project;
    await().atMost(Duration.ofSeconds(20)).until(() -> get(all).size() == 100);
    JsonNode first = get(all);
    assertThat(first.get(0).get("message").asString()).isEqualTo("Disk is full");
    JsonNode last = first.get(99);
    String next =
        "&before=" + last.get("loggedAt").asString() + "&beforeId=" + last.get("id").asString();
    assertThat(get(all + next)).hasSize(21);
    assertThat(get(all + "&level=WARNING")).hasSize(1);
    assertThat(get(all + "&q=LINE%2011")).hasSize(11);
    assertThat(get(all + "&q=100%25_%5Cn%20%27x%27")).hasSize(1);
    assertThat(get(all + "&q=before")).isEmpty();
    assertThat(get(all + "&traceId=" + id(77))).hasSize(100);
    assertThat(get(all + "&traceId=" + id(78))).isEmpty();
  }

  @Test
  void refusesBadQuestions() {
    assertThat(call("GET", "/api/v1/traces/nonsense").statusCode()).isEqualTo(400);
    assertThat(call("GET", "/api/v1/traces/" + "f".repeat(32)).statusCode()).isEqualTo(404);
    assertThat(call("GET", "/api/v1/performance?projectId=1&kind=X&range=HOUR").statusCode())
        .isEqualTo(400);
    assertThat(call("GET", "/api/v1/traces?range=HOUR&offset=-1").statusCode()).isEqualTo(400);
  }

  private static String child(
      int trace, String spanId, String name, int millis, String key, String value) {
    long start = (System.currentTimeMillis() - 60_000) * 1_000_000;
    return """
    {"traceId":"%s","spanId":"%s","parentSpanId":"%s","kind":3,"name":"%s",
     "startTimeUnixNano":"%d","endTimeUnixNano":"%d",
     "attributes":[{"key":"%s","value":{"stringValue":"%s"}}]}\
    """
        .formatted(
            id(trace),
            spanId,
            id(trace).substring(16),
            name,
            start,
            start + millis * 1_000_000L,
            key,
            value);
  }

  private JsonNode awaitCount(String name, int count) {
    long project = project(name);
    await()
        .atMost(Duration.ofSeconds(40))
        .until(() -> overview(project).get("total").get("count").asInt() == count);
    return overview(project);
  }

  private JsonNode overview(long project) {
    return get("/performance?kind=SERVER&range=HOUR&projectId=" + project);
  }

  private static String logs(String records) {
    return "{\"resourceLogs\":[{\"scopeLogs\":[{\"logRecords\":[" + records + "]}]}]}";
  }

  private static String logRecord(String text, int order, int severity) {
    long time = (System.currentTimeMillis() / 60_000 * 60_000 - 60_000 + order) * 1_000_000;
    return """
    {"timeUnixNano":"%d","severityNumber":%d,"body":{"stringValue":"%s"},
     "traceId":"%s","spanId":"0000000000000001"}\
    """
        .formatted(time, severity, text, id(77));
  }

  private int send(char key, String body) {
    return send(key, body, "/v1/traces");
  }

  private String sendForText(char key, String body) {
    return post(key, body, "/v1/traces").body();
  }
}
