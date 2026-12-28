package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Starts the whole server with its databases, and has the requests that the tests need. */
@Testcontainers
@DirtiesContext
@ActiveProfiles({"api", "worker", "telemetry"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(
    properties = {
      "tx-monitor.access-token=" + TelemetryTestBase.TOKEN,
      "tx-monitor.telemetry.password=test"
    })
abstract class TelemetryTestBase {
  static final String TOKEN =
      "txt_2222222222222222222222222222222222222222222222222222222222222222";

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

  @Container @ServiceConnection
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

  @Container
  static final GenericContainer<?> CLICKHOUSE =
      new GenericContainer<>("clickhouse/clickhouse-server:26.8-alpine")
          .withEnv("CLICKHOUSE_USER", "txmonitor")
          .withEnv("CLICKHOUSE_PASSWORD", "test")
          .withExposedPorts(8123)
          .waitingFor(Wait.forHttp("/ping"));

  @LocalServerPort int port;
  @Autowired JdbcClient jdbc;
  @Autowired JsonMapper json;
  final HttpClient http = HttpClient.newHttpClient();

  @DynamicPropertySource
  static void clickHouse(DynamicPropertyRegistry registry) {
    registry.add(
        "tx-monitor.telemetry.url", () -> "http://localhost:" + CLICKHOUSE.getMappedPort(8123));
  }

  long project(String name) {
    return jdbc.sql("SELECT id FROM projects WHERE name = ?")
        .param(name)
        .query(Long.class)
        .single();
  }

  static String id(int number) {
    return "%032x".formatted(number + 1);
  }

  static String span(String trace, int millis, int status, String route) {
    long start = (System.currentTimeMillis() - 60_000) * 1_000_000;
    return """
    {"traceId":"%s","spanId":"%s","kind":2,"name":"GET","startTimeUnixNano":"%d",
     "endTimeUnixNano":"%d","attributes":[
      {"key":"http.request.method","value":{"stringValue":"GET"}},
      {"key":"http.route","value":{"stringValue":"%s"}},
      {"key":"http.response.status_code","value":{"intValue":"%d"}}]}\
    """
        .formatted(trace, trace.substring(16), start, start + millis * 1_000_000L, route, status);
  }

  static String spans(String list) {
    return "{\"resourceSpans\":[{\"scopeSpans\":[{\"spans\":[" + list + "]}]}]}";
  }

  int send(char key, String body, String path) {
    return post(key, body, path).statusCode();
  }

  void send(String method, String path, String body, int status) {
    var request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
            .header("authorization", "Bearer " + TOKEN)
            .header("content-type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body))
            .build();
    HttpResponse<String> response = exchange(request);
    assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
  }

  HttpResponse<String> post(char key, String body, String path) {
    return exchange(
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("content-type", "application/json")
            .header("x-tx-monitor-key", "txm_" + "0".repeat(31) + key)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build());
  }

  JsonNode get(String path) {
    HttpResponse<String> response = call("GET", "/api/v1" + path);
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    return json.readTree(response.body());
  }

  HttpResponse<String> call(String method, String path) {
    return exchange(
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("authorization", "Bearer " + TOKEN)
            .method(method, HttpRequest.BodyPublishers.noBody())
            .build());
  }

  HttpResponse<String> exchange(HttpRequest request) {
    try {
      return http.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (Exception e) {
      throw new IllegalStateException("The request failed", e);
    }
  }
}
