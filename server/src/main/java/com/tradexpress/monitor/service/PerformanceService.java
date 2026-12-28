package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.PerformanceView;
import com.tradexpress.monitor.dto.PerformanceView.Endpoint;
import com.tradexpress.monitor.dto.PerformanceView.Point;
import com.tradexpress.monitor.dto.PerformanceView.Totals;
import com.tradexpress.monitor.dto.RequestFilter;
import com.tradexpress.monitor.dto.RequestView;
import com.tradexpress.monitor.dto.SpanKind;
import com.tradexpress.monitor.dto.SpanRow;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.dto.TraceView;
import com.tradexpress.monitor.dto.TraceView.Step;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.repository.SpanRepository;
import com.tradexpress.monitor.repository.SpanRepository.Numbers;
import com.tradexpress.monitor.repository.SpanRepository.Selection;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Prepares the numbers of the performance page and the timeline of one request. */
@Service
@Profile("api")
public class PerformanceService {
  private static final int ENDPOINTS = 10;
  private static final int REQUESTS = 50;
  private static final int TRACE_STEPS = 500;
  private static final int TRACE_ERRORS = 50;
  private static final double SECONDS_PER_MINUTE = 60;

  private final SpanRepository spans;
  private final EventRepository events;
  private final ProjectRepository projects;
  private final Clock clock;

  public PerformanceService(
      SpanRepository spans, EventRepository events, ProjectRepository projects, Clock clock) {
    this.spans = spans;
    this.events = events;
    this.projects = projects;
    this.clock = clock;
  }

  public PerformanceView overview(long projectId, SpanKind kind, TimeRange range) {
    Instant now = clock.instant();
    Instant start = range.start(now);
    var selection =
        new Selection(projectId, kind, start, start.plus(range.step().multipliedBy(range.steps())));
    long step = range.step().toSeconds();
    Map<Long, Numbers> found =
        spans.perStep(selection, step).stream()
            .collect(Collectors.toMap(numbers -> Long.valueOf(numbers.key()), Function.identity()));
    List<Point> points =
        range.starts(now).stream()
            .map(time -> point(time, found.get(time.getEpochSecond()), range, now))
            .toList();
    Numbers total = spans.total(selection);
    return new PerformanceView(
        new Totals(total.count(), total.failed(), known(total.typicalMs()), known(total.slowMs())),
        step,
        points,
        spans.slowestEndpoints(selection, ENDPOINTS).stream()
            .map(n -> new Endpoint(n.key(), n.count(), n.failed(), n.typicalMs(), n.slowMs()))
            .toList());
  }

  public List<RequestView> slowestRequests(RequestFilter filter) {
    var selection = new Selection(filter.projectId(), filter.kind(), filter.from(), filter.to());
    String endpoint = Objects.requireNonNullElse(filter.endpoint(), "");
    return spans
        .slowestRequests(selection, endpoint, Boolean.TRUE.equals(filter.failedOnly()), REQUESTS)
        .stream()
        .map(r ->
            new RequestView(
                r.traceId(),
                r.endpoint(),
                r.startedAt(),
                r.durationMs(),
                r.failed(),
                r.status(),
                r.environment()))
        .toList();
  }

  public TraceView trace(String traceId) {
    List<SpanRow> rows = spans.findByTrace(traceId, TRACE_STEPS);
    if (rows.isEmpty()) {
      throw new NotFoundException();
    }
    Map<Long, String> names =
        projects
            .findAllById(rows.stream().map(SpanRow::projectId).collect(Collectors.toSet()))
            .stream()
            .collect(Collectors.toMap(Project::getId, Project::getName));
    return new TraceView(
        rows.stream().map(row -> step(row, names.getOrDefault(row.projectId(), ""))).toList(),
        events.findByTrace(traceId, TRACE_ERRORS));
  }

  private static Point point(Instant time, Numbers numbers, TimeRange range, Instant now) {
    if (numbers == null) {
      return new Point(time, 0, 0, 0, null, null);
    }
    double perMinute = numbers.count() / (range.passed(time, now) / SECONDS_PER_MINUTE);
    return new Point(
        time, numbers.count(), numbers.failed(), perMinute, numbers.typicalMs(), numbers.slowMs());
  }

  /** ClickHouse has no answer for the time of zero requests. */
  private static double known(Double value) {
    return value == null || value.isNaN() ? 0 : value;
  }

  private static Step step(SpanRow row, String projectName) {
    return new Step(
        row.spanId(),
        row.parentId(),
        row.projectId(),
        projectName,
        row.kind(),
        row.name(),
        row.endpoint(),
        row.startedAt(),
        row.durationUs() / 1000.0,
        row.failed(),
        row.status(),
        row.attributes());
  }
}
