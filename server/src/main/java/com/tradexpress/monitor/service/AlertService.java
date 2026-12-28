package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.dto.AlertRuleRequest;
import com.tradexpress.monitor.dto.AlertRuleUpdate;
import com.tradexpress.monitor.dto.AlertView;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
@Transactional
public class AlertService {
  private static final int HISTORY = 50;

  private final AlertRepository alerts;
  private final ProjectRepository projects;
  private final Clock clock;

  public AlertService(AlertRepository alerts, ProjectRepository projects, Clock clock) {
    this.alerts = alerts;
    this.projects = projects;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<AlertRule> rules() {
    return alerts.findRules();
  }

  @Transactional(readOnly = true)
  public List<AlertView> history() {
    return alerts.findAlerts(HISTORY);
  }

  public void create(AlertRuleRequest request) {
    if (!projects.existsById(request.projectId())) {
      throw new NotFoundException();
    }
    alerts.insertRule(request.projectId(), request.kind(), request.threshold());
  }

  /** An alert that is turned off ends without a notification. */
  public void update(long id, AlertRuleUpdate update) {
    if (!alerts.updateRule(id, update.threshold(), update.active())) {
      throw new NotFoundException();
    }
    if (!update.active()) {
      alerts.end(id, clock.instant());
    }
  }

  public void delete(long id) {
    alerts.deleteRule(id);
  }
}
