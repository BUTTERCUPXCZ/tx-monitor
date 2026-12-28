package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.SpanKind;
import com.tradexpress.monitor.dto.SpanRow;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/** Stores spans and calculates the performance numbers. */
@Repository
@Profile({"api", "telemetry"})
public class SpanRepository {
  /** FINAL leaves out copies of spans that an app sent twice. */
  private static final String SELECTED =
      """
       FROM spans FINAL
      WHERE project_id = {project:UInt64} AND kind = {kind:String}
        AND started_at >= {from:DateTime64(6, 'UTC')} AND started_at < {to:DateTime64(6, 'UTC')}
      """;

  private static final String NUMBERS =
      """
       count() AS count, countIf(failed) AS failed,
       quantileTDigest(0.5)(duration_us) / 1000 AS typical_ms,
       quantileTDigest(0.95)(duration_us) / 1000 AS slow_ms
      """;

  private final ClickHouse clickHouse;

  public SpanRepository(ClickHouse clickHouse) {
    this.clickHouse = clickHouse;
  }

  /** Which spans to calculate with. The end is not included. */
  public record Selection(long projectId, SpanKind kind, Instant from, Instant to) {
    private Map<String, Object> parameters() {
      Map<String, Object> parameters = new HashMap<>();
      parameters.put("project", projectId);
      parameters.put("kind", kind);
      parameters.put("from", ClickHouse.epoch(from));
      parameters.put("to", ClickHouse.epoch(to));
      return parameters;
    }
  }

  /** Numbers of one group. The key is empty for the total. */
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record Numbers(String key, long count, long failed, Double typicalMs, Double slowMs) {}

  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record Request(
      String traceId,
      String endpoint,
      Instant startedAt,
      double durationMs,
      boolean failed,
      int status,
      String environment) {}

  public void insert(List<String> rows) {
    clickHouse.insert("spans", rows);
  }

  public Numbers total(Selection selection) {
    return clickHouse
        .query("SELECT '' AS key," + NUMBERS + SELECTED, selection.parameters(), Numbers.class)
        .getFirst();
  }

  /** The key is the start of each step in Unix seconds. Steps without spans are left out. */
  public List<Numbers> perStep(Selection selection, long stepSeconds) {
    Map<String, Object> parameters = selection.parameters();
    parameters.put("step", stepSeconds);
    return clickHouse.query(
        "SELECT toString(intDiv(toUnixTimestamp(started_at), {step:UInt32}) * {step:UInt32}) AS key,"
            + NUMBERS
            + SELECTED
            + " GROUP BY key",
        parameters,
        Numbers.class);
  }

  public List<Numbers> slowestEndpoints(Selection selection, int limit) {
    Map<String, Object> parameters = selection.parameters();
    parameters.put("limit", limit);
    return clickHouse.query(
        "SELECT endpoint AS key,"
            + NUMBERS
            + SELECTED
            + " GROUP BY key ORDER BY slow_ms DESC, key LIMIT {limit:UInt32}",
        parameters,
        Numbers.class);
  }

  public List<Request> slowestRequests(
      Selection selection, String endpoint, boolean failedOnly, int limit) {
    Map<String, Object> parameters = selection.parameters();
    parameters.put("endpoint", ClickHouse.escape(endpoint));
    parameters.put("failedOnly", failedOnly ? 1 : 0);
    parameters.put("limit", limit);
    return clickHouse.query(
        """
        SELECT trace_id, endpoint, started_at, duration_us / 1000 AS duration_ms, failed, status,
               environment
        """
            + SELECTED
            + """
               AND ({endpoint:String} = '' OR endpoint = {endpoint:String})
               AND ({failedOnly:UInt8} = 0 OR failed)
             ORDER BY duration_us DESC, started_at LIMIT {limit:UInt32}
            """,
        parameters,
        Request.class);
  }

  public List<SpanRow> findByTrace(String traceId, int limit) {
    return clickHouse.query(
        "SELECT * FROM spans FINAL WHERE trace_id = {trace:String}"
            + " ORDER BY started_at, duration_us DESC LIMIT {limit:UInt32}",
        Map.of("trace", traceId, "limit", limit),
        SpanRow.class);
  }

  public void deleteProject(long projectId) {
    clickHouse.execute(
        "DELETE FROM spans WHERE project_id = {project:UInt64}", Map.of("project", projectId));
  }
}
