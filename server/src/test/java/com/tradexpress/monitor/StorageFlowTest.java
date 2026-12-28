package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tradexpress.monitor.service.RetentionJob;
import java.time.Duration;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** Checks that repeated errors cannot fill the disk, and that the sizes are reported. */
@TestPropertySource(
    properties = {
      "tx-monitor.events-per-issue=5",
      "tx-monitor.bootstrap[0].name=Noisy",
      "tx-monitor.bootstrap[0].platform=SPRING_BOOT",
      "tx-monitor.bootstrap[0].key=txm_0000000000000000000000000000000a",
      "tx-monitor.bootstrap[1].name=Silent",
      "tx-monitor.bootstrap[1].platform=FASTAPI",
      "tx-monitor.bootstrap[1].key=txm_0000000000000000000000000000000b"
    })
class StorageFlowTest extends TelemetryTestBase {
  @Autowired private RetentionJob retention;

  @Test
  void keepsTheNewestCopiesAndCountsAll() {
    IntStream.range(0, 40).parallel().forEach(number -> error("LoopError", number));
    IntStream.range(0, 3).forEach(number -> error("RareError", number));
    awaitCount("RareError", 3);
    JsonNode loop = awaitCount("LoopError", 40);
    error("LoopError", 99);
    awaitCount("LoopError", 41);

    JsonNode kept = get("/issues/" + loop.get("id") + "/events");
    assertThat(kept).hasSize(5);
    assertThat(kept.get(0).get("message").asString()).isEqualTo("number 99");
    assertThat(saved("RareError")).isEqualTo(3);
  }

  @Test
  void cleansUpCopiesFromBeforeTheLimit() {
    error("OldError", 1);
    long issue = awaitCount("OldError", 1).get("id").asLong();
    jdbc.sql(
            """
            INSERT INTO events (project_id, error_id, source, level, exception_type, payload,
                                occurred_at, received_at, issue_id)
            SELECT project_id, 'copy-' || number, source, level, exception_type, payload,
                   occurred_at, received_at, issue_id
            FROM events, generate_series(1, 2500) AS number WHERE issue_id = ?
            """)
        .param(issue)
        .update();
    jdbc.sql("UPDATE issues SET event_count = 2501 WHERE id = ?").param(issue).update();
    retention.deleteOldEvents();
    assertThat(saved("OldError")).isEqualTo(5);
    assertThat(get("/issues/" + issue).get("eventCount").asInt()).isEqualTo(2501);
  }

  @Test
  void reportsWhatTakesTheSpace() {
    String request = spans(span(id(1), 5, 200, "/orders") + "," + span(id(2), 5, 200, "/orders"));
    assertThat(send('a', request, "/v1/traces")).isEqualTo(200);
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() -> assertThat(part("REQUESTS").get("rows").asInt()).isEqualTo(2));

    assertThat(part("REQUESTS").get("bytes").asLong()).isPositive();
    assertThat(part("REQUESTS").get("days").asInt()).isEqualTo(7);
    assertThat(part("LOGS").get("bytes").asLong()).isZero();
    assertThat(part("MESSAGES").get("bytes").asLong()).isPositive();
    assertThat(part("OTHER").get("bytes").asLong()).isPositive();
    JsonNode storage = get("/storage");
    assertThat(storage.get("eventsPerIssue").asInt()).isEqualTo(5);
    assertThat(storage.get("freeBytes").asLong())
        .isPositive()
        .isLessThan(storage.get("diskBytes").asLong());
    JsonNode first = storage.get("apps").get(0);
    assertThat(first.get("name").asString()).isEqualTo("Noisy");
    assertThat(first.get("requests").asInt()).isEqualTo(2);
    assertThat(storage.get("apps").get(1).get("bytes").asLong()).isZero();
  }

  private JsonNode part(String kind) {
    for (JsonNode part : get("/storage").get("parts")) {
      if (part.get("kind").asString().equals(kind)) {
        return part;
      }
    }
    throw new AssertionError("Missing: " + kind);
  }

  private int saved(String type) {
    return jdbc.sql("SELECT count(*) FROM events WHERE exception_type = ?")
        .param(type)
        .query(Integer.class)
        .single();
  }

  private JsonNode awaitCount(String type, int count) {
    await()
        .atMost(Duration.ofSeconds(25))
        .untilAsserted(() -> {
          JsonNode items = get("/issues?q=" + type).get("items");
          assertThat(items).hasSize(1);
          assertThat(items.get(0).get("eventCount").asInt()).isEqualTo(count);
        });
    return get("/issues?q=" + type).get("items").get(0);
  }

  private void error(String type, int number) {
    String body =
        """
        {"resourceLogs":[{"scopeLogs":[{"scope":{"name":"app"},"logRecords":[{
          "timeUnixNano":"%d","severityNumber":17,"traceId":"%s","spanId":"b7ad6b7169203331",
          "attributes":[{"key":"exception.type","value":{"stringValue":"%s"}},
            {"key":"exception.message","value":{"stringValue":"number %d"}}]}]}]}]}
        """
            .formatted(
                System.currentTimeMillis() * 1_000_000,
                id(Math.abs(type.hashCode() % 1_000_000) * 1_000 + number),
                type,
                number);
    assertThat(send('a', body, "/v1/logs")).isEqualTo(200);
  }
}
