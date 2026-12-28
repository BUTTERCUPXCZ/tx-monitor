package com.tradexpress.monitor.repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/** Calculates the numbers of AI calls, which are stored as spans. */
@Repository
@Profile("api")
public class AiRepository {
  private static final String NUMBERS =
      """
       any(attributes['gen_ai.provider.name']) AS provider,
       count() AS count, countIf(failed) AS failed,
       sum(toUInt64OrZero(attributes['gen_ai.usage.input_tokens'])) AS input_tokens,
       sum(toUInt64OrZero(attributes['gen_ai.usage.output_tokens'])) AS output_tokens,
       quantileTDigest(0.5)(duration_us) / 1000 AS typical_ms,
       quantileTDigest(0.95)(duration_us) / 1000 AS slow_ms
        FROM spans FINAL
       WHERE ({project:UInt64} = 0 OR project_id = {project:UInt64}) AND kind = 'AI'
         AND started_at >= {from:DateTime64(6, 'UTC')}
      """;

  private static final long ALL = 0;

  private final ClickHouse clickHouse;

  public AiRepository(ClickHouse clickHouse) {
    this.clickHouse = clickHouse;
  }

  /** Numbers of one group: a step in Unix seconds, a model, or everything. */
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record Group(
      String key,
      String provider,
      long count,
      long failed,
      long inputTokens,
      long outputTokens,
      Double typicalMs,
      Double slowMs) {}

  /** Without a project, all projects count. */
  public Group total(Long projectId, Instant from) {
    return query("SELECT '' AS key," + NUMBERS, projectId, from, Map.of()).getFirst();
  }

  public List<Group> perStep(Long projectId, Instant from, long stepSeconds) {
    return query(
        "SELECT toString(intDiv(toUnixTimestamp(started_at), {step:UInt32}) * {step:UInt32}) AS key,"
            + NUMBERS
            + " GROUP BY key",
        projectId,
        from,
        Map.of("step", stepSeconds));
  }

  public List<Group> perModel(Long projectId, Instant from, int limit) {
    return query(
        "SELECT endpoint AS key,"
            + NUMBERS
            + " GROUP BY key ORDER BY input_tokens + output_tokens DESC, key LIMIT {limit:UInt32}",
        projectId,
        from,
        Map.of("limit", limit));
  }

  private List<Group> query(String sql, Long projectId, Instant from, Map<String, ?> more) {
    Map<String, Object> parameters = new HashMap<>(more);
    parameters.put("project", projectId == null ? ALL : projectId);
    parameters.put("from", ClickHouse.epoch(from));
    return clickHouse.query(sql, parameters, Group.class);
  }
}
