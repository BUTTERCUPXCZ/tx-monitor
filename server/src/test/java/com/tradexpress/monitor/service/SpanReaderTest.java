package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.protobuf.ByteString;
import com.tradexpress.monitor.dto.SpanKind;
import com.tradexpress.monitor.dto.SpanRow;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.trace.v1.Span;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SpanReaderTest {
  private static final Instant NOW = Instant.parse("2026-12-28T06:00:00Z");

  private final SpanReader reader =
      new SpanReader(new AttributeFilter(new TextMasker()), Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void groupsServerRequestsByRoute() {
    SpanRow row =
        read(
            Span.SpanKind.SPAN_KIND_SERVER,
            "GET /quotes/{id}",
            Map.of(
                "http.request.method", "GET",
                "http.route", "/quotes/{id}",
                "url.path", "/quotes/42",
                "http.response.status_code", "503"));
    assertThat(row.endpoint()).isEqualTo("GET /quotes/{id}");
    assertThat(row.kind()).isEqualTo(SpanKind.SERVER);
    assertThat(row.durationUs()).isEqualTo(250_000);
    assertThat(row.failed()).isTrue();
    assertThat(row.status()).isEqualTo(503);
  }

  @Test
  void keepsNoPrivateValues() {
    SpanRow row =
        read(
            Span.SpanKind.SPAN_KIND_CLIENT,
            "GET http://api.ph/v1/users/42?mail=PLANTED",
            Map.of(
                "http.request.method", "GET",
                "url.full", "http://api.ph/v1/users/42?mail=PLANTED",
                "server.address", "api.ph",
                "http.request.header.cookie", "PLANTED",
                "db.statement", "SELECT * FROM t1 WHERE name = 'PLANTED ''x' AND id = 77"));
    assertThat(row.toString()).doesNotContain("PLANTED", "42", "77");
    assertThat(row.endpoint()).isEqualTo("GET api.ph/v1/users/[id]");
    assertThat(row.attributes())
        .containsEntry("db.query.text", "SELECT * FROM t1 WHERE name = ? AND id = ?");
  }

  @Test
  void recognisesPageLoadsOfTheReactPackage() {
    SpanRow row =
        read(
            Span.SpanKind.SPAN_KIND_INTERNAL,
            "page load",
            Map.of("txmonitor.page", "true", "url.path", "/orders"));
    assertThat(row.kind()).isEqualTo(SpanKind.PAGE);
    assertThat(row.endpoint()).isEqualTo("/orders");
  }

  @Test
  void keepsModelAndTokensOfAnAiCallButNotTheConversation() {
    SpanRow row =
        read(
            Span.SpanKind.SPAN_KIND_CLIENT,
            "chat PLANTED question",
            Map.of(
                "gen_ai.request.model", "big-model-4-5-20250929",
                "gen_ai.operation.name", "chat",
                "gen_ai.usage.prompt_tokens", "1200",
                "gen_ai.prompt.0.content", "PLANTED",
                "gen_ai.output.messages", "PLANTED"));
    assertThat(row.kind()).isEqualTo(SpanKind.AI);
    assertThat(row.name()).isEqualTo("chat big-model-4-5-20250929");
    assertThat(row.endpoint()).isEqualTo("big-model-4-5-20250929");
    assertThat(row.attributes()).containsEntry("gen_ai.usage.input_tokens", "1200");
    assertThat(row.toString()).doesNotContain("PLANTED");
  }

  @Test
  void doesNotCountAnAgentAsAModelCall() {
    SpanRow row =
        read(
            Span.SpanKind.SPAN_KIND_INTERNAL,
            "invoke_agent",
            Map.of("gen_ai.request.model", "m", "gen_ai.operation.name", "invoke_agent"));
    assertThat(row.kind()).isEqualTo(SpanKind.INTERNAL);
  }

  @Test
  void leavesOutSpansThatDoNotCount() {
    var good = span(NOW, Span.SpanKind.SPAN_KIND_SERVER, "x", Map.of());
    var request =
        request(
            good.toBuilder().setTraceId(ByteString.EMPTY).build(),
            span(NOW.minusSeconds(200_000), Span.SpanKind.SPAN_KIND_SERVER, "old", Map.of()),
            span(
                NOW,
                Span.SpanKind.SPAN_KIND_SERVER,
                "OPTIONS",
                Map.of("http.request.method", "OPTIONS")),
            span(NOW.plusSeconds(7_200), Span.SpanKind.SPAN_KIND_SERVER, "new", Map.of()),
            good);
    assertThat(reader.read(1, request, false)).hasSize(1);
  }

  private SpanRow read(Span.SpanKind kind, String name, Map<String, String> attributes) {
    List<SpanRow> rows = reader.read(1, request(span(NOW, kind, name, attributes)), false);
    assertThat(rows).hasSize(1);
    return rows.getFirst();
  }

  private static ExportTraceServiceRequest request(Span... spans) {
    var request = ExportTraceServiceRequest.newBuilder();
    request.addResourceSpansBuilder().addScopeSpansBuilder().addAllSpans(List.of(spans));
    return request.build();
  }

  private static Span span(
      Instant start, Span.SpanKind kind, String name, Map<String, String> attributes) {
    long nanos = start.getEpochSecond() * 1_000_000_000L;
    var span =
        Span.newBuilder()
            .setTraceId(ByteString.copyFrom(HexFormat.of().parseHex("a".repeat(32))))
            .setSpanId(ByteString.copyFrom(HexFormat.of().parseHex("b".repeat(16))))
            .setKind(kind)
            .setName(name)
            .setStartTimeUnixNano(nanos)
            .setEndTimeUnixNano(nanos + 250_000_000L);
    attributes.forEach((key, value) ->
        span.addAttributes(
            KeyValue.newBuilder()
                .setKey(key)
                .setValue(AnyValue.newBuilder().setStringValue(value))));
    return span.build();
  }
}
