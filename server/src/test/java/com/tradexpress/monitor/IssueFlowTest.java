package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.service.UngroupedEventsJob;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Follows errors into issues and uses the API the way the desktop app does. */
@Testcontainers
@ActiveProfiles({"api", "worker"})
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "tx-monitor.access-token=" + IssueFlowTest.TOKEN,
      "tx-monitor.bootstrap[0].name=Web",
      "tx-monitor.bootstrap[0].platform=REACT",
      "tx-monitor.bootstrap[0].key=" + IssueFlowTest.WEB,
      "tx-monitor.bootstrap[1].name=Orders",
      "tx-monitor.bootstrap[1].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[1].key=" + IssueFlowTest.BACKEND
    })
class IssueFlowTest {
  static final String TOKEN =
      "txt_1111111111111111111111111111111111111111111111111111111111111111";
  static final String WEB = "txm_0000000000000000000000000000000a";
  static final String BACKEND = "txm_0000000000000000000000000000000b";

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

  @Container @ServiceConnection
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

  @LocalServerPort private int port;
  @Autowired private JdbcClient jdbc;
  @Autowired private JsonMapper json;
  @Autowired private EventRepository events;
  @Autowired private UngroupedEventsJob ungrouped;
  private final HttpClient http = HttpClient.newHttpClient();

  @Test
  void countsParallelErrorsInOneIssue() {
    IntStream.range(0, 40).parallel().forEach(i -> error(BACKEND, trace(), "Count" + "Error", i));
    JsonNode issue = awaitIssue("CountError", 40);
    assertThat(issue.get("status").asString()).isEqualTo("OPEN");
    assertThat(
            jdbc.sql("SELECT count(*) FROM issues WHERE exception_type = 'CountError'")
                .query(Integer.class)
                .single())
        .isEqualTo(1);
    assertThat(get("/api/v1/issues/" + issue.get("id") + "/events?limit=15")).hasSize(15);
  }

  @Test
  void resolvedIssuesReopenAndIgnoredIssuesStayIgnored() {
    error(BACKEND, trace(), "AgainError", 1);
    error(BACKEND, trace(), "NoiseError", 1);
    long again = awaitIssue("AgainError", 1).get("id").asLong();
    long noise = awaitIssue("NoiseError", 1).get("id").asLong();
    setStatus(again, "RESOLVED");
    setStatus(noise, "IGNORED");
    assertThat(get("/api/v1/issues/" + again).get("status").asString()).isEqualTo("RESOLVED");

    error(BACKEND, trace(), "AgainError", 2);
    error(BACKEND, trace(), "NoiseError", 2);
    assertThat(awaitIssue("AgainError", 2).get("status").asString()).isEqualTo("OPEN");
    assertThat(awaitIssue("NoiseError", 2).get("status").asString()).isEqualTo("IGNORED");
  }

  @Test
  void linksFrontendAndBackendErrorsOfOneTrace() {
    String trace = trace();
    error(WEB, trace, "FrontError", 1);
    error(BACKEND, trace, "BackError", 1);
    awaitIssue("BackError", 1);
    long issue = awaitIssue("FrontError", 1).get("id").asLong();
    long event = get("/api/v1/issues/" + issue + "/events").get(0).get("id").asLong();

    JsonNode related = get("/api/v1/events/" + event + "/related");
    assertThat(related).hasSize(1);
    assertThat(related.get(0).get("exceptionType").asString()).isEqualTo("BackError");
    assertThat(get("/api/v1/events/" + event).get("error").get("traceId").asString())
        .isEqualTo(trace);
    assertThat(get("/api/v1/issues?side=FRONTEND&q=BackError").get("total").asInt()).isZero();
    assertThat(get("/api/v1/issues?side=BACKEND&q=BackError").get("total").asInt()).isOne();
    assertThat(get("/api/v1/issues?environment=test&q=BackError").get("total").asInt()).isOne();
    assertThat(get("/api/v1/issues?environment=none&q=BackError").get("total").asInt()).isZero();
    assertThat(get("/api/v1/issues?q=%25").get("total").asInt()).isZero();
  }

  @Test
  void sendsLiveUpdates() throws Exception {
    Queue<String> lines = new ConcurrentLinkedQueue<>();
    var reply =
        http.send(call("/api/v1/stream").GET().build(), HttpResponse.BodyHandlers.ofLines());
    Thread.ofVirtual().start(() -> reply.body().forEach(lines::add));
    await().atMost(Duration.ofSeconds(5)).until(() -> lines.contains("event:connected"));
    // The listener starts at the newest message, so it may miss changes until it is assigned.
    await()
        .atMost(Duration.ofSeconds(20))
        .pollInterval(Duration.ofSeconds(1))
        .until(() -> {
          error(BACKEND, trace(), "LiveError", 1);
          return lines.stream().anyMatch(l -> l.contains("issue.changed"));
        });
    await()
        .atMost(Duration.ofSeconds(10))
        .until(() -> jdbc.sql("SELECT count(*) FROM outbox").query(Integer.class).single() == 0);
  }

