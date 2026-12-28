package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.dto.SpanRow;
import com.tradexpress.monitor.messaging.SpanPublisher;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Limits, filters and publishes the performance data of one request. */
@Service
@Profile("api")
public class SpanIngestService {
  private final SpanReader reader;
  private final DailyLimiter limiter;
  private final SpanPublisher publisher;

  public SpanIngestService(SpanReader reader, DailyLimiter limiter, SpanPublisher publisher) {
    this.reader = reader;
    this.limiter = limiter;
    this.publisher = publisher;
  }

  public IngestResult ingest(long projectId, ExportTraceServiceRequest request, boolean json) {
    List<SpanRow> spans = reader.read(projectId, request, json);
    int allowed = limiter.acquire(DailyLimiter.Data.SPANS, projectId, spans.size());
    if (allowed > 0) {
      publisher.publish(spans.subList(0, allowed));
    }
    return new IngestResult(allowed, spans.size() - allowed);
  }
}
