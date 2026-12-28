package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AppPerformance;
import com.tradexpress.monitor.dto.PerformanceView;
import com.tradexpress.monitor.dto.PerformanceView.Endpoint;
import com.tradexpress.monitor.dto.PerformanceView.Point;
import com.tradexpress.monitor.dto.PerformanceView.Totals;
import com.tradexpress.monitor.dto.RequestFilter;
import com.tradexpress.monitor.dto.RequestView;
import com.tradexpress.monitor.dto.SpanRow;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.dto.TraceFilter;
import com.tradexpress.monitor.dto.TraceSummary;
import com.tradexpress.monitor.dto.TraceView;
import com.tradexpress.monitor.dto.TraceView.Step;
import com.tradexpress.monitor.dto.TrafficKind;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.model.Platform;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.repository.SpanRepository;
import com.tradexpress.monitor.repository.SpanRepository.Numbers;
import com.tradexpress.monitor.repository.SpanRepository.Selection;
import com.tradexpress.monitor.repository.TraceRepository;
import com.tradexpress.monitor.repository.TraceRepository.Contents;
import com.tradexpress.monitor.repository.TraceRepository.Found;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Prepares the numbers of the performance page and the timeline of one request. */
@Service
@Profile("api")
public class PerformanceService {
  private static final int ENDPOINTS = 100;
  private static final int REQUESTS = 50;
  private static final int TRACES = 50;
  private static final int TRACE_STEPS = 500;
  private static final int TRACE_ERRORS = 50;
  private static final double SECONDS_PER_MINUTE = 60;

  private final SpanRepository spans;
  private final TraceRepository traces;
  private final EventRepository events;
  private final ProjectRepository projects;
  private final Clock clock;

  public PerformanceService(
      SpanRepository spans,
      TraceRepository traces,
      EventRepository events,
      ProjectRepository projects,
      Clock clock) {
    this.spans = spans;
    this.traces = traces;
    this.events = events;
    this.projects = projects;
    this.clock = clock;
  }

  /** Every app with its main numbers, also those without requests in the period. */
  public List<AppPerformance> apps(TimeRange range) {
    Instant now = clock.instant();
    Instant start = range.start(now);
    Instant end = start.plus(range.step().multipliedBy(range.steps()));
    double seconds = Duration.between(start, now).toSeconds();
    Map<TrafficKind, Map<Long, Numbers>> found =
        Stream.of(TrafficKind.PAGE, TrafficKind.SERVER)
            .collect(
                Collectors.toMap(
                    Function.identity(),
                    kind ->
                        spans.perProject(kind, start, end).stream()
                            .collect(
                                Collectors.toMap(
                                    numbers -> Long.valueOf(numbers.key()), Function.identity()))));
    return projects.findAll().stream()
        .map(project -> {
          TrafficKind kind =
              project.getPlatform() == Platform.REACT ? TrafficKind.PAGE : TrafficKind.SERVER;
          return app(project, kind, found.get(kind).get(project.getId()), seconds);
        })
        .toList();
  }

  public PerformanceView overview(long projectId, TrafficKind kind, TimeRange range) {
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
        new Totals(
            total.count(),
            total.failed(),
            known(total.typicalMs()),
            known(total.slowMs()),
            known(total.slowestMs()),
            known(total.apdex())),
        step,
        selection.goalMs(),
        points,
        spans.slowestEndpoints(selection, ENDPOINTS).stream()
            .map(n ->
                new Endpoint(
                    n.key(), n.count(), n.failed(), n.typicalMs(), n.slowMs(), n.slowestMs()))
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

  public List<TraceSummary> traces(TraceFilter filter) {
    List<Found> found = traces.search(filter, filter.range().start(clock.instant()), TRACES);
    if (found.isEmpty()) {
      return List.of();
    }
    Map<String, Contents> contents =
        traces.contents(found).stream()
            .collect(Collectors.toMap(Contents::traceId, Function.identity()));
    Map<Long, String> names =
        names(contents.values().stream().flatMap(content -> content.projectIds().stream()));
    return found.stream()
        .filter(trace -> contents.containsKey(trace.traceId()))
        .map(trace -> summary(trace, contents.get(trace.traceId()), names))
        .toList();
  }

  public TraceView trace(String traceId) {
    List<SpanRow> rows = spans.findByTrace(traceId, TRACE_STEPS);
    if (rows.isEmpty()) {
      throw new NotFoundException();
    }
    Map<Long, String> names = names(rows.stream().map(SpanRow::projectId));
    return new TraceView(
        rows.stream().map(row -> step(row, names.getOrDefault(row.projectId(), ""))).toList(),
        events.findByTrace(traceId, TRACE_ERRORS));
  }

  private Map<Long, String> names(Stream<Long> projectIds) {
    return projects.findAllById(projectIds.collect(Collectors.toSet())).stream()
        .collect(Collectors.toMap(Project::getId, Project::getName));
  }

  private static AppPerformance app(
      Project project, TrafficKind kind, Numbers numbers, double seconds) {
    boolean quiet = numbers == null;
    return new AppPerformance(
        project.getId(),
        project.getName(),
        project.getPlatform(),
        kind,
        quiet ? 0 : numbers.count(),
        quiet ? 0 : numbers.failed(),
        quiet ? 0 : numbers.count() / seconds,
        quiet ? null : numbers.slowestMs(),
        quiet ? null : numbers.apdex());
  }

  private static TraceSummary summary(Found trace, Contents contents, Map<Long, String> names) {
    return new TraceSummary(
        trace.traceId(),
        trace.endpoint(),
        trace.kind(),
        trace.startedAt(),
        trace.durationMs(),
        trace.failed(),
        trace.status(),
        contents.projectIds().stream().map(id -> names.getOrDefault(id, "")).sorted().toList(),
        contents.steps(),
        contents.failedSteps());
  }

  private static Point point(Instant time, Numbers numbers, TimeRange range, Instant now) {
    if (numbers == null) {
      return new Point(time, 0, 0, 0, null, null, null, null);
    }
    double perMinute = numbers.count() / (range.passed(time, now) / SECONDS_PER_MINUTE);
    return new Point(
        time,
        numbers.count(),
        numbers.failed(),
        perMinute,
        numbers.typicalMs(),
        numbers.slowMs(),
        numbers.slowestMs(),
        numbers.apdex());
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
