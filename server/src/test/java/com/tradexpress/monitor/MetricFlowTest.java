package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** Checks metrics, dashboards and alerts with known numbers. */
@TestPropertySource(
    properties = {
      "tx-monitor.alert-check=1s",
      "tx-monitor.telemetry.metrics-per-day=20",
      "tx-monitor.bootstrap[0].name=Orders",
      "tx-monitor.bootstrap[0].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[0].key=txm_0000000000000000000000000000000a",
      "tx-monitor.bootstrap[1].name=Limited",
      "tx-monitor.bootstrap[1].platform=FASTAPI",
      "tx-monitor.bootstrap[1].key=txm_0000000000000000000000000000000b",
      "tx-monitor.bootstrap[2].name=Slow",
      "tx-monitor.bootstrap[2].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[2].key=txm_0000000000000000000000000000000c"
    })
class MetricFlowTest extends TelemetryTestBase {
  @Test
  void showsWhatAnAppSendsOnceItIsConnected() {
    assertThat(send('b', "{}", "/v1/traces")).isEqualTo(200);
    assertThat(send('b', spans(span(id(900), 5, 200, "/first")), "/v1/traces")).isEqualTo(200);
    // Another test sends measurements of the same project.
    await()
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(() ->
            assertThat(arrivals("Limited")).contains("REQUESTS").doesNotContain("LOGS", "ERRORS"));
  }

  @Test
  void handsOutTheSetupCommandWithoutSigningIn() {
    for (String path : List.of("/connect.sh", "/connect/tx-monitor-react.tgz")) {
      var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
      assertThat(exchange(request).statusCode()).as(path).isEqualTo(200);
    }
    var other = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/connect/x"));
    assertThat(exchange(other.build()).statusCode()).isEqualTo(401);
  }

  @Test
  void calculatesGraphsAndCountsRepeatsOnce() {
    long minute = System.currentTimeMillis() - 180_000;
    // The third value is lower, because the app started again.
    String orders =
        sum("orders.created", true, point(minute, 10, minute - 1_000))
            + ","
            + sum("orders.created", true, point(minute + 60_000, 30, minute - 1_000))
            + ","
            + sum("orders.created", true, point(minute + 120_000, 5, minute + 90_000));
    String old = sum("old.count", true, point(minute, 9_000, 1));
    String memory =
        sum("jvm.memory.used", false, point(minute, 100, 1) + "," + point(minute, 50, 1));
    String body = metrics(orders + "," + old + "," + memory);
    assertThat(send('a', body, "/v1/metrics")).isEqualTo(200);
    assertThat(send('a', body, "/v1/metrics")).isEqualTo(200);

    // A second copy of the app counts on its own.
    String second = sum("orders.created", true, point(minute + 60_000, 7, minute - 1_000));
    send('a', metrics(second).replace("\"one\"", "\"two\""), "/v1/metrics");

    long project = project("Orders");
    await()
        .atMost(Duration.ofSeconds(40))
        .until(() -> get("/metrics/names?projectId=" + project).size() == 3);
    await().atMost(Duration.ofSeconds(20)).until(() -> sum(graph(project, "orders.created")) > 40);
    JsonNode graph = graph(project, "orders.created");
    assertThat(graph.get("kind").asString()).isEqualTo("COUNTER");
    assertThat(graph.get("points")).hasSize(60);
    assertThat(sum(graph)).isCloseTo(42, within(0.001));
    assertThat(sum(graph(project, "old.count"))).isZero();
    assertThat(sum(graph(project, "jvm.memory.used"))).isEqualTo(150);
    assertThat(graph(project, "unknown").get("points").get(0).get("value").isNull()).isTrue();
  }

  @Test
  void savesNoMoreThanTheDailyLimit() {
    long now = System.currentTimeMillis();
    String many =
        IntStream.range(0, 30)
            .mapToObj(i -> sum("metric." + i, false, point(now, 1, 1)))
            .collect(Collectors.joining(","));
    assertThat(post('b', metrics(many), "/v1/metrics").body())
        .contains("\"rejectedDataPoints\": \"10\"");
  }

  @Test
  void savesDashboards() {
    String chart = "{\"projectId\":1,\"type\":\"METRIC\",\"metric\":\"a.b\"}";
    send("POST", "/dashboards", "{\"name\":\"Mine\",\"charts\":[" + chart + "]}", 201);
    send("POST", "/dashboards", "{\"name\":\"Mine\",\"charts\":[]}", 409);
    send("POST", "/dashboards", "{\"name\":\"X\",\"charts\":[" + noName(chart) + "]}", 400);
    JsonNode saved = get("/dashboards").get(0);
    assertThat(saved.get("charts").get(0).get("metric").asString()).isEqualTo("a.b");
    String path = "/dashboards/" + saved.get("id").asLong();
    send("PATCH", path, "{\"name\":\"Ours\",\"charts\":[]}", 200);
    assertThat(get("/dashboards").get(0).get("name").asString()).isEqualTo("Ours");
    assertThat(call("DELETE", "/api/v1" + path).statusCode()).isEqualTo(204);
    assertThat(get("/dashboards")).isEmpty();
    send("PATCH", path, "{\"name\":\"Ours\",\"charts\":[]}", 404);
  }

