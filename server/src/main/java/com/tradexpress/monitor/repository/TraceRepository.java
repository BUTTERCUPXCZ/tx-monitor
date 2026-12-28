package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.SpanKind;
import com.tradexpress.monitor.dto.TraceFilter;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/** Searches whole requests, which are spans with the same trace id. */
@Repository
@Profile("api")
public class TraceRepository {
  /** Steps of one request lie this close to its first one. Keeps the search to few days. */
  private static final Duration NEAR = Duration.ofHours(1);

  /**
   * Of all apps, only the very first step counts, so a request through three apps is found once. Of
   * one app, the step where the request arrived there counts.
   */
  private static final String SEARCH =
      """
      SELECT trace_id, endpoint, kind, started_at, duration_us / 1000 AS duration_ms, failed, status
        FROM spans FINAL
       WHERE started_at >= {from:DateTime64(6, 'UTC')}
         AND ((parent_id = '' AND {project:UInt64} = 0)
           OR (project_id = {project:UInt64} AND (parent_id = '' OR kind IN ('PAGE', 'SERVER'))))
         AND duration_us >= {minMs:UInt64} * 1000
         AND ({failedOnly:UInt8} = 0 OR failed)
         AND ({text:String} = '' OR trace_id = {text:String}
           OR positionCaseInsensitiveUTF8(endpoint, {text:String}) > 0)
       ORDER BY %s, trace_id, span_id LIMIT {limit:UInt32} OFFSET {offset:UInt32}
      """;

  private static final String CONTENTS =
      """
      SELECT trace_id, count() AS steps, countIf(failed) AS failed_steps,
             groupUniqArray(20)(project_id) AS project_ids
        FROM spans FINAL
       WHERE trace_id IN {ids:Array(String)}
         AND started_at >= {from:DateTime64(6, 'UTC')} AND started_at < {to:DateTime64(6, 'UTC')}
       GROUP BY trace_id
      """;

  private final ClickHouse clickHouse;

  public TraceRepository(ClickHouse clickHouse) {
    this.clickHouse = clickHouse;
  }

  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record Found(
      String traceId,
      String endpoint,
      SpanKind kind,
      Instant startedAt,
      double durationMs,
      boolean failed,
      int status) {}

  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record Contents(String traceId, long steps, long failedSteps, List<Long> projectIds) {}

  public List<Found> search(TraceFilter filter, Instant from, int limit) {
    Map<String, Object> parameters = new HashMap<>();
    parameters.put("project", Objects.requireNonNullElse(filter.projectId(), 0L));
    parameters.put("from", ClickHouse.epoch(from));
    parameters.put("minMs", Objects.requireNonNullElse(filter.minMs(), 0));
    parameters.put("failedOnly", Boolean.TRUE.equals(filter.failedOnly()) ? 1 : 0);
    parameters.put("text", ClickHouse.escape(Objects.requireNonNullElse(filter.q(), "").strip()));
    parameters.put("limit", limit);
    parameters.put("offset", Objects.requireNonNullElse(filter.offset(), 0));
    boolean slowest = Boolean.TRUE.equals(filter.slowestFirst());
    return clickHouse.query(
        SEARCH.formatted(slowest ? "duration_us DESC" : "started_at DESC"),
        parameters,
        Found.class);
  }

  /** What is inside the found requests. There must be at least one. */
  public List<Contents> contents(List<Found> found) {
    List<Instant> times = found.stream().map(Found::startedAt).sorted().toList();
    String ids =
        found.stream()
            .map(trace -> "'" + trace.traceId() + "'")
            .distinct()
            .collect(Collectors.joining(",", "[", "]"));
    return clickHouse.query(
        CONTENTS,
        Map.of(
            "ids", ids,
            "from", ClickHouse.epoch(times.getFirst().minus(NEAR)),
            "to", ClickHouse.epoch(times.getLast().plus(NEAR))),
        Contents.class);
  }
}
