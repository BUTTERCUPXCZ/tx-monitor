package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.EventSummary;
import com.tradexpress.monitor.dto.FilterOptions;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads and writes events with plain SQL, because JPA has no "insert unless it exists". */
@Repository
public class EventRepository {
  /**
   * The second copy of an error adds its details to the first one: a log has the message, and a
   * span has the request. Only a newly inserted row has no old ID.
   */
  private static final String INSERT =
      """
      INSERT INTO events (project_id, error_id, source, level, exception_type, message, trace_id,
                          span_id, service_name, environment, release, payload, occurred_at,
                          received_at)
      VALUES (:projectId, :errorId, :source, :level, :exceptionType, :message, :traceId,
              :spanId, :serviceName, :environment, :release, CAST(:payload AS jsonb), :occurredAt,
              :receivedAt)
      ON CONFLICT (project_id, error_id) DO UPDATE
        SET payload = jsonb_set(events.payload, '{attributes}',
              (EXCLUDED.payload -> 'attributes') || (events.payload -> 'attributes'))
        WHERE events.source <> EXCLUDED.source
      RETURNING CASE WHEN old.id IS NULL THEN new.id END AS inserted_id
      """;

  private static final String SUMMARY =
      """
      SELECT e.id, e.issue_id, p.name AS project_name, e.exception_type, left(e.message, 300) AS message,
             e.environment, e.release, e.trace_id, e.occurred_at
      FROM events e JOIN projects p ON p.id = e.project_id
      """;

  private final JdbcClient jdbc;

  public EventRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** A stored event that is not in an issue yet. */
  public record Ungrouped(long id, String payload) {}

  /** An event with its raw stored message. */
  public record Stored(long id, Long issueId, String payload) {}

  /** Returns the new row's ID, or nothing when the same error was saved before. */
  public OptionalLong insertIfAbsent(ErrorMessage error, String payload) {
    Optional<Long> id =
        jdbc.sql(INSERT)
            .param("projectId", error.projectId())
            .param("errorId", error.errorId())
            .param("source", error.source().name())
            .param("level", error.level().name())
            .param("exceptionType", error.exceptionType())
            .param("message", error.message())
            .param("traceId", error.traceId())
            .param("spanId", error.spanId())
            .param("serviceName", error.serviceName())
            .param("environment", error.environment())
            .param("release", error.release())
            .param("payload", payload)
            .param("occurredAt", Timestamp.from(error.occurredAt()))
            .param("receivedAt", Timestamp.from(error.receivedAt()))
            .query((row, number) -> Optional.ofNullable(row.getObject("inserted_id", Long.class)))
            .optional()
            .flatMap(found -> found);
    return id.map(OptionalLong::of).orElseGet(OptionalLong::empty);
  }

  public void attach(long eventId, long issueId) {
    jdbc.sql("UPDATE events SET issue_id = ? WHERE id = ?").params(issueId, eventId).update();
  }

  public List<Ungrouped> findUngrouped(long afterId, int limit) {
    return jdbc.sql(
            "SELECT id, payload FROM events WHERE issue_id IS NULL AND id > ? ORDER BY id LIMIT ?")
        .params(afterId, limit)
        .query(Ungrouped.class)
        .list();
  }

  public List<EventSummary> findByIssue(long issueId, Long beforeId, int limit) {
    return jdbc.sql(
            SUMMARY
                + " WHERE e.issue_id = :issueId AND e.id < :before ORDER BY e.id DESC LIMIT :limit")
        .param("issueId", issueId)
        .param("before", beforeId == null ? Long.MAX_VALUE : beforeId)
        .param("limit", limit)
        .query(EventSummary.class)
        .list();
  }

  public Optional<Stored> findById(long id) {
    return jdbc.sql("SELECT id, issue_id, payload FROM events WHERE id = ?")
        .param(id)
        .query(Stored.class)
        .optional();
  }

  public List<EventSummary> findRelated(long id, int limit) {
    return jdbc.sql(
            SUMMARY
                + """
                 WHERE e.id <> :id AND e.trace_id = (SELECT trace_id FROM events WHERE id = :id)
                 ORDER BY e.occurred_at LIMIT :limit
                """)
        .param("id", id)
        .param("limit", limit)
        .query(EventSummary.class)
        .list();
  }

  public List<EventSummary> findByTrace(String traceId, int limit) {
    return jdbc.sql(SUMMARY + " WHERE e.trace_id = ? ORDER BY e.occurred_at LIMIT ?")
        .params(traceId, limit)
        .query(EventSummary.class)
        .list();
  }

  public FilterOptions findFilterOptions() {
    return new FilterOptions(distinct("environment"), distinct("release"));
  }

  /** The column name is always a constant from this class. */
  private List<String> distinct(String column) {
    return jdbc.sql(
            "SELECT DISTINCT %1$s FROM events WHERE %1$s IS NOT NULL ORDER BY 1 LIMIT 200"
                .formatted(column))
        .query(String.class)
        .list();
  }

  /** Keeps the newest events of an issue. Deletes at most one batch of the others, oldest first. */
  public int deleteBeyondNewest(long issueId, int kept, int batch) {
    return jdbc.sql(
            """
            DELETE FROM events WHERE id IN
              (SELECT id FROM events WHERE issue_id = :issueId AND id <=
                (SELECT id FROM events WHERE issue_id = :issueId ORDER BY id DESC OFFSET :kept LIMIT 1)
               ORDER BY id LIMIT :batch)
            """)
        .param("issueId", issueId)
        .param("kept", kept)
        .param("batch", batch)
        .update();
  }

  public int deleteReceivedBefore(Instant limit, int batch) {
    return jdbc.sql(
            """
            DELETE FROM events WHERE id IN
              (SELECT id FROM events WHERE received_at < ? ORDER BY received_at LIMIT ?)
            """)
        .params(Timestamp.from(limit), batch)
        .update();
  }
}
