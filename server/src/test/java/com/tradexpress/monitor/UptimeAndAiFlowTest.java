package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** Checks a real address that goes down and comes back, and the numbers of known AI calls. */
@TestPropertySource(
    properties = {
      "tx-monitor.uptime-interval=1s",
      "tx-monitor.bootstrap[0].name=Orders",
      "tx-monitor.bootstrap[0].platform=FASTAPI",
      "tx-monitor.bootstrap[0].key=txm_0000000000000000000000000000000a"
    })
class UptimeAndAiFlowTest extends TelemetryTestBase {
  private static final Duration PATIENCE = Duration.ofSeconds(20);

  @Test
  void noticesThatAnAppIsDownAndUpAgain() throws IOException {
    AtomicInteger status = new AtomicInteger(200);
    HttpServer app = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    app.createContext(
        "/",
        exchange -> {
          exchange.sendResponseHeaders(status.get(), -1);
          exchange.close();
        });
    app.start();
    try {
      String url = "http://localhost:" + app.getAddress().getPort() + "/health";
      send("POST", "/uptime", check(url), 204);
      await().atMost(PATIENCE).until(() -> newest().get("up").asBoolean(false));
      assertThat(get("/alerts")).isEmpty();

      status.set(503);
      await().atMost(PATIENCE).until(() -> get("/alerts").size() == 1);
      assertThat(newest().get("problem").asString()).isEqualTo("It answered with status 503");
      JsonNode alert = get("/alerts").get(0);
      assertThat(alert.get("kind").asString()).isEqualTo("DOWN");
      assertThat(alert.get("checkName").asString()).isEqualTo("Orders API");

      status.set(200);
      await().atMost(PATIENCE).until(() -> !get("/alerts").get(0).get("endedAt").isNull());
      assertThat(get("/alerts")).hasSize(1);
      JsonNode points = get("/uptime?range=HOUR").get(0).get("points");
      assertThat(points).hasSize(60);
      long failed = 0;
      for (JsonNode point : points) {
        failed += point.get("failed").asLong();
      }
      assertThat(failed).isGreaterThanOrEqualTo(2);

      long rule = get("/alert-rules").get(0).get("id").asLong();
      assertThat(call("DELETE", "/api/v1/alert-rules/" + rule).statusCode()).isEqualTo(204);
      assertThat(get("/alert-rules")).hasSize(1);

      String path = "/uptime/" + newest().get("id").asLong();
      send("PATCH", path, "{\"name\":\"Off\",\"url\":\"" + url + "\",\"active\":false}", 204);
      int saved = results();
      await().during(Duration.ofSeconds(3)).atMost(PATIENCE).until(() -> results() <= saved + 1);
      assertThat(call("DELETE", "/api/v1" + path).statusCode()).isEqualTo(204);
      assertThat(get("/alert-rules")).isEmpty();
      assertThat(results()).isZero();
    } finally {
      app.stop(0);
    }
  }

  @Test
  void refusesAddressesThatCannotBeChecked() {
    for (String url : new String[] {"ftp://x", "http://", "http://me:pw@x/", "file:///etc", "x"}) {
      send("POST", "/uptime", check(url), 400);
    }
    send("POST", "/uptime", check("http://localhost/").replace("1,", "999,"), 404);
    send("POST", "/alert-rules", "{\"projectId\":1,\"kind\":\"DOWN\",\"threshold\":2}", 400);
  }

  @Test
  void addsUpTheCallsOfEachModel() {
    String calls =
        String.join(
            ",",
            modelCall(1, "big-model-4-5-20250929", 1_000, 200, false),
            modelCall(2, "big-model-4-5-20250929", 500, 0, true),
            modelCall(3, "small", 10, 5, false),
            span(id(4), 10, 200, "/unrelated"));
    assertThat(send('a', spans(calls), "/v1/traces")).isEqualTo(200);
    await()
        .atMost(Duration.ofSeconds(40))
        .until(() -> get("/ai?range=HOUR").get("total").get("count").asInt() == 3);
    JsonNode view = get("/ai?range=HOUR&projectId=" + project("Orders"));
    assertThat(view.get("total").get("inputTokens").asLong()).isEqualTo(1_510);
    assertThat(view.get("total").get("outputTokens").asLong()).isEqualTo(205);
    JsonNode big = view.get("models").get(0);
    assertThat(big.get("model").asString()).isEqualTo("big-model-4-5-20250929");
    assertThat(big.get("provider").asString()).isEqualTo("example");
    assertThat(big.get("numbers").get("failed").asInt()).isOne();
    assertThat(big.get("numbers").get("typicalMs").asDouble()).isPositive();
    assertThat(get("/ai?range=HOUR&projectId=999").get("total").get("count").asInt()).isZero();
    assertThat(get("/traces/" + id(1)).toString()).contains("big-model").doesNotContain("PLANTED");
  }

  private JsonNode newest() {
    return get("/uptime?range=HOUR").get(0).get("check");
  }

  private int results() {
    return jdbc.sql("SELECT count(*) FROM uptime_results").query(Integer.class).single();
  }

  private String check(String url) {
    return "{\"projectId\":1,\"name\":\"Orders API\",\"url\":\"%s\"}".formatted(url);
  }

  private static String modelCall(int number, String model, int in, int out, boolean failed) {
    String attributes =
        """
        {"key":"gen_ai.request.model","value":{"stringValue":"%s"}},
        {"key":"gen_ai.system","value":{"stringValue":"example"}},
        {"key":"gen_ai.operation.name","value":{"stringValue":"chat"}},
        {"key":"gen_ai.input.messages","value":{"stringValue":"PLANTED prompt"}},
        {"key":"gen_ai.usage.input_tokens","value":{"intValue":"%d"}},
        {"key":"gen_ai.usage.output_tokens","value":{"intValue":"%d"}}]%s}\
        """
            .formatted(model, in, out, failed ? ",\"status\":{\"code\":2}" : "");
    String span = span(id(number), 400, 200, "/x");
    return span.substring(0, span.indexOf("\"attributes\":[")) + "\"attributes\":[" + attributes;
  }
}
