package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.Grouping;
import com.tradexpress.monitor.dto.IssueChange;
import com.tradexpress.monitor.dto.IssueFilter;
import com.tradexpress.monitor.dto.IssueView;
import com.tradexpress.monitor.dto.Page;
import com.tradexpress.monitor.model.IssueStatus;
import com.tradexpress.monitor.model.Platform;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class IssueRepository {
  /** One statement counts, reopens and creates, so parallel workers cannot lose an event. */
  private static final String RECORD =
      """
      INSERT INTO issues (project_id, fingerprint, grouping_version, exception_type, title, location,
                          level, first_seen, last_seen)
      VALUES (:projectId, :fingerprint, :version, :exceptionType, :title, :location, :level, :at, :at)
      ON CONFLICT (project_id, fingerprint) DO UPDATE SET
        event_count = issues.event_count + 1,
        first_seen = LEAST(issues.first_seen, EXCLUDED.first_seen),
        last_seen = GREATEST(issues.last_seen, EXCLUDED.last_seen),
        title = EXCLUDED.title,
        location = EXCLUDED.location,
        level = EXCLUDED.level,
        status = CASE WHEN issues.status = 'RESOLVED' AND :receivedAt > issues.resolved_at
                      THEN 'OPEN' ELSE issues.status END
      RETURNING new.id AS issue_id,
        CASE WHEN old.id IS NULL THEN 'CREATED'
             WHEN old.status <> new.status THEN 'REOPENED'
             ELSE 'UPDATED' END AS kind,
        new.event_count
      """;

  private static final String FROM = " FROM issues i JOIN projects p ON p.id = i.project_id ";
  private static final String COLUMNS =
      """
      SELECT i.id, i.project_id, p.name AS project_name, p.platform, i.exception_type, i.title,
             i.location, i.level, i.status, i.event_count, i.first_seen, i.last_seen
      """;

  private final JdbcClient jdbc;

  public IssueRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public record Recorded(long issueId, IssueChange.Kind kind, long eventCount) {}

  /** Adds one event to its issue and says what that changed. */
  public Recorded record(ErrorMessage error, Grouping grouping) {
    return jdbc.sql(RECORD)
        .param("projectId", error.projectId())
        .param("fingerprint", grouping.fingerprint())
        .param("version", Grouping.VERSION)
        .param("exceptionType", error.exceptionType())
        .param("title", grouping.title())
        .param("location", grouping.location())
        .param("level", error.level().name())
        .param("at", Timestamp.from(error.occurredAt()))
        .param("receivedAt", Timestamp.from(error.receivedAt()))
        .query(Recorded.class)
        .single();
  }

  public List<Long> findWithMoreEventsThan(int count) {
    return jdbc.sql("SELECT id FROM issues WHERE event_count > ?")
        .param(count)
        .query(Long.class)
        .list();
  }

  public Optional<IssueView> findById(long id) {
    return jdbc.sql(COLUMNS + FROM + "WHERE i.id = ?").param(id).query(IssueView.class).optional();
  }

  public Page<IssueView> search(IssueFilter filter) {
    List<String> conditions = new ArrayList<>(List.of("TRUE"));
    Map<String, Object> params = new HashMap<>();
    add(conditions, params, "i.project_id = :projectId", "projectId", filter.projectId());
    add(conditions, params, "i.status = :status", "status", name(filter.status()));
    add(conditions, params, "i.level = :level", "level", name(filter.level()));
    if (filter.side() != null) {
      List<String> platforms =
          Arrays.stream(Platform.values()).filter(filter.side()::includes).map(Enum::name).toList();
      add(conditions, params, "p.platform IN (:platforms)", "platforms", platforms);
    }
    add(conditions, params, eventHas("environment"), "environment", filter.environment());
    add(conditions, params, eventHas("release"), "release", filter.release());
    if (filter.q() != null && !filter.q().isBlank()) {
      add(
          conditions,
          params,
          "concat_ws(' ', i.exception_type, i.title, i.location) ILIKE :q",
          "q",
          "%" + filter.q().strip().replaceAll("([\\\\%_])", "\\\\$1") + "%");
    }
    String where = "WHERE " + String.join(" AND ", conditions);
    long total =
        jdbc.sql("SELECT count(*)" + FROM + where).params(params).query(Long.class).single();
    List<IssueView> items =
        jdbc.sql(
                COLUMNS
                    + FROM
                    + where
                    + " ORDER BY "
                    + filter.sort().sql()
                    + ", i.id DESC LIMIT :limit OFFSET :offset")
            .params(params)
            .param("limit", filter.size())
            .param("offset", filter.page() * filter.size())
            .query(IssueView.class)
            .list();
    return new Page<>(items, total);
  }

  /** Returns the issues whose status really changed. */
  public List<Long> updateStatus(List<Long> ids, IssueStatus status, Instant now) {
    return jdbc.sql(
            """
            UPDATE issues SET status = :status,
              resolved_at = CASE WHEN :status = 'RESOLVED' THEN CAST(:now AS timestamptz) END
            WHERE id IN (:ids) AND status <> :status RETURNING id
            """)
        .param("status", status.name())
        .param("now", Timestamp.from(now))
        .param("ids", ids)
        .query(Long.class)
        .list();
  }

  private static void add(
      List<String> conditions, Map<String, Object> params, String sql, String name, Object value) {
    if (value != null) {
      conditions.add(sql);
      params.put(name, value);
    }
  }

  private static String eventHas(String column) {
    return "EXISTS (SELECT 1 FROM events e WHERE e.issue_id = i.id AND e.%1$s = :%1$s)"
        .formatted(column);
  }

  private static String name(Enum<?> value) {
    return value == null ? null : value.name();
  }
}
