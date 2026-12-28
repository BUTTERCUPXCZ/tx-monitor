package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.dto.AlertRuleRequest;
import com.tradexpress.monitor.dto.AlertRuleUpdate;
import com.tradexpress.monitor.dto.AlertView;
import com.tradexpress.monitor.service.AlertService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1")
public class AlertController {
  private final AlertService alerts;

  public AlertController(AlertService alerts) {
    this.alerts = alerts;
  }

  @GetMapping("/alert-rules")
  public List<AlertRule> rules() {
    return alerts.rules();
  }

  @PostMapping("/alert-rules")
  @ResponseStatus(HttpStatus.CREATED)
  public void create(@Valid @RequestBody AlertRuleRequest request) {
    alerts.create(request);
  }

  @PatchMapping("/alert-rules/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void update(@PathVariable long id, @Valid @RequestBody AlertRuleUpdate update) {
    alerts.update(id, update);
  }

  @DeleteMapping("/alert-rules/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    alerts.delete(id);
  }

  @GetMapping("/alerts")
  public List<AlertView> history() {
    return alerts.history();
  }
}
