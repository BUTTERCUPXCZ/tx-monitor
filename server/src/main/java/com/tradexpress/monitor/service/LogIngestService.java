package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.dto.KnownProject;
import com.tradexpress.monitor.dto.LogRow;
import com.tradexpress.monitor.messaging.LogPublisher;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Limits, filters and publishes the logs of one request. */
@Service
@Profile("api")
public class LogIngestService {
  private final LogReader reader;
  private final DailyLimiter limiter;
  private final LogPublisher publisher;

  public LogIngestService(LogReader reader, DailyLimiter limiter, LogPublisher publisher) {
    this.reader = reader;
    this.limiter = limiter;
    this.publisher = publisher;
  }

  /** Does nothing for a project that has not turned logs on. */
  public IngestResult ingest(KnownProject project, ExportLogsServiceRequest request, boolean json) {
    if (!project.storeLogs()) {
      return new IngestResult(0, 0);
    }
    List<LogRow> logs = reader.read(project.id(), request, json);
    int allowed = limiter.acquire(DailyLimiter.Data.LOGS, project.id(), logs.size());
    if (allowed > 0) {
      publisher.publish(logs.subList(0, allowed));
    }
    return new IngestResult(allowed, logs.size() - allowed);
  }
}
