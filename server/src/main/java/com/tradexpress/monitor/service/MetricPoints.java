package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.MetricKind;
import io.opentelemetry.proto.metrics.v1.AggregationTemporality;
import io.opentelemetry.proto.metrics.v1.HistogramDataPoint;
import io.opentelemetry.proto.metrics.v1.Metric;
import io.opentelemetry.proto.metrics.v1.NumberDataPoint;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The points of one OTLP metric, added up over their attributes. */
record MetricPoints(MetricKind kind, boolean cumulative, Map<Long, Total> byTime) {

  /** Everything measured at one time. */
  record Total(long startNanos, double value, long samples) {
    private Total plus(Total other) {
      return new Total(
          Math.min(startNanos, other.startNanos), value + other.value, samples + other.samples);
    }

    /** For gauges, where only the mean of several attributes makes sense. */
    private Total mean() {
      return new Total(startNanos, value / samples, 1);
    }
  }

  /** Returns null for a kind of metric that has no useful graph. */
  static MetricPoints of(Metric metric) {
    return switch (metric.getDataCase()) {
      case GAUGE -> {
        Map<Long, Total> totals = numbers(metric.getGauge().getDataPointsList());
        totals.replaceAll((time, total) -> total.mean());
        yield new MetricPoints(MetricKind.LEVEL, false, totals);
      }
      case SUM -> {
        MetricKind kind = metric.getSum().getIsMonotonic() ? MetricKind.COUNTER : MetricKind.LEVEL;
        yield new MetricPoints(
            kind,
            isCumulative(metric.getSum().getAggregationTemporality()),
            numbers(metric.getSum().getDataPointsList()));
      }
      case HISTOGRAM -> {
        Map<Long, Total> totals = new TreeMap<>();
        for (HistogramDataPoint point : metric.getHistogram().getDataPointsList()) {
          add(
              totals,
              point.getTimeUnixNano(),
              new Total(point.getStartTimeUnixNano(), point.getSum(), point.getCount()));
        }
        yield new MetricPoints(
            MetricKind.AVERAGE,
            isCumulative(metric.getHistogram().getAggregationTemporality()),
            totals);
      }
      default -> null;
    };
  }

  private static Map<Long, Total> numbers(List<NumberDataPoint> points) {
    Map<Long, Total> totals = new TreeMap<>();
    for (NumberDataPoint point : points) {
      double value = point.hasAsInt() ? point.getAsInt() : point.getAsDouble();
      add(totals, point.getTimeUnixNano(), new Total(point.getStartTimeUnixNano(), value, 1));
    }
    return totals;
  }

  private static void add(Map<Long, Total> totals, long time, Total total) {
    totals.merge(time, total, Total::plus);
  }

  private static boolean isCumulative(AggregationTemporality temporality) {
    return temporality != AggregationTemporality.AGGREGATION_TEMPORALITY_DELTA;
  }
}
