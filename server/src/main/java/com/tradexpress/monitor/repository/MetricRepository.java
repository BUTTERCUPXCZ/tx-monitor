package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.MetricInfo;
import com.tradexpress.monitor.dto.MetricKind;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/** Stores metrics and calculates their graphs. */
@Repository
@Profile({"api", "telemetry"})
public class MetricRepository {
  /**
   * First the growth since the previous measurement of the same instance, which starts again at
   * zero after a restart. Then one value per instance and step, and last the mean of the instances.
   */
  private static final String PER_STEP =
      """
      SELECT toString(step) AS key, any(kind) AS kind, any(unit) AS unit, avg(level) AS level,
             sum(growth) AS growth, sum(added) AS added
        FROM (
          SELECT step, instance, any(kind) AS kind, any(unit) AS unit, avg(value) AS level,
                 sum(more) AS growth, sum(more_samples) AS added
            FROM (
              SELECT intDiv(toUnixTimestamp(measured_at), {step:UInt32}) * {step:UInt32} AS step,
                     instance, kind, unit, value,
                     row_number() OVER w = 1 AS first,
                     first AND started_at < {from:DateTime64(6, 'UTC')} AS unknown,
                     first OR value < lagInFrame(value) OVER w
                       OR samples < lagInFrame(samples) OVER w AS fresh,
                     multiIf(NOT cumulative OR (fresh AND NOT unknown), value, unknown, 0,
                             value - lagInFrame(value) OVER w) AS more,
                     multiIf(NOT cumulative OR (fresh AND NOT unknown), toInt64(samples), unknown, 0,
                             toInt64(samples) - toInt64(lagInFrame(samples) OVER w)) AS more_samples
                FROM metrics FINAL
               WHERE project_id = {project:UInt64} AND metric = {metric:String}
                 AND measured_at >= {from:DateTime64(6, 'UTC')}
              WINDOW w AS (PARTITION BY instance ORDER BY measured_at
                           ROWS BETWEEN 1 PRECEDING AND CURRENT ROW)
            )
           GROUP BY step, instance
        )
       GROUP BY step
      """;

  private final ClickHouse clickHouse;

  public MetricRepository(ClickHouse clickHouse) {
    this.clickHouse = clickHouse;
  }

  /** One step of a graph. The key is its start in Unix seconds. */
  public record StepNumbers(
      String key, MetricKind kind, String unit, Double level, double growth, long added) {}

  public void insert(List<String> rows) {
    clickHouse.insert("metrics", rows);
  }

  public List<StepNumbers> perStep(long projectId, String metric, Instant from, long stepSeconds) {
    return clickHouse.query(
        PER_STEP,
        Map.of(
            "project",
            projectId,
            "metric",
            ClickHouse.escape(metric),
            "from",
            ClickHouse.epoch(from),
            "step",
            stepSeconds),
        StepNumbers.class);
  }

  public List<MetricInfo> findNames(long projectId, Instant since) {
    return clickHouse.query(
        """
        SELECT metric AS name, any(kind) AS kind, any(unit) AS unit FROM metrics
         WHERE project_id = {project:UInt64} AND measured_at >= {since:DateTime64(6, 'UTC')}
         GROUP BY metric ORDER BY metric
        """,
        Map.of("project", projectId, "since", ClickHouse.epoch(since)),
        MetricInfo.class);
  }

  public void deleteProject(long projectId) {
    clickHouse.execute(
        "DELETE FROM metrics WHERE project_id = {project:UInt64}", Map.of("project", projectId));
  }
}
