package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.RawError;
import com.tradexpress.monitor.dto.Source;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.logs.v1.LogRecord;
import io.opentelemetry.proto.trace.v1.Span;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Finds errors in OTLP data: exceptions and error logs, and exception events inside spans. */
@Component
@Profile("api")
public class ErrorExtractor {
  static final String TYPE = "exception.type";
  static final String MESSAGE = "exception.message";
  static final String STACKTRACE = "exception.stacktrace";
  private static final int SEVERITY_ERROR = 17;

  public List<RawError> fromLogs(ExportLogsServiceRequest request, boolean json) {
    List<RawError> errors = new ArrayList<>();
    for (var resourceLogs : request.getResourceLogsList()) {
      Map<String, String> resource = strings(resourceLogs.getResource().getAttributesList());
      for (var scopeLogs : resourceLogs.getScopeLogsList()) {
        if (isTelemetryItself(scopeLogs.getScope().getName())) {
          continue;
        }
        for (LogRecord log : scopeLogs.getLogRecordsList()) {
          Map<String, String> attributes = strings(log.getAttributesList());
          if (isError(log, attributes)) {
            attributes.put("logger.name", scopeLogs.getScope().getName());
            errors.add(fromLog(log, merge(resource, attributes), json));
          }
        }
      }
    }
    return errors;
  }

  public List<RawError> fromTraces(ExportTraceServiceRequest request, boolean json) {
    List<RawError> errors = new ArrayList<>();
    for (var resourceSpans : request.getResourceSpansList()) {
      Map<String, String> resource = strings(resourceSpans.getResource().getAttributesList());
      for (var scopeSpans : resourceSpans.getScopeSpansList()) {
        for (Span span : scopeSpans.getSpansList()) {
          Map<String, String> spanAttributes = null;
          for (Span.Event event : span.getEventsList()) {
            if (isException(event.getName())) {
              if (spanAttributes == null) {
                spanAttributes = merge(resource, strings(span.getAttributesList()));
              }
              errors.add(fromSpanEvent(span, event, spanAttributes, json));
            }
          }
        }
      }
    }
    return errors;
  }

  private static boolean isError(LogRecord log, Map<String, String> attributes) {
    return log.getSeverityNumberValue() >= SEVERITY_ERROR
        || attributes.containsKey(TYPE)
        || attributes.containsKey(MESSAGE);
  }

  /** OpenTelemetry's own complaints, such as a failed export, are not errors of the application. */
  static boolean isTelemetryItself(String logger) {
    return logger.startsWith("opentelemetry.") || logger.startsWith("io.opentelemetry.");
  }

  private static boolean isException(String eventName) {
    return eventName.equals("exception") || eventName.endsWith(".exception");
  }

  private static RawError fromLog(LogRecord log, Map<String, String> attributes, boolean json) {
    String message = attributes.get(MESSAGE);
    if (message == null && !attributes.containsKey(TYPE)) {
      message = text(log.getBody());
    }
    long time = log.getTimeUnixNano();
    return new RawError(
        Source.LOG,
        log.getSeverityNumberValue(),
        attributes.get(TYPE),
        message,
        attributes.get(STACKTRACE),
        OtlpDecoder.hexId(log.getTraceId(), json),
        OtlpDecoder.hexId(log.getSpanId(), json),
        time == 0 ? log.getObservedTimeUnixNano() : time,
        attributes);
  }

  private static RawError fromSpanEvent(
      Span span, Span.Event event, Map<String, String> spanAttributes, boolean json) {
    Map<String, String> attributes = merge(spanAttributes, strings(event.getAttributesList()));
    return new RawError(
        Source.SPAN,
        SEVERITY_ERROR,
        attributes.get(TYPE),
        attributes.get(MESSAGE),
        attributes.get(STACKTRACE),
        OtlpDecoder.hexId(span.getTraceId(), json),
        OtlpDecoder.hexId(span.getSpanId(), json),
        event.getTimeUnixNano(),
        attributes);
  }

  private static Map<String, String> merge(Map<String, String> first, Map<String, String> second) {
    Map<String, String> merged = new HashMap<>(first);
    merged.putAll(second);
    return merged;
  }

  private static Map<String, String> strings(List<KeyValue> attributes) {
    Map<String, String> result = new HashMap<>();
    for (KeyValue attribute : attributes) {
      String value = text(attribute.getValue());
      if (value != null) {
        result.put(attribute.getKey(), value);
      }
    }
    return result;
  }

  /** Lists, maps and bytes are skipped: nothing we keep uses them. */
  private static String text(AnyValue value) {
    return switch (value.getValueCase()) {
      case STRING_VALUE -> value.getStringValue();
      case INT_VALUE -> Long.toString(value.getIntValue());
      case DOUBLE_VALUE -> Double.toString(value.getDoubleValue());
      case BOOL_VALUE -> Boolean.toString(value.getBoolValue());
      default -> null;
    };
  }
}
