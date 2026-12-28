package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.ProjectView.Arrival;
import com.tradexpress.monitor.dto.Signal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Remembers when each kind of data of a project last arrived. */
@Repository
@Profile("api")
public class SignalRepository {
  private final JdbcClient jdbc;

  public SignalRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Does nothing for a project that was deleted in the meantime. */
  public void save(long projectId, Signal signal, Instant time) {
    jdbc.sql(
            """
            INSERT INTO project_signals (project_id, signal, last_at)
            SELECT id, :signal, :time FROM projects WHERE id = :project
            ON CONFLICT (project_id, signal)
              DO UPDATE SET last_at = GREATEST(project_signals.last_at, excluded.last_at)
            """)
        .param("project", projectId)
        .param("signal", signal.name())
        .param("time", Timestamp.from(time))
        .update();
  }

  public Map<Long, List<Arrival>> findAll() {
    record Row(long projectId, Arrival arrival) {}
    return jdbc
        .sql("SELECT project_id, signal, last_at FROM project_signals ORDER BY signal")
        .query((row, number) ->
            new Row(
                row.getLong("project_id"),
                new Arrival(
                    Signal.valueOf(row.getString("signal")),
                    row.getTimestamp("last_at").toInstant())))
        .stream()
        .collect(
            Collectors.groupingBy(
                Row::projectId, Collectors.mapping(Row::arrival, Collectors.toList())));
  }
}
