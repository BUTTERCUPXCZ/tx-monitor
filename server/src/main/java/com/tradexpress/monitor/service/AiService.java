package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.AiView;
import com.tradexpress.monitor.dto.AiView.Model;
import com.tradexpress.monitor.dto.AiView.Numbers;
import com.tradexpress.monitor.dto.AiView.Point;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.repository.AiRepository;
import com.tradexpress.monitor.repository.AiRepository.Group;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Prepares the numbers of the AI page. */
@Service
@Profile("api")
public class AiService {
  private static final int MODELS = 20;

  private final AiRepository ai;
  private final Clock clock;

  public AiService(AiRepository ai, Clock clock) {
    this.ai = ai;
    this.clock = clock;
  }

  /** Without a project, all projects count. */
  public AiView overview(Long projectId, TimeRange range) {
    Instant now = clock.instant();
    Instant start = range.start(now);
    long step = range.step().toSeconds();
    Map<Long, Group> found =
        ai.perStep(projectId, start, step).stream()
            .collect(Collectors.toMap(group -> Long.valueOf(group.key()), Function.identity()));
    return new AiView(
        numbers(ai.total(projectId, start)),
        step,
        range.starts(now).stream()
            .map(time -> new Point(time, numbers(found.get(time.getEpochSecond()))))
            .toList(),
        ai.perModel(projectId, start, MODELS).stream()
            .map(group -> new Model(group.key(), group.provider(), numbers(group)))
            .toList());
  }

  private static Numbers numbers(Group group) {
    return group == null || group.count() == 0
        ? Numbers.NONE
        : new Numbers(
            group.count(),
            group.failed(),
            group.inputTokens(),
            group.outputTokens(),
            group.typicalMs(),
            group.slowMs());
  }
}
