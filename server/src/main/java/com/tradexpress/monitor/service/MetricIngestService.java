package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.dto.MetricRow;
import com.tradexpress.monitor.messaging.MetricPublisher;
import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Limits and publishes the metrics of one request. */
@Service
@Profile("api")
public class MetricIngestService {
  private final MetricReader reader;
  private final DailyLimiter limiter;
  private final MetricPublisher publisher;

  public MetricIngestService(MetricReader reader, DailyLimiter limiter, MetricPublisher publisher) {
    this.reader = reader;
    this.limiter = limiter;
    this.publisher = publisher;
  }

  public IngestResult ingest(long projectId, ExportMetricsServiceRequest request) {
    List<MetricRow> metrics = reader.read(projectId, request);
    int allowed = limiter.acquire(DailyLimiter.Data.METRICS, projectId, metrics.size());
    if (allowed > 0) {
      publisher.publish(metrics.subList(0, allowed));
    }
    return new IngestResult(allowed, metrics.size() - allowed);
  }
}
