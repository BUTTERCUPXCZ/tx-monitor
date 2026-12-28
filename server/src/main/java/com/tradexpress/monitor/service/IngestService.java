package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.dto.RawError;
import com.tradexpress.monitor.messaging.ErrorPublisher;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Limits, filters and publishes the errors of one request. */
@Service
@Profile("api")
public class IngestService {
  private final ErrorRateLimiter limiter;
  private final PrivacyFilter filter;
  private final ErrorPublisher publisher;

  public IngestService(ErrorRateLimiter limiter, PrivacyFilter filter, ErrorPublisher publisher) {
    this.limiter = limiter;
    this.filter = filter;
    this.publisher = publisher;
  }

  public IngestResult ingest(long projectId, List<RawError> errors) {
    int allowed = limiter.acquire(projectId, errors.size());
    List<ErrorMessage> filtered =
        errors.stream().limit(allowed).map(error -> filter.filter(projectId, error)).toList();
    if (!filtered.isEmpty()) {
      publisher.publish(filtered);
    }
    return new IngestResult(allowed, errors.size() - allowed);
  }
}
