package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.LogFilter;
import com.tradexpress.monitor.dto.LogLevel;
import com.tradexpress.monitor.dto.LogRow;
import com.tradexpress.monitor.dto.LogView;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.repository.LogRepository;
import com.tradexpress.monitor.repository.LogRepository.Search;
import com.tradexpress.monitor.repository.ProjectRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Searches logs for the desktop app. */
@Service
@Profile("api")
public class LogService {
  static final int PAGE = 100;

  private final LogRepository logs;
  private final ProjectRepository projects;
  private final Clock clock;

  public LogService(LogRepository logs, ProjectRepository projects, Clock clock) {
    this.logs = logs;
    this.projects = projects;
    this.clock = clock;
  }

  public List<LogView> search(LogFilter filter) {
    String text = filter.q() == null || filter.q().isBlank() ? null : filter.q().strip();
    List<LogRow> rows =
        logs.find(
            new Search(
                filter.range().start(clock.instant()),
                filter.projectId(),
                filter.level() == null ? null : filter.level().lowest(),
                text,
                filter.traceId(),
                filter.before(),
                filter.beforeId(),
                PAGE));
    Map<Long, String> names =
        projects
            .findAllById(rows.stream().map(LogRow::projectId).collect(Collectors.toSet()))
            .stream()
            .collect(Collectors.toMap(Project::getId, Project::getName));
    return rows.stream().map(row -> view(row, names.getOrDefault(row.projectId(), ""))).toList();
  }

  private static LogView view(LogRow row, String projectName) {
    return new LogView(
        row.logId(),
        projectName,
        row.loggedAt(),
        LogLevel.fromSeverity(row.severity()),
        row.message(),
        row.logger(),
        row.traceId(),
        row.environment(),
        row.release(),
        row.attributes());
  }
}
