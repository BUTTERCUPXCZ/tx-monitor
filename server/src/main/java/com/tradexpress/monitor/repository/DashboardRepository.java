package com.tradexpress.monitor.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Stores dashboards. Their charts are one JSON text, because they are always used together. */
@Repository
public class DashboardRepository {
  private final JdbcClient jdbc;

  public DashboardRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public record Row(long id, String name, String charts) {}

  public List<Row> findAll() {
    return jdbc.sql("SELECT id, name, charts::text AS charts FROM dashboards ORDER BY name")
        .query(Row.class)
        .list();
  }

  public long insert(String name, String charts) {
    return jdbc.sql(
            "INSERT INTO dashboards (name, charts) VALUES (?, CAST(? AS jsonb)) RETURNING id")
        .params(name, charts)
        .query(Long.class)
        .single();
  }

  /** Returns whether the dashboard exists. */
  public boolean update(long id, String name, String charts) {
    return jdbc.sql("UPDATE dashboards SET name = ?, charts = CAST(? AS jsonb) WHERE id = ?")
            .params(name, charts, id)
            .update()
        == 1;
  }

  public void delete(long id) {
    jdbc.sql("DELETE FROM dashboards WHERE id = ?").param(id).update();
  }
}
