package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AlertChange;
import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.OutboxRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Opens and closes alerts, and notes each change in the outbox in the same transaction. */
@Service
@Transactional
public class AlertChanges {
  private final AlertRepository alerts;
  private final OutboxRepository outbox;
  private final JsonMapper json;
  private final Clock clock;

  public AlertChanges(
      AlertRepository alerts, OutboxRepository outbox, JsonMapper json, Clock clock) {
    this.alerts = alerts;
    this.outbox = outbox;
    this.json = json;
    this.clock = clock;
  }

  public void overLimit(AlertRule rule, double value) {
    Instant now = clock.instant();
    if (alerts.start(rule.id(), rule.threshold(), value, now)) {
      outbox.add(rule.id(), json.writeValueAsString(AlertChange.started(rule, value, now)));
    } else {
      alerts.updateWorst(rule.id(), value);
    }
  }

  public void backToNormal(AlertRule rule) {
    Instant now = clock.instant();
    if (alerts.end(rule.id(), now)) {
      outbox.add(rule.id(), json.writeValueAsString(AlertChange.ended(rule, now)));
    }
  }
}
