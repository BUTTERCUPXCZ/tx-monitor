package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.MetricInfo;
import com.tradexpress.monitor.dto.MetricKind;
import com.tradexpress.monitor.dto.MetricView;
import com.tradexpress.monitor.dto.MetricView.Point;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.repository.MetricRepository;
import com.tradexpress.monitor.repository.MetricRepository.StepNumbers;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Prepares the graph of one metric. */
@Service
@Profile("api")
public class MetricService {
  private static final Duration NAMES_FROM = Duration.ofDays(7);
  private static final double SECONDS_PER_MINUTE = 60;

  private final MetricRepository metrics;
  private final Clock clock;

  public MetricService(MetricRepository metrics, Clock clock) {
    this.metrics = metrics;
    this.clock = clock;
  }

  public List<MetricInfo> names(long projectId) {
    return metrics.findNames(projectId, clock.instant().minus(NAMES_FROM));
  }

  public MetricView view(long projectId, String metric, TimeRange range) {
    Instant now = clock.instant();
    Instant start = range.start(now);
    long step = range.step().toSeconds();
    Map<Long, StepNumbers> found =
        metrics.perStep(projectId, metric, start, step).stream()
            .collect(Collectors.toMap(n -> Long.valueOf(n.key()), Function.identity()));
    List<Point> points =
        range.starts(now).stream()
            .map(time -> new Point(time, value(found.get(time.getEpochSecond()), range, time, now)))
            .toList();
    return found.values().stream()
        .findAny()
        .map(any -> new MetricView(any.kind(), any.unit(), points))
        .orElse(new MetricView(MetricKind.LEVEL, "", points));
  }

  private static Double value(StepNumbers numbers, TimeRange range, Instant time, Instant now) {
    if (numbers == null) {
      return null;
    }
    return switch (numbers.kind()) {
      case LEVEL -> numbers.level();
      case COUNTER -> numbers.growth() / (range.passed(time, now) / SECONDS_PER_MINUTE);
      case AVERAGE -> numbers.added() == 0 ? null : numbers.growth() / numbers.added();
    };
  }
}
