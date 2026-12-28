package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.MetricRow;
import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.metrics.v1.Metric;
import java.time.Clock;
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
 * Turns OTLP metrics into one number per metric, instance and time. Attributes are dropped, so they
 * cannot carry private values.
 */
@Component
@Profile("api")
public class MetricReader {
  private static final int MAX_NAME = 200;
  private static final int INSTANCE_LENGTH = 16;

  /** Known from requests already, or about the whole computer, or older names of the same thing. */
  private static final List<String> SKIPPED =
      List.of("http.", "system.", "otel.", "process.runtime.cpython.");

  /** OpenTelemetry also counts its own work. */
  private static final List<String> SKIPPED_SCOPES =
      List.of("io.opentelemetry.sdk.", "io.opentelemetry.exporters.");

  private final AttributeFilter safe;
  private final Clock clock;

  public MetricReader(AttributeFilter safe, Clock clock) {
    this.safe = safe;
    this.clock = clock;
  }

  public List<MetricRow> read(long projectId, ExportMetricsServiceRequest request) {
    List<MetricRow> rows = new ArrayList<>();
    for (var resourceMetrics : request.getResourceMetricsList()) {
      var resource = OtlpAttributes.strings(resourceMetrics.getResource().getAttributesList());
      String instance = instance(resource);
      for (var scopeMetrics : resourceMetrics.getScopeMetricsList()) {
        if (startsWithAny(scopeMetrics.getScope().getName(), SKIPPED_SCOPES)) {
          continue;
        }
        for (Metric metric : scopeMetrics.getMetricsList()) {
          if (!startsWithAny(metric.getName(), SKIPPED)) {
            rows.addAll(rows(projectId, metric, instance));
          }
        }
      }
    }
    return rows;
  }

  /** Tells copies of an app apart. Only a fingerprint is kept, because names can be private. */
  private static String instance(Map<String, String> resource) {
    String name =
        AttributeFilter.first(resource, "service.instance.id", "host.name", "service.name");
    return Sha256.of(List.of(Objects.requireNonNullElse(name, ""))).substring(0, INSTANCE_LENGTH);
  }

  private static boolean startsWithAny(String text, List<String> beginnings) {
    return beginnings.stream().anyMatch(text::startsWith);
  }

  private List<MetricRow> rows(long projectId, Metric metric, String instance) {
    MetricPoints points = MetricPoints.of(metric);
    String name = text(metric.getName());
    if (points == null || name.isEmpty()) {
      return List.of();
    }
    Instant now = clock.instant();
    List<MetricRow> rows = new ArrayList<>();
    points
        .byTime()
        .forEach((nanos, total) -> {
          if (Double.isFinite(total.value())) {
            rows.add(
                new MetricRow(
                    projectId,
                    name,
                    points.kind(),
                    text(metric.getUnit()),
                    instance,
                    started(total.startNanos(), now),
                    PrivacyFilter.occurredAt(nanos, now).truncatedTo(ChronoUnit.MICROS),
                    points.cumulative(),
                    total.value(),
                    total.samples()));
          }
        });
    return rows;
  }

  /** Without a start, the count is treated as old, so its first value is not shown as growth. */
  private static Instant started(long nanos, Instant now) {
    Instant start = Instant.EPOCH.plus(TimeUnit.NANOSECONDS.toMicros(nanos), ChronoUnit.MICROS);
    return start.isAfter(now) ? now.truncatedTo(ChronoUnit.MICROS) : start;
  }

  private String text(String value) {
    return Objects.requireNonNullElse(safe.clean(value, MAX_NAME), "");
  }
}
