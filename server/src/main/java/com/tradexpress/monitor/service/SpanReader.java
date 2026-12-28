package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.SpanKind;
import com.tradexpress.monitor.dto.SpanRow;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.trace.v1.Span;
import io.opentelemetry.proto.trace.v1.Status;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Turns OTLP spans into the only form that may be stored: approved fields, masked and shortened.
 */
@Component
@Profile("api")
public class SpanReader {
  /** Set by our React package on the span that measures a page load. */
  private static final String PAGE = "txmonitor.page";

  private static final int MAX_NAME = 300;
  private static final int SERVER_ERROR = 500;
  private static final Duration OLDEST = Duration.ofDays(1);
  private static final Duration NEWEST = Duration.ofHours(1);

  private final AttributeFilter safe;
  private final Clock clock;

  public SpanReader(AttributeFilter safe, Clock clock) {
    this.safe = safe;
    this.clock = clock;
  }

  /** Spans without an ID or with an impossible time and permission checks are left out. */
  public List<SpanRow> read(long projectId, ExportTraceServiceRequest request, boolean json) {
    List<SpanRow> rows = new ArrayList<>();
    Instant now = clock.instant();
    for (var resourceSpans : request.getResourceSpansList()) {
      var resource = OtlpAttributes.strings(resourceSpans.getResource().getAttributesList());
      for (var scopeSpans : resourceSpans.getScopeSpansList()) {
        for (Span span : scopeSpans.getSpansList()) {
          Instant start = time(span.getStartTimeUnixNano());
          String traceId = OtlpDecoder.hexId(span.getTraceId(), json);
          String spanId = OtlpDecoder.hexId(span.getSpanId(), json);
          boolean plausible = start.isAfter(now.minus(OLDEST)) && start.isBefore(now.plus(NEWEST));
          if (traceId != null && spanId != null && plausible && !isPermissionCheck(span)) {
            String parentId = OtlpDecoder.hexId(span.getParentSpanId(), json);
            rows.add(row(projectId, span, resource, start, traceId, spanId, parentId));
          }
        }
      }
    }
    return rows;
  }

  /**
   * Browsers send OPTIONS before requests to another address. Nobody waits for these on purpose.
   */
  private static boolean isPermissionCheck(Span span) {
    var attributes = OtlpAttributes.strings(span.getAttributesList());
    String method = AttributeFilter.first(attributes, "http.request.method", "http.method");
    return span.getKind() == Span.SpanKind.SPAN_KIND_SERVER && "OPTIONS".equals(method);
  }

  private SpanRow row(
      long projectId,
      Span span,
      Map<String, String> resource,
      Instant start,
      String traceId,
      String spanId,
      String parentId) {
    Map<String, String> source = OtlpAttributes.strings(span.getAttributesList());
    Map<String, String> attributes = safe.approved(source);
    ModelCall call = ModelCall.of(attributes);
    SpanKind kind = call == null ? kind(span, source) : SpanKind.AI;
    // The name of a model call is built here, because libraries could put a prompt into it.
    String name =
        call == null ? safe.name(span.getName(), MAX_NAME) : call.operation() + " " + call.model();
    int status = status(attributes.get("http.response.status_code"));
    long nanos = Math.max(0, span.getEndTimeUnixNano() - span.getStartTimeUnixNano());
    return new SpanRow(
        projectId,
        kind,
        start,
        traceId,
        spanId,
        Objects.requireNonNullElse(parentId, ""),
        name,
        call == null ? endpoint(kind, name, attributes) : call.model(),
        TimeUnit.NANOSECONDS.toMicros(nanos),
        span.getStatus().getCode() == Status.StatusCode.STATUS_CODE_ERROR || status >= SERVER_ERROR,
        status,
        text(resource, "service.name"),
        text(resource, "deployment.environment.name", "deployment.environment"),
        text(resource, "service.version"),
        attributes);
  }

  private String text(Map<String, String> source, String... keys) {
    String value = safe.clean(AttributeFilter.first(source, keys), MAX_NAME);
    return Objects.requireNonNullElse(value, "");
  }

  private static SpanKind kind(Span span, Map<String, String> source) {
    if (source.containsKey(PAGE)) {
      return SpanKind.PAGE;
    }
    return switch (span.getKind()) {
      case SPAN_KIND_SERVER -> SpanKind.SERVER;
      case SPAN_KIND_CLIENT -> SpanKind.CLIENT;
      case SPAN_KIND_CONSUMER -> SpanKind.CONSUMER;
      case SPAN_KIND_PRODUCER -> SpanKind.PRODUCER;
      default -> SpanKind.INTERNAL;
    };
  }

  /** The group a request belongs to in the graphs, for example "GET /quotes/{id}". */
  private static String endpoint(SpanKind kind, String name, Map<String, String> attributes) {
    String path = attributes.get("url.path");
    if (kind == SpanKind.PAGE) {
      return Objects.requireNonNullElse(path, name);
    }
    String method = attributes.get("http.request.method");
    String place = attributes.getOrDefault("http.route", path);
    if (method == null || place == null) {
      return name;
    }
    String server = kind == SpanKind.CLIENT ? attributes.getOrDefault("server.address", "") : "";
    return method + " " + server + place;
  }

  private static int status(String text) {
    return text != null && text.matches("[1-5]\\d\\d") ? Integer.parseInt(text) : 0;
  }

  private static Instant time(long nanos) {
    return Instant.EPOCH.plus(TimeUnit.NANOSECONDS.toMicros(nanos), ChronoUnit.MICROS);
  }
}
