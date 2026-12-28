package com.tradexpress.monitor.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Changes that must still be sent to Kafka. They are written together with the data they describe.
 */
@Repository
public class OutboxRepository {
  private final JdbcClient jdbc;

  public OutboxRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public record Entry(long id, long issueId, String payload) {}

  public void add(long issueId, String payload) {
    jdbc.sql("INSERT INTO outbox (issue_id, payload) VALUES (?, ?)")
        .params(issueId, payload)
        .update();
  }

  /** Locks the oldest entries until the transaction ends; other workers skip them. */
  public List<Entry> lockNext(int limit) {
    return jdbc.sql(
            "SELECT id, issue_id, payload FROM outbox ORDER BY id LIMIT ? FOR UPDATE SKIP LOCKED")
        .param(limit)
        .query(Entry.class)
        .list();
  }

  public void delete(List<Long> ids) {
    jdbc.sql("DELETE FROM outbox WHERE id IN (:ids)").param("ids", ids).update();
  }
}
