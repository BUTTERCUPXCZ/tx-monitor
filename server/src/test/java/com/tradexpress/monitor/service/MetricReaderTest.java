package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tradexpress.monitor.dto.MetricKind;
import com.tradexpress.monitor.dto.MetricRow;
import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.metrics.v1.AggregationTemporality;
import io.opentelemetry.proto.metrics.v1.Metric;
import io.opentelemetry.proto.metrics.v1.NumberDataPoint;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MetricReaderTest {
  private static final Instant NOW = Instant.parse("2026-12-28T06:00:00Z");
  private static final long NANOS = NOW.minusSeconds(60).getEpochSecond() * 1_000_000_000;

  private final MetricReader reader =
      new MetricReader(new AttributeFilter(new TextMasker()), Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void keepsNoAttributes() {
    var metric = Metric.newBuilder().setName("orders").setUnit("1");
    metric.getGaugeBuilder().addDataPoints(point(4, "customer")).addDataPoints(point(8, "PLANTED"));
    MetricRow row = read(metric).getFirst();
    assertThat(row.value()).isEqualTo(6);
    assertThat(row.kind()).isEqualTo(MetricKind.LEVEL);
    assertThat(row.measuredAt()).isEqualTo(NOW.minusSeconds(60));
    assertThat(row.toString()).doesNotContain("PLANTED", "customer");
  }

  @Test
  void readsHistogramsAsSumAndCount() {
    var metric = Metric.newBuilder().setName("pause").setUnit("s");
    metric
        .getHistogramBuilder()
        .setAggregationTemporality(AggregationTemporality.AGGREGATION_TEMPORALITY_DELTA)
        .addDataPointsBuilder()
        .setTimeUnixNano(NANOS)
        .setSum(2)
        .setCount(4);
    MetricRow row = read(metric).getFirst();
    assertThat(row.kind()).isEqualTo(MetricKind.AVERAGE);
    assertThat(row.cumulative()).isFalse();
    assertThat(row.value()).isEqualTo(2);
    assertThat(row.samples()).isEqualTo(4);
  }

  @Test
  void leavesOutWhatIsNotAboutTheAppAndImpossibleNumbers() {
    for (String name : List.of("http.server.request.duration", "system.cpu.time", "")) {
      var metric = Metric.newBuilder().setName(name);
      metric.getGaugeBuilder().addDataPoints(point(1, "a"));
      assertThat(read(metric)).isEmpty();
    }
    var own = ExportMetricsServiceRequest.newBuilder();
    var scope = own.addResourceMetricsBuilder().addScopeMetricsBuilder();
    scope.getScopeBuilder().setName("io.opentelemetry.sdk.trace");
    scope.addMetricsBuilder().setName("queueSize").getGaugeBuilder().addDataPoints(point(1, "a"));
    assertThat(reader.read(1, own.build())).isEmpty();
    var broken = Metric.newBuilder().setName("broken");
    broken.getGaugeBuilder().addDataPoints(point(Double.NaN, "a"));
    assertThat(read(broken)).isEmpty();
  }

  @Test
  void tellsCopiesOfAnAppApartWithoutKeepingTheirNames() {
    var request = ExportMetricsServiceRequest.newBuilder();
    for (String id : List.of(UUID.randomUUID().toString(), UUID.randomUUID().toString())) {
      var app = request.addResourceMetricsBuilder();
      app.getResourceBuilder().addAttributes(attribute("service.instance.id", id));
      var metric = app.addScopeMetricsBuilder().addMetricsBuilder().setName("orders");
      metric.getGaugeBuilder().addDataPoints(point(1, "a"));
    }
    assertThat(reader.read(1, request.build()))
        .extracting(MetricRow::instance)
        .doesNotHaveDuplicates()
        .allMatch(instance -> instance.matches("[0-9a-f]{16}"));
  }

  private List<MetricRow> read(Metric.Builder metric) {
    var request = ExportMetricsServiceRequest.newBuilder();
    request.addResourceMetricsBuilder().addScopeMetricsBuilder().addMetrics(metric);
    return reader.read(1, request.build());
  }

  private static NumberDataPoint point(double value, String attribute) {
    return NumberDataPoint.newBuilder()
        .setTimeUnixNano(NANOS)
        .setAsDouble(value)
        .addAttributes(attribute("customer", attribute))
        .build();
  }

  private static KeyValue attribute(String key, String value) {
    return KeyValue.newBuilder()
        .setKey(key)
        .setValue(AnyValue.newBuilder().setStringValue(value))
        .build();
  }
}
