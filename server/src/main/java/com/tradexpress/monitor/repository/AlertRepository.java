package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.AlertKind;
import com.tradexpress.monitor.dto.AlertRule;
import com.tradexpress.monitor.dto.AlertView;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AlertRepository {
  private static final String RULES =
      """
      SELECT r.id, r.project_id, p.name AS project_name, p.platform, c.name AS check_name, r.kind, r.threshold, r.active, a.started_at AS firing_since
        FROM alert_rules r
        JOIN projects p ON p.id = r.project_id
        LEFT JOIN uptime_checks c ON c.id = r.check_id
        LEFT JOIN alerts a ON a.rule_id = r.id AND a.ended_at IS NULL
      """;

  private final JdbcClient jdbc;

  public AlertRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public List<AlertRule> findRules() {
    return jdbc.sql(RULES + " ORDER BY p.name, r.kind, r.id").query(AlertRule.class).list();
  }

  public Optional<AlertRule> findRuleOfCheck(long checkId) {
    return jdbc.sql(RULES + " WHERE r.check_id = ?")
        .param(checkId)
        .query(AlertRule.class)
        .optional();
  }

  public void insertRuleOfCheck(long projectId, long checkId, double threshold) {
    jdbc.sql(
            "INSERT INTO alert_rules (project_id, check_id, kind, threshold)"
                + " VALUES (?, ?, 'DOWN', ?)")
        .params(projectId, checkId, threshold)
        .update();
  }

  public long insertRule(long projectId, AlertKind kind, double threshold) {
    return jdbc.sql(
            "INSERT INTO alert_rules (project_id, kind, threshold) VALUES (?, ?, ?) RETURNING id")
        .params(projectId, kind.name(), threshold)
        .query(Long.class)
        .single();
  }

  /** Returns whether the rule exists. */
  public boolean updateRule(long id, double threshold, boolean active) {
    return jdbc.sql("UPDATE alert_rules SET threshold = ?, active = ? WHERE id = ?")
            .params(threshold, active, id)
            .update()
        == 1;
  }

  /** The rule of an uptime check stays as long as the check. */
  public void deleteRule(long id) {
    jdbc.sql("DELETE FROM alert_rules WHERE id = ? AND check_id IS NULL").param(id).update();
  }

  /** Newest first. */
  public List<AlertView> findAlerts(int limit) {
    return jdbc.sql(
            """
            SELECT a.id, r.project_id, p.name AS project_name, c.name AS check_name, r.kind,
                   a.threshold, a.worst, a.started_at, a.ended_at
              FROM alerts a
              JOIN alert_rules r ON r.id = a.rule_id
              JOIN projects p ON p.id = r.project_id
              LEFT JOIN uptime_checks c ON c.id = r.check_id
             ORDER BY a.started_at DESC, a.id DESC LIMIT ?
            """)
        .param(limit)
        .query(AlertView.class)
        .list();
  }

  /** Returns false when the alert is already open. */
  public boolean start(long ruleId, double threshold, double value, Instant at) {
    return jdbc.sql(
                """
                INSERT INTO alerts (rule_id, threshold, worst, started_at) VALUES (?, ?, ?, ?)
                ON CONFLICT (rule_id) WHERE ended_at IS NULL DO NOTHING
                """)
            .params(ruleId, threshold, value, at.atOffset(ZoneOffset.UTC))
            .update()
        == 1;
  }

  public void updateWorst(long ruleId, double value) {
    jdbc.sql("UPDATE alerts SET worst = ? WHERE rule_id = ? AND ended_at IS NULL AND worst < ?")
        .params(value, ruleId, value)
        .update();
  }

  /** Returns false when no alert is open. */
  public boolean end(long ruleId, Instant at) {
    return jdbc.sql("UPDATE alerts SET ended_at = ? WHERE rule_id = ? AND ended_at IS NULL")
            .params(at.atOffset(ZoneOffset.UTC), ruleId)
            .update()
        == 1;
  }

  public void deleteEndedBefore(Instant limit) {
    jdbc.sql("DELETE FROM alerts WHERE ended_at < ?")
        .param(limit.atOffset(ZoneOffset.UTC))
        .update();
  }
}