  @Test
  void tellsOnceWhenAnAppIsSlowAndWhenItIsFineAgain() {
    Queue<String> lines = listen();
    long project = project("Slow");
    send("POST", "/alert-rules", rule(project, "SLOW", 1_000), 201);
    send("POST", "/alert-rules", rule(project, "FAILING", 50), 201);
    send('c', spans(requests(4)), "/v1/traces");
    await().atMost(Duration.ofSeconds(40)).until(() -> count(project) == 4);
    await().during(Duration.ofSeconds(3)).until(() -> get("/alerts").isEmpty());

    send('c', spans(requests(8)), "/v1/traces");
    await().atMost(Duration.ofSeconds(40)).until(() -> get("/alerts").size() == 1);
    JsonNode alert = get("/alerts").get(0);
    assertThat(alert.get("worst").asDouble()).isEqualTo(2_000);
    assertThat(alert.get("endedAt").isNull()).isTrue();
    await().atMost(Duration.ofSeconds(10)).until(() -> told(lines, "STARTED") == 1);
    await().during(Duration.ofSeconds(3)).until(() -> told(lines, "STARTED") == 1);
    assertThat(String.join("", lines)).contains("Slow is slow: 2,000 ms, your limit is 1,000 ms");

    long slow =
        jdbc.sql("SELECT id FROM alert_rules WHERE kind = 'SLOW'").query(Long.class).single();
    send("PATCH", "/alert-rules/" + slow, "{\"threshold\":3000,\"active\":true}", 204);
    await().atMost(Duration.ofSeconds(10)).until(() -> told(lines, "ENDED") == 1);
    assertThat(get("/alerts").get(0).get("endedAt").isNull()).isFalse();

    send("PATCH", "/alert-rules/" + slow, "{\"threshold\":1000,\"active\":true}", 204);
    await().atMost(Duration.ofSeconds(10)).until(() -> told(lines, "STARTED") == 2);
    send("PATCH", "/alert-rules/" + slow, "{\"threshold\":1000,\"active\":false}", 204);
    await().during(Duration.ofSeconds(3)).until(() -> told(lines, "ENDED") == 1);
    assertThat(get("/alert-rules")).hasSize(2);
    assertThat(get("/alerts").get(0).get("endedAt").isNull()).isFalse();
    send("POST", "/alert-rules", rule(project, "SLOW", 0), 400);
    send("POST", "/alert-rules", rule(999, "SLOW", 5), 404);
  }

  private List<String> arrivals(String name) {
    return get("/projects")
        .valueStream()
        .filter(project -> project.get("name").asString().equals(name))
        .flatMap(project -> project.get("arrivals").valueStream())
        .map(arrival -> arrival.get("signal").asString())
        .toList();
  }

  private int count(long project) {
    return get("/performance?kind=SERVER&range=HOUR&projectId=" + project)
        .get("total")
        .get("count")
        .asInt();
  }

  private Queue<String> listen() {
    Queue<String> lines = new ConcurrentLinkedQueue<>();
    var request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/stream"))
            .header("authorization", "Bearer " + TOKEN)
            .build();
    http.sendAsync(request, HttpResponse.BodyHandlers.ofLines())
        .thenAccept(reply -> reply.body().forEach(lines::add));
    await().atMost(Duration.ofSeconds(10)).until(() -> lines.contains("event:connected"));
    return lines;
  }

  private static long told(Queue<String> lines, String kind) {
    return lines.stream()
        .filter(line -> line.contains("alert.changed") && line.contains(kind))
        .count();
  }

  private static String noName(String chart) {
    return chart.replace("a.b", " ");
  }

  private static String requests(int count) {
    return IntStream.range(0, count)
        .mapToObj(i -> span(id(i), 2_000, 200, "/slow"))
        .collect(Collectors.joining(","));
  }

  private static String rule(long project, String kind, int threshold) {
    return "{\"projectId\":%d,\"kind\":\"%s\",\"threshold\":%d}"
        .formatted(project, kind, threshold);
  }

  private JsonNode graph(long project, String metric) {
    return get("/metrics?range=HOUR&projectId=" + project + "&metric=" + metric);
  }

  private static double sum(JsonNode graph) {
    double sum = 0;
    for (JsonNode point : graph.get("points")) {
      sum += point.get("value").asDouble(0);
    }
    return sum;
  }

  private static String metrics(String list) {
    return """
    {"resourceMetrics":[{"resource":{"attributes":[
      {"key":"service.instance.id","value":{"stringValue":"one"}}]},
      "scopeMetrics":[{"metrics":[%s]}]}]}\
    """
        .formatted(list);
  }

  private static String sum(String name, boolean growing, String points) {
    return """
    {"name":"%s","unit":"1","sum":{"isMonotonic":%s,"aggregationTemporality":2,
     "dataPoints":[%s]}}\
    """
        .formatted(name, growing, points);
  }

  private static String point(long millis, int value, long startMillis) {
    return "{\"timeUnixNano\":\"%d\",\"startTimeUnixNano\":\"%d\",\"asInt\":\"%d\"}"
        .formatted(millis * 1_000_000, startMillis * 1_000_000, value);
  }
}
