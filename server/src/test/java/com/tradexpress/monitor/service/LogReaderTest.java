package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tradexpress.monitor.dto.LogLevel;
import com.tradexpress.monitor.dto.LogRow;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.logs.v1.LogRecord;
import io.opentelemetry.proto.logs.v1.SeverityNumber;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class LogReaderTest {
  private static final Instant NOW = Instant.parse("2026-12-28T06:00:00Z");

  private final LogReader reader =
      new LogReader(new AttributeFilter(new TextMasker()), Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void keepsNoPrivateValues() {
    LogRow row =
        read("shop", log("Order of ana@example.com is done", "customer.name", "PLANTED"))
            .getFirst();
    assertThat(row.message()).isEqualTo("Order of [email] is done");
    assertThat(row.toString()).doesNotContain("PLANTED", "ana@");
    assertThat(LogLevel.fromSeverity(row.severity())).isEqualTo(LogLevel.INFO);
    assertThat(row.loggedAt()).isEqualTo(NOW);
  }

  @Test
  void usesTheErrorMessageWhenThereIsNoText() {
    LogRow row = read("shop", log("", "exception.message", "No rate")).getFirst();
    assertThat(row.message()).isEqualTo("No rate");
  }

  @Test
  void leavesOutEmptyLogsAndThoseOfOpenTelemetry() {
    assertThat(read("shop", log("", "a", "b"))).isEmpty();
    assertThat(read("io.opentelemetry.exporter", log("Failed to export", "a", "b"))).isEmpty();
  }

  @Test
  void leavesOutConversationsWithAiModels() {
    assertThat(read("shop", log("PLANTED", "event.name", "gen_ai.user.message"))).isEmpty();
    LogRecord event = log("PLANTED", "a", "b").toBuilder().setEventName("gen_ai.choice").build();
    assertThat(read("shop", event)).isEmpty();
  }

  @Test
  void givesTheSameLogTheSameId() {
    LogRow first = read("shop", log("one", "a", "b")).getFirst();
    assertThat(read("shop", log("one", "a", "b")).getFirst().logId()).isEqualTo(first.logId());
    assertThat(read("shop", log("two", "a", "b")).getFirst().logId()).isNotEqualTo(first.logId());
  }

  private List<LogRow> read(String logger, LogRecord log) {
    var request = ExportLogsServiceRequest.newBuilder();
    var scope = request.addResourceLogsBuilder().addScopeLogsBuilder().addLogRecords(log);
    scope.getScopeBuilder().setName(logger);
    return reader.read(1, request.build(), false);
  }

  private static LogRecord log(String text, String key, String value) {
    return LogRecord.newBuilder()
        .setTimeUnixNano(NOW.getEpochSecond() * 1_000_000_000L)
        .setSeverityNumber(SeverityNumber.SEVERITY_NUMBER_INFO)
        .setBody(AnyValue.newBuilder().setStringValue(text))
        .addAttributes(
            KeyValue.newBuilder().setKey(key).setValue(AnyValue.newBuilder().setStringValue(value)))
        .build();
  }
}
