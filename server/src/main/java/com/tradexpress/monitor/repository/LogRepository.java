package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.LogRow;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/** Stores and searches logs. */
@Repository
@Profile({"api", "telemetry"})
public class LogRepository {
  private final ClickHouse clickHouse;

  public LogRepository(ClickHouse clickHouse) {
    this.clickHouse = clickHouse;
  }

  /** Which logs to find. Everything except the start and the limit can be null. */
  public record Search(
      Instant from,
      Long projectId,
      Integer severity,
      String text,
      String traceId,
      Instant before,
      String beforeId,
      int limit) {}

  public void insert(List<String> rows) {
    clickHouse.insert("logs", rows);
  }

  public List<LogRow> find(Search search) {
    StringBuilder sql =
        new StringBuilder(
            "SELECT * FROM logs FINAL WHERE logged_at >= {from:DateTime64(6, 'UTC')}");
    Map<String, Object> parameters = new HashMap<>();
    parameters.put("from", ClickHouse.epoch(search.from()));
    parameters.put("limit", search.limit());
    if (search.projectId() != null) {
      sql.append(" AND project_id = {project:UInt64}");
      parameters.put("project", search.projectId());
    }
    if (search.severity() != null) {
      sql.append(" AND severity >= {severity:UInt8}");
      parameters.put("severity", search.severity());
    }
    if (search.text() != null) {
      sql.append(" AND positionCaseInsensitiveUTF8(message, {text:String}) > 0");
      parameters.put("text", ClickHouse.escape(search.text()));
    }
    if (search.traceId() != null) {
      sql.append(" AND trace_id = {trace:String}");
      parameters.put("trace", search.traceId());
    }
    if (search.before() != null && search.beforeId() != null) {
      sql.append(" AND (logged_at, log_id) < ({before:DateTime64(6, 'UTC')}, {beforeId:String})");
      parameters.put("before", ClickHouse.epoch(search.before()));
      parameters.put("beforeId", search.beforeId());
    }
    sql.append(" ORDER BY logged_at DESC, log_id DESC LIMIT {limit:UInt32}");
    return clickHouse.query(sql.toString(), parameters, LogRow.class);
  }

  public void deleteProject(long projectId) {
    clickHouse.execute(
        "DELETE FROM logs WHERE project_id = {project:UInt64}", Map.of("project", projectId));
  }
}
