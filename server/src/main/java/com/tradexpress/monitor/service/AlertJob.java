package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AlertKind;
import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.dto.TrafficKind;
import com.tradexpress.monitor.exception.TelemetryException;
import com.tradexpress.monitor.model.Platform;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.SpanRepository;
import com.tradexpress.monitor.repository.SpanRepository.Numbers;
import com.tradexpress.monitor.repository.SpanRepository.Selection;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

/** Compares the last minutes of each app with its limits. */
@Component
@Profile("telemetry")
public class AlertJob {
  private static final Logger log = LoggerFactory.getLogger(AlertJob.class);
  static final Duration WINDOW = Duration.ofMinutes(5);

  /** One slow request alone says little about an app. */
  static final int ENOUGH = 5;

  private final AlertRepository alerts;
  private final SpanRepository spans;
  private final AlertChanges changes;
  private final Clock clock;

  public AlertJob(AlertRepository alerts, SpanRepository spans, AlertChanges changes, Clock clock) {
    this.alerts = alerts;
    this.spans = spans;
    this.changes = changes;
    this.clock = clock;
  }

  @Scheduled(fixedDelayString = "${tx-monitor.alert-check:30s}")
  public void check() {
    try {
      alerts.findRules().stream()
          .filter(rule -> rule.active() && rule.kind() != AlertKind.DOWN)
          .forEach(this::check);
    } catch (TelemetryException | DataAccessException | TransactionException e) {
      // Without numbers nothing is known, so open alerts stay open.
      log.warn("Alerts were not checked: {}", e.getMessage());
    }
  }

  private void check(AlertRule rule) {
    Instant now = clock.instant();
    Numbers numbers =
        spans.total(new Selection(rule.projectId(), measured(rule), now.minus(WINDOW), now));
    double value =
        switch (rule.kind()) {
          case SLOW -> numbers.slowMs() == null ? 0 : numbers.slowMs();
          case FAILING -> numbers.failed() * 100.0 / Math.max(1, numbers.count());
          case DOWN -> throw new IllegalArgumentException("Uptime checks have their own job");
        };
    if (numbers.count() >= ENOUGH && value > rule.threshold()) {
      changes.overLimit(rule, value);
    } else if (rule.firingSince() != null) {
      changes.backToNormal(rule);
    }
  }

  /** Page loads are only timed, so a React app fails in the requests it sends. */
  private static TrafficKind measured(AlertRule rule) {
    if (rule.platform() != Platform.REACT) {
      return TrafficKind.SERVER;
    }
    return rule.kind() == AlertKind.SLOW ? TrafficKind.PAGE : TrafficKind.CLIENT;
  }
}
