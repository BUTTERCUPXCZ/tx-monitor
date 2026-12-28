package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.UptimeCheck;
import com.tradexpress.monitor.dto.UptimeResult;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UptimeRepository {
  private final JdbcClient jdbc;

  public UptimeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** A check whose time has come. */
  public record Due(long id, String url, Instant plannedAt) {}

  /** One step of the history. The step is its start in Unix seconds. */
  public record StepNumbers(long checkId, long step, long count, long failed, Double typicalMs) {}

  /**
   * Takes the checks that are due and plans their next time. Other workers skip them. After a
   * pause, such as a sleeping laptop, the missed times are not made up for.
   */
  public List<Due> takeDue(Instant now, Duration interval, int limit) {
    return jdbc.sql(
            """
            UPDATE uptime_checks
               SET next_check_at = CASE
                     WHEN next_check_at + make_interval(secs => :interval) > :now THEN next_check_at
                     ELSE :now END + make_interval(secs => :interval)
             WHERE id IN (SELECT id FROM uptime_checks WHERE active AND next_check_at <= :now
                           ORDER BY next_check_at LIMIT :limit FOR UPDATE SKIP LOCKED)
            RETURNING id, url, next_check_at - make_interval(secs => :interval) AS planned_at
            """)
        .param("now", utc(now))
        .param("interval", interval.toMillis() / 1000.0)
        .param("limit", limit)
        .query(Due.class)
        .list();
  }

  /** Returns the failures in a row, or nothing when the check was deleted or turned off. */
  public Optional<Integer> countFailures(long id, boolean up) {
    return jdbc.sql(
            """
            UPDATE uptime_checks SET failures = CASE WHEN ? THEN 0 ELSE failures + 1 END
             WHERE id = ? AND active RETURNING failures
            """)
        .params(up, id)
        .query(Integer.class)
        .optional();
  }

  public void insertResult(long checkId, Instant at, UptimeResult result) {
    jdbc.sql(
            """
            INSERT INTO uptime_results (check_id, checked_at, up, duration_ms, problem)
            VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING
            """)
        .params(checkId, utc(at), result.up(), result.durationMs(), result.problem())
        .update();
  }

  public List<UptimeCheck> findAll() {
    return jdbc.sql(
            """
            SELECT c.id, c.project_id, p.name AS project_name, c.name, c.url, c.active,
                   r.up, r.checked_at, r.duration_ms, r.problem
              FROM uptime_checks c
              JOIN projects p ON p.id = c.project_id
              LEFT JOIN LATERAL (SELECT * FROM uptime_results WHERE check_id = c.id
                                  ORDER BY checked_at DESC LIMIT 1) r ON true
             ORDER BY c.name, c.id
            """)
        .query(UptimeCheck.class)
        .list();
  }

  /** The times are only of successful checks. */
  public List<StepNumbers> perStep(Instant from, long stepSeconds) {
    return jdbc.sql(
            """
            SELECT check_id, floor(extract(epoch FROM checked_at) / :step)::bigint * :step AS step,
                   count(*) AS count, count(*) FILTER (WHERE NOT up) AS failed,
                   percentile_cont(0.5) WITHIN GROUP (ORDER BY duration_ms) FILTER (WHERE up)
                     AS typical_ms
              FROM uptime_results WHERE checked_at >= :from
             GROUP BY 1, 2
            """)
        .param("from", utc(from))
        .param("step", stepSeconds)
        .query(StepNumbers.class)
        .list();
  }

  public long insert(long projectId, String name, String url) {
    return jdbc.sql(
            "INSERT INTO uptime_checks (project_id, name, url) VALUES (?, ?, ?) RETURNING id")
        .params(projectId, name, url)
        .query(Long.class)
        .single();
  }

  /** Counts failures from zero again and checks at once. Returns whether the check exists. */
  public boolean update(long id, String name, String url, boolean active, Instant now) {
    return jdbc.sql(
                """
                UPDATE uptime_checks
                   SET name = ?, url = ?, active = ?, failures = 0, next_check_at = ? WHERE id = ?
                """)
            .params(name, url, active, utc(now), id)
            .update()
        == 1;
  }

  public void delete(long id) {
    jdbc.sql("DELETE FROM uptime_checks WHERE id = ?").param(id).update();
  }

  public void deleteResultsBefore(Instant limit) {
    jdbc.sql("DELETE FROM uptime_results WHERE checked_at < ?").param(utc(limit)).update();
  }

  private static OffsetDateTime utc(Instant time) {
    return time.atOffset(ZoneOffset.UTC);
  }
}