  @Test
  void requiresAValidToken() throws Exception {
    for (String token : List.of("", "Bearer txt_wrong", "Bearer " + TOKEN.replace('1', '2'))) {
      HttpRequest.Builder request =
          HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/issues"));
      if (!token.isEmpty()) {
        request.header("Authorization", token);
      }
      assertThat(status(request.GET())).isEqualTo(401);
    }
    assertThat(
            jdbc.sql("SELECT string_agg(t::text, ' ') FROM access_tokens t")
                .query(String.class)
                .single())
        .doesNotContain(TOKEN);
  }

  @Test
  void managesProjectsAndKeys() throws Exception {
    JsonNode created =
        body(send("POST", "/api/v1/projects", "{\"name\":\"New\",\"platform\":\"FASTAPI\"}", 201));
    String path = "/api/v1/projects/" + created.get("id");
    String key = created.get("keys").get(0).get("publicKey").asString();
    assertThat(error(key, trace(), "NewError", 1)).isEqualTo(200);
    send(
        "PATCH", "/api/v1/keys/" + created.get("keys").get(0).get("id"), "{\"active\":false}", 204);
    assertThat(error(key, trace(), "NewError", 1)).isEqualTo(401);
    send("PATCH", path, "{\"name\":\"New\",\"appPackages\":[\"app\"]}", 200);
    send("POST", "/api/v1/projects", "{\"name\":\"New\",\"platform\":\"REACT\"}", 409);
    send("POST", "/api/v1/projects", "{\"name\":\"\",\"platform\":\"REACT\"}", 400);
    send("DELETE", path, "", 204);
    send("DELETE", path, "", 404);
    send("PATCH", "/api/v1/issues", "{\"ids\":[],\"status\":\"OPEN\"}", 400);
    assertThat(status(call("/api/v1/issues?size=1000").GET())).isEqualTo(400);
    assertThat(status(call("/api/v1/issues/999999").GET())).isEqualTo(404);
    assertThat(get("/api/v1/status").get("failedEvents").asInt()).isZero();
  }

  @Test
  void groupsOldEventsOnceAndDeletesExpiredOnes() {
    error(BACKEND, trace(), "OldError", 1);
    long issue = awaitIssue("OldError", 1).get("id").asLong();
    jdbc.sql("DELETE FROM issues WHERE id = -1").update();
    jdbc.sql("UPDATE events SET issue_id = NULL WHERE issue_id = ?").param(issue).update();
    jdbc.sql("DELETE FROM issues WHERE id = ?").param(issue).update();
    ungrouped.run(null);
    ungrouped.run(null);
    long regrouped = awaitIssue("OldError", 1).get("id").asLong();

    jdbc.sql("UPDATE events SET received_at = now() - INTERVAL '40 days' WHERE issue_id = ?")
        .param(regrouped)
        .update();
    assertThat(events.deleteReceivedBefore(Instant.now().minus(Duration.ofDays(30)), 100)).isOne();
    assertThat(get("/api/v1/issues/" + regrouped).get("eventCount").asInt()).isOne();
  }

  private JsonNode awaitIssue(String type, int count) {
    await()
        .atMost(Duration.ofSeconds(25))
        .untilAsserted(() -> {
          JsonNode found = get("/api/v1/issues?q=" + type);
          assertThat(found.get("total").asInt()).isOne();
          assertThat(found.get("items").get(0).get("eventCount").asInt()).isEqualTo(count);
        });
    return get("/api/v1/issues?q=" + type).get("items").get(0);
  }

  private void setStatus(long id, String status) {
    send("PATCH", "/api/v1/issues", "{\"ids\":[" + id + "],\"status\":\"" + status + "\"}", 204);
  }

  private int error(String key, String trace, String type, int number) {
    String body =
        """
        {"resourceLogs":[{"resource":{"attributes":[
            {"key":"deployment.environment.name","value":{"stringValue":"test"}}]},
          "scopeLogs":[{"scope":{"name":"app"},"logRecords":[{
            "timeUnixNano":"%d","severityNumber":17,"traceId":"%s","spanId":"b7ad6b7169203331",
            "attributes":[{"key":"exception.type","value":{"stringValue":"%s"}},
              {"key":"exception.message","value":{"stringValue":"number %d"}}]}]}]}]}
        """
            .formatted(System.currentTimeMillis() * 1_000_000, trace, type, number);
    return status(
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v1/logs"))
            .header("content-type", "application/json")
            .header("x-tx-monitor-key", key)
            .POST(HttpRequest.BodyPublishers.ofString(body)));
  }

  private JsonNode get(String path) {
    return body(send("GET", path, "", 200));
  }

  private JsonNode body(String text) {
    return json.readTree(text);
  }

  private String send(String method, String path, String body, int expected) {
    var request =
        call(path)
            .header("content-type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body))
            .build();
    try {
      var reply = http.send(request, HttpResponse.BodyHandlers.ofString());
      assertThat(reply.statusCode())
          .as(method + " " + path + " " + reply.body())
          .isEqualTo(expected);
      return reply.body();
    } catch (java.io.IOException | InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  private int status(HttpRequest.Builder request) {
    try {
      return http.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    } catch (java.io.IOException | InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  private HttpRequest.Builder call(String path) {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
        .header("Authorization", "Bearer " + TOKEN);
  }

  private static String trace() {
    return UUID.randomUUID().toString().replace("-", "");
  }
}
