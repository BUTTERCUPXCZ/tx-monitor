package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.dto.StorageView;
import com.tradexpress.monitor.dto.StorageView.App;
import com.tradexpress.monitor.dto.StorageView.Kind;
import com.tradexpress.monitor.dto.StorageView.Part;
import com.tradexpress.monitor.exception.TelemetryException;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.observability.KafkaStorage;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.repository.StorageRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Says what takes the space. A database that is stopped leaves a gap instead of an error. */
@Service
@Profile("api")
public class StorageService {
  private static final Logger log = LoggerFactory.getLogger(StorageService.class);
  private static final List<Kind> TELEMETRY = List.of(Kind.REQUESTS, Kind.LOGS, Kind.METRICS);

  private final StorageRepository storage;
  private final ProjectRepository projects;
  private final KafkaStorage kafka;
  private final MonitorProperties properties;

  public StorageService(
      StorageRepository storage,
      ProjectRepository projects,
      KafkaStorage kafka,
      MonitorProperties properties) {
    this.storage = storage;
    this.projects = projects;
    this.kafka = kafka;
    this.properties = properties;
  }

  /** The size of one kind of data and its rows in each project. */
  private record Measured(long bytes, Map<Long, Long> rows) {
    long total() {
      return rows.values().stream().mapToLong(Long::longValue).sum();
    }

    long rowsOf(long projectId) {
      return rows.getOrDefault(projectId, 0L);
    }

    double bytesOf(long projectId) {
      return total() == 0 ? 0 : (double) bytes * rowsOf(projectId) / total();
    }
  }

  public StorageView measure() {
    var main = storage.measureMain();
    Map<Kind, Measured> measured = new EnumMap<>(Kind.class);
    measured.put(Kind.ERRORS, new Measured(main.eventBytes(), storage.countEvents()));
    StorageRepository.Disk disk = addTelemetry(measured);
    OptionalLong messages = kafka.bytes();

    List<Part> parts = new ArrayList<>();
    parts.add(part(Kind.ERRORS, measured));
    TELEMETRY.forEach(kind -> parts.add(part(kind, measured)));
    parts.add(
        new Part(Kind.MESSAGES, messages.isPresent() ? messages.getAsLong() : null, null, null));
    parts.add(new Part(Kind.OTHER, main.otherBytes(), null, null));
    List<App> apps =
        projects.findAll().stream()
            .map(project -> app(project, measured))
            .sorted(Comparator.comparingLong(App::bytes).reversed().thenComparing(App::name))
            .toList();
    return new StorageView(
        disk == null ? null : disk.free(),
        disk == null ? null : disk.total(),
        properties.eventsPerIssue(),
        parts,
        apps);
  }

  /** Adds all three kinds or none, and returns the disk they are on. */
  private StorageRepository.Disk addTelemetry(Map<Kind, Measured> measured) {
    try {
      Map<Kind, Long> sizes = storage.measureTelemetry();
      Map<Kind, Measured> found = new EnumMap<>(Kind.class);
      for (Kind kind : TELEMETRY) {
        found.put(kind, new Measured(sizes.get(kind), storage.countTelemetry(kind)));
      }
      StorageRepository.Disk disk = storage.findDisk();
      measured.putAll(found);
      return disk;
    } catch (TelemetryException e) {
      log.warn("The telemetry storage was not measured: {}", e.getMessage());
      return null;
    }
  }

  private Part part(Kind kind, Map<Kind, Measured> measured) {
    int days =
        switch (kind) {
          case ERRORS -> properties.retentionDays();
          case METRICS -> properties.telemetry().metricRetentionDays();
          default -> properties.telemetry().retentionDays();
        };
    Measured found = measured.get(kind);
    return found == null
        ? new Part(kind, null, null, days)
        : new Part(kind, found.bytes(), found.total(), days);
  }

  private static App app(Project project, Map<Kind, Measured> measured) {
    long id = project.getId();
    double bytes = measured.values().stream().mapToDouble(kind -> kind.bytesOf(id)).sum();
    return new App(
        id,
        project.getName(),
        Math.round(bytes),
        measured.get(Kind.ERRORS).rowsOf(id),
        rows(measured.get(Kind.REQUESTS), id),
        rows(measured.get(Kind.LOGS), id),
        rows(measured.get(Kind.METRICS), id));
  }

  private static Long rows(Measured measured, long projectId) {
    return measured == null ? null : measured.rowsOf(projectId);
  }
}
