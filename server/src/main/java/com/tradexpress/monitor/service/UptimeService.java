package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.dto.UptimeRequest;
import com.tradexpress.monitor.dto.UptimeUpdate;
import com.tradexpress.monitor.dto.UptimeView;
import com.tradexpress.monitor.dto.UptimeView.Point;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.repository.UptimeRepository;
import com.tradexpress.monitor.repository.UptimeRepository.StepNumbers;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
@Transactional
public class UptimeService {
  /** One lost answer is common, two in a row are a sign that the app is down. */
  private static final int FAILURES_IN_A_ROW = 2;

  private final UptimeRepository uptime;
  private final AlertRepository alerts;
  private final ProjectRepository projects;
  private final Clock clock;

  public UptimeService(
      UptimeRepository uptime, AlertRepository alerts, ProjectRepository projects, Clock clock) {
    this.uptime = uptime;
    this.alerts = alerts;
    this.projects = projects;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<UptimeView> list(TimeRange range) {
    Instant now = clock.instant();
    Map<Long, Map<Long, StepNumbers>> found =
        uptime.perStep(range.start(now), range.step().toSeconds()).stream()
            .collect(
                Collectors.groupingBy(
                    StepNumbers::checkId,
                    Collectors.toMap(StepNumbers::step, Function.identity())));
    return uptime.findAll().stream()
        .map(check -> {
          Map<Long, StepNumbers> steps = found.getOrDefault(check.id(), Map.of());
          return new UptimeView(
              check,
              range.starts(now).stream()
                  .map(time -> point(time, steps.get(time.getEpochSecond())))
                  .toList());
        })
        .toList();
  }

  public void create(UptimeRequest request) {
    if (!projects.existsById(request.projectId())) {
      throw new NotFoundException();
    }
    long id = uptime.insert(request.projectId(), request.name(), request.url());
    alerts.insertRuleOfCheck(request.projectId(), id, FAILURES_IN_A_ROW);
  }

  /** An open alert ends without a notification, because the check starts from the beginning. */
  public void update(long id, UptimeUpdate update) {
    Instant now = clock.instant();
    if (!uptime.update(id, update.name(), update.url(), update.active(), now)) {
      throw new NotFoundException();
    }
    alerts.findRuleOfCheck(id).ifPresent(rule -> alerts.end(rule.id(), now));
  }

  public void delete(long id) {
    uptime.delete(id);
  }

  private static Point point(Instant time, StepNumbers numbers) {
    return numbers == null
        ? new Point(time, 0, 0, null)
        : new Point(time, numbers.count(), numbers.failed(), numbers.typicalMs());
  }
}
