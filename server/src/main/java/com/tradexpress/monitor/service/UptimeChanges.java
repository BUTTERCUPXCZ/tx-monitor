package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.dto.UptimeResult;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.UptimeRepository;
import com.tradexpress.monitor.repository.UptimeRepository.Due;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves a result and starts or ends the alert of its check, in one transaction. */
@Service
@Transactional
public class UptimeChanges {
  private final UptimeRepository uptime;
  private final AlertRepository alerts;
  private final AlertChanges changes;

  public UptimeChanges(UptimeRepository uptime, AlertRepository alerts, AlertChanges changes) {
    this.uptime = uptime;
    this.alerts = alerts;
    this.changes = changes;
  }

  public void save(Due check, UptimeResult result) {
    // The check may have been deleted or turned off while the address was being asked.
    Integer failures = uptime.countFailures(check.id(), result.up()).orElse(null);
    if (failures == null) {
      return;
    }
    uptime.insertResult(check.id(), check.plannedAt(), result);
    alerts
        .findRuleOfCheck(check.id())
        .filter(AlertRule::active)
        .ifPresent(rule -> {
          if (failures >= rule.threshold()) {
            changes.overLimit(rule, failures);
          } else if (result.up()) {
            changes.backToNormal(rule);
          }
        });
  }
}
