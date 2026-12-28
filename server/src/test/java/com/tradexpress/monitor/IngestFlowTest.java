package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tradexpress.monitor.messaging.Topics;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.trace.v1.Span;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Sends real OTLP requests through the API, Kafka and the worker into PostgreSQL. */
@Testcontainers
@ActiveProfiles({"api", "worker"})
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "tx-monitor.bootstrap[0].name=Test",
      "tx-monitor.bootstrap[0].platform=REACT",
      "tx-monitor.bootstrap[0].key=" + IngestFlowTest.KEY,
      "tx-monitor.retry-delay-ms=200"
    })
class IngestFlowTest {
  static final String KEY = "txm_00000000000000000000000000000001";

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

  @Container @ServiceConnection
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

  @LocalServerPort private int port;
  @Autowired private JdbcClient jdbc;
  @Autowired private KafkaTemplate<String, String> kafka;
  @Autowired private ConsumerFactory<String, String> consumers;
  private final HttpClient http = HttpClient.newHttpClient();

  @Test
  void savesTheSameErrorOnceFromLogAndSpan() throws Exception {
    String trace = UUID.randomUUID().toString().replace("-", "");
    String message = "failed " + trace.substring(0, 6) + "x";

    assertThat(send("/v1/logs", KEY, jsonLog(trace, message)).statusCode()).isEqualTo(200);
    HttpResponse<byte[]> spanReply = sendSpan(trace, message);
    assertThat(spanReply.statusCode()).isEqualTo(200);
    assertThat(spanReply.headers().firstValue("content-type")).contains("application/x-protobuf");
    String last = UUID.randomUUID().toString().replace("-", "");
    send("/v1/logs", KEY, jsonLog(last, "last"));

    awaitCount(last, 1);
    awaitCount(trace, 1);
    Map<String, Object> row =
        jdbc.sql("SELECT exception_type, message, environment FROM events WHERE trace_id = ?")
            .param(trace)
            .query()
            .singleRow();
    assertThat(row)
        .containsEntry("exception_type", "TypeError")
        .containsEntry("message", message)
        .containsEntry("environment", "test");
  }

  @Test
  void plantedPrivateDataReachesNeitherKafkaNorTheDatabase() throws Exception {
    String trace = UUID.randomUUID().toString().replace("-", "");
    send("/v1/logs", KEY, jsonLog(trace, "PLANTED-mail@example.com password=PLANTED-pw"));
    awaitCount(trace, 1);

    assertThat(messages(Topics.RECEIVED)).isNotEmpty().noneMatch(m -> m.contains("PLANTED"));
    String saved =
        jdbc.sql("SELECT string_agg(e::text, ' ') FROM events e").query(String.class).single();
    assertThat(saved).doesNotContain("PLANTED");
  }

  @Test
  void ignoresOpenTelemetrysOwnMessages() throws Exception {
    String own = UUID.randomUUID().toString().replace("-", "");
    String app = UUID.randomUUID().toString().replace("-", "");
    String logger = "\"name\":\"opentelemetry.exporter.otlp\"";
    send("/v1/logs", KEY, jsonLog(own, "export").replace("\"name\":\"app\"", logger));
    send("/v1/logs", KEY, jsonLog(app, "real"));
    awaitCount(app, 1);
    assertThat(messages(Topics.RECEIVED)).noneMatch(m -> m.contains(own));
  }

  @Test
  void refusesWrongKeysAndBadBodies() throws Exception {
    String body = jsonLog("0af7651916cd43dd8448eb211c80319c", "x");
    assertThat(send("/v1/logs", KEY.replace('1', '2'), body).statusCode()).isEqualTo(401);
    assertThat(send("/v1/logs", "nonsense", body).statusCode()).isEqualTo(401);
    assertThat(send("/v1/logs", KEY, "{not json").statusCode()).isEqualTo(400);
    assertThat(send("/v1/logs", KEY, " ".repeat(4_194_305)).statusCode()).isEqualTo(413);
  }

  @Test
  void movesAnUnreadableMessageToTheFailedTopicAndContinues() throws Exception {
    kafka.send(Topics.RECEIVED, "{\"type\":\"unknown\"}").get();
    String trace = UUID.randomUUID().toString().replace("-", "");
    send("/v1/logs", KEY, jsonLog(trace, "after a bad message"));
    awaitCount(trace, 1);
    await()
        .atMost(Duration.ofSeconds(15))
        .untilAsserted(
            () -> assertThat(messages(Topics.FAILED)).contains("{\"type\":\"unknown\"}"));
  }

