package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.config.TelemetryKafkaConfig;
import com.tradexpress.monitor.exception.TelemetryException;
import com.tradexpress.monitor.repository.LogRepository;
import com.tradexpress.monitor.repository.MetricRepository;
import com.tradexpress.monitor.repository.SpanRepository;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Moves performance data, logs and metrics from Kafka to ClickHouse in large batches. While
 * ClickHouse is down the data waits in Kafka. The consumer groups are its own, so it never holds up
 * errors.
 */
@Component
@Profile("telemetry")
public class TelemetryConsumer {
  private static final Logger log = LoggerFactory.getLogger(TelemetryConsumer.class);
  private final SpanRepository spans;
  private final LogRepository logs;
  private final MetricRepository metrics;

  public TelemetryConsumer(SpanRepository spans, LogRepository logs, MetricRepository metrics) {
    this.spans = spans;
    this.logs = logs;
    this.metrics = metrics;
  }

  @KafkaListener(
      topics = Topics.SPANS,
      groupId = "tx-monitor-telemetry",
      concurrency = "1",
      containerFactory = TelemetryKafkaConfig.BATCHES)
  public void receiveSpans(List<String> rows) {
    store(rows, spans::insert, "spans");
  }

  @KafkaListener(
      topics = Topics.LOGS,
      groupId = "tx-monitor-logs",
      concurrency = "1",
      containerFactory = TelemetryKafkaConfig.BATCHES)
  public void receiveLogs(List<String> rows) {
    store(rows, logs::insert, "logs");
  }

  @KafkaListener(
      topics = Topics.METRICS,
      groupId = "tx-monitor-metrics",
      concurrency = "1",
      containerFactory = TelemetryKafkaConfig.BATCHES)
  public void receiveMetrics(List<String> rows) {
    store(rows, metrics::insert, "metrics");
  }

  private static void store(List<String> rows, Consumer<List<String>> insert, String name) {
    try {
      insert.accept(rows);
    } catch (TelemetryException e) {
      if (e.isTemporary()) {
        throw e;
      }
      // Trying again would fail the same way and stop all later data.
      log.error("{} {} were dropped: {}", rows.size(), name, e.getMessage());
    }
  }
}
