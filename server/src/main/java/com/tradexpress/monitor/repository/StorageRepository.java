package com.tradexpress.monitor.repository;

import com.tradexpress.monitor.dto.StorageView.Kind;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Measures both databases. */
@Repository
@Profile("api")
public class StorageRepository {
  private static final Map<Kind, String> TABLES =
      Map.of(Kind.REQUESTS, "spans", Kind.LOGS, "logs", Kind.METRICS, "metrics");

  private final JdbcClient jdbc;
  private final ClickHouse clickHouse;

  public StorageRepository(JdbcClient jdbc, ClickHouse clickHouse) {
    this.jdbc = jdbc;
    this.clickHouse = clickHouse;
  }

  /** Sizes with their indexes. */
  public record MainDatabase(long eventBytes, long otherBytes) {}

  public record Disk(long free, long total) {}

  private record TableSize(String name, long bytes) {}

  private record Rows(long projectId, long total) {}

  public MainDatabase measureMain() {
    return jdbc.sql(
            """
            SELECT pg_total_relation_size('events') AS event_bytes,
                   pg_database_size(current_database()) - pg_total_relation_size('events') AS other_bytes
            """)
        .query(MainDatabase.class)
        .single();
  }

  /** Saved errors of each project. */
  public Map<Long, Long> countEvents() {
    return byProject(
        jdbc.sql("SELECT project_id, count(*) AS total FROM events GROUP BY project_id")
            .query(Rows.class)
            .list());
  }

  /** Includes files that ClickHouse replaced and will delete in some minutes. */
  public Map<Kind, Long> measureTelemetry() {
    Map<String, Long> sizes = new HashMap<>();
    clickHouse
        .query(
            """
            SELECT table AS name, sum(bytes_on_disk) AS bytes FROM system.parts
            WHERE database = currentDatabase() GROUP BY table
            """,
            Map.of(),
            TableSize.class)
        .forEach(table -> sizes.put(table.name(), table.bytes()));
    Map<Kind, Long> result = new HashMap<>();
    TABLES.forEach((kind, table) -> result.put(kind, sizes.getOrDefault(table, 0L)));
    return result;
  }

  public Map<Long, Long> countTelemetry(Kind kind) {
    return byProject(
        clickHouse.query(
            "SELECT project_id AS projectId, count() AS total FROM %s GROUP BY project_id"
                .formatted(TABLES.get(kind)),
            Map.of(),
            Rows.class));
  }

  public Disk findDisk() {
    return clickHouse
        .query(
            "SELECT sum(free_space) AS free, sum(total_space) AS total FROM system.disks",
            Map.of(),
            Disk.class)
        .getFirst();
  }

  private static Map<Long, Long> byProject(List<Rows> rows) {
    Map<Long, Long> result = new HashMap<>();
    rows.forEach(row -> result.put(row.projectId(), row.total()));
    return result;
  }
}