  @Test
  void reportsHealthAndAllowsBrowsers() throws Exception {
    assertThat(http.send(request("/health/ready").GET().build(), bytes()).statusCode())
        .isEqualTo(200);
    HttpRequest preflight =
        request("/v1/logs")
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
            .header("Origin", "http://localhost:5180")
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "content-type,x-tx-monitor-key")
            .build();
    HttpResponse<byte[]> reply = http.send(preflight, bytes());
    assertThat(reply.statusCode()).isEqualTo(200);
    assertThat(reply.headers().firstValue("access-control-allow-origin")).contains("*");
  }

  private void awaitCount(String trace, int expected) {
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            assertThat(
                    jdbc.sql("SELECT count(*) FROM events WHERE trace_id = ?")
                        .param(trace)
                        .query(Integer.class)
                        .single())
                .isEqualTo(expected));
  }

  private List<String> messages(String topic) {
    try (var consumer = consumers.createConsumer("test-" + UUID.randomUUID(), "")) {
      var partitions =
          consumer.partitionsFor(topic).stream()
              .map(p -> new org.apache.kafka.common.TopicPartition(p.topic(), p.partition()))
              .toList();
      consumer.assign(partitions);
      consumer.seekToBeginning(partitions);
      List<String> values = new java.util.ArrayList<>();
      var ends = consumer.endOffsets(partitions);
      while (partitions.stream().anyMatch(p -> consumer.position(p) < ends.get(p))) {
        for (ConsumerRecord<String, String> found : consumer.poll(Duration.ofMillis(200))) {
          values.add(found.value());
        }
      }
      return values;
    }
  }

  private HttpResponse<byte[]> send(String path, String key, String json) throws Exception {
    return http.send(
        request(path)
            .header("content-type", "application/json")
            .header("x-tx-monitor-key", key)
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build(),
        bytes());
  }

  private HttpResponse<byte[]> sendSpan(String trace, String message) throws Exception {
    var body = ExportTraceServiceRequest.newBuilder();
    body.addResourceSpansBuilder()
        .addScopeSpansBuilder()
        .addSpansBuilder()
        .setTraceId(bytes(trace))
        .setSpanId(bytes("b7ad6b7169203331"))
        .addEvents(
            Span.Event.newBuilder()
                .setName("exception")
                .setTimeUnixNano(System.currentTimeMillis() * 1_000_000)
                .addAttributes(attribute("exception.type", "TypeError"))
                .addAttributes(attribute("exception.message", message)));
    ByteArrayOutputStream zipped = new ByteArrayOutputStream();
    try (GZIPOutputStream gzip = new GZIPOutputStream(zipped)) {
      gzip.write(body.build().toByteArray());
    }
    return http.send(
        request("/v1/traces")
            .header("content-type", "application/x-protobuf")
            .header("content-encoding", "gzip")
            .header("x-tx-monitor-key", KEY)
            .POST(HttpRequest.BodyPublishers.ofByteArray(zipped.toByteArray()))
            .build(),
        bytes());
  }

  private HttpRequest.Builder request(String path) {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
  }

  private static HttpResponse.BodyHandler<byte[]> bytes() {
    return HttpResponse.BodyHandlers.ofByteArray();
  }

  private static com.google.protobuf.ByteString bytes(String hex) {
    return com.google.protobuf.ByteString.copyFrom(HexFormat.of().parseHex(hex));
  }

  private static KeyValue attribute(String key, String value) {
    return KeyValue.newBuilder()
        .setKey(key)
        .setValue(AnyValue.newBuilder().setStringValue(value))
        .build();
  }

  private static String jsonLog(String trace, String message) {
    return """
    {"resourceLogs":[{"resource":{"attributes":[
        {"key":"service.name","value":{"stringValue":"shop"}},
        {"key":"enduser.id","value":{"stringValue":"PLANTED-user"}},
        {"key":"deployment.environment.name","value":{"stringValue":"test"}}]},
      "scopeLogs":[{"scope":{"name":"app"},"logRecords":[{
        "timeUnixNano":"%d","severityNumber":17,"traceId":"%s","spanId":"b7ad6b7169203331",
        "attributes":[
          {"key":"exception.type","value":{"stringValue":"TypeError"}},
          {"key":"exception.message","value":{"stringValue":"%s"}},
          {"key":"chat.text","value":{"stringValue":"PLANTED-chat"}}]}]}]}]}
    """
        .formatted(System.currentTimeMillis() * 1_000_000, trace, message);
  }
}
