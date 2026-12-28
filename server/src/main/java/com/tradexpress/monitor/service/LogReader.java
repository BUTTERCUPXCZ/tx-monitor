package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.LogLevel;
import com.tradexpress.monitor.dto.LogRow;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import io.opentelemetry.proto.logs.v1.LogRecord;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Turns OTLP logs into the only form that may be stored: approved fields, masked and shortened. */
@Component
@Profile("api")
public class LogReader {
  private static final int MAX_MESSAGE = 8_000;
  private static final int MAX_NAME = 300;
  private static final int UNKNOWN_SEVERITY = LogLevel.INFO.lowest();

  private final AttributeFilter safe;
  private final Clock clock;

  public LogReader(AttributeFilter safe, Clock clock) {
    this.safe = safe;
    this.clock = clock;
  }

  /** Empty logs, conversations with AI models and logs of OpenTelemetry itself are left out. */
  public List<LogRow> read(long projectId, ExportLogsServiceRequest request, boolean json) {
    List<LogRow> rows = new ArrayList<>();
    for (var resourceLogs : request.getResourceLogsList()) {
      var resource = OtlpAttributes.strings(resourceLogs.getResource().getAttributesList());
      for (var scopeLogs : resourceLogs.getScopeLogsList()) {
        String logger = scopeLogs.getScope().getName();
        if (ErrorExtractor.isTelemetryItself(logger)) {
          continue;
        }
        for (LogRecord log : scopeLogs.getLogRecordsList()) {
          if (isConversation(log)) {
            continue;
          }
          LogRow row = row(projectId, log, resource, logger, json);
          if (!row.message().isBlank()) {
            rows.add(row);
          }
        }
      }
    }
    return rows;
  }

  private static boolean isConversation(LogRecord log) {
    return ModelCall.isConversation(log.getEventName())
        || ModelCall.isConversation(
            OtlpAttributes.strings(log.getAttributesList()).get("event.name"));
  }

  private LogRow row(
      long projectId, LogRecord log, Map<String, String> resource, String logger, boolean json) {
    Map<String, String> source = OtlpAttributes.strings(log.getAttributesList());
    String exception = source.get(ErrorExtractor.TYPE);
    Map<String, String> attributes = safe.approved(source);
    if (exception != null) {
      attributes.put(ErrorExtractor.TYPE, safe.clean(exception, MAX_NAME));
    }
    String message = safe.clean(message(log, source), MAX_MESSAGE);
    long nanos = log.getTimeUnixNano() == 0 ? log.getObservedTimeUnixNano() : log.getTimeUnixNano();
    String traceId = text(OtlpDecoder.hexId(log.getTraceId(), json));
    String spanId = text(OtlpDecoder.hexId(log.getSpanId(), json));
    int severity = log.getSeverityNumberValue();
    return new LogRow(
        projectId,
        PrivacyFilter.occurredAt(nanos, clock.instant()).truncatedTo(ChronoUnit.MICROS),
        Sha256.of(
            Arrays.asList(
                Long.toString(projectId), Long.toString(nanos), logger, traceId, spanId, message)),
        severity <= 0 ? UNKNOWN_SEVERITY : severity,
        text(message),
        text(safe.clean(logger, MAX_NAME)),
        traceId,
        spanId,
        name(resource, "service.name"),
        name(resource, "deployment.environment.name", "deployment.environment"),
        name(resource, "service.version"),
        attributes);
  }

  private static String message(LogRecord log, Map<String, String> source) {
    String body = OtlpAttributes.text(log.getBody());
    return body == null || body.isBlank() ? source.get(ErrorExtractor.MESSAGE) : body;
  }

  private String name(Map<String, String> source, String... keys) {
    return text(safe.clean(AttributeFilter.first(source, keys), MAX_NAME));
  }

  private static String text(String value) {
    return Objects.requireNonNullElse(value, "");
  }
}
