package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ProjectRequest;
import com.tradexpress.monitor.dto.ProjectUpdate;
import com.tradexpress.monitor.dto.ProjectView;
import com.tradexpress.monitor.dto.ProjectView.Arrival;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.exception.TelemetryException;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.model.ProjectKey;
import com.tradexpress.monitor.repository.LogRepository;
import com.tradexpress.monitor.repository.MetricRepository;
import com.tradexpress.monitor.repository.ProjectKeyRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.repository.SignalRepository;
import com.tradexpress.monitor.repository.SpanRepository;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
@Transactional
public class ProjectService {
  private static final Logger log = LoggerFactory.getLogger(ProjectService.class);
  private static final int KEY_BYTES = 16;

  private final ProjectRepository projects;
  private final ProjectKeyRepository keys;
  private final ProjectKeyService knownKeys;
  private final SpanRepository spans;
  private final LogRepository logs;
  private final MetricRepository metrics;
  private final SignalRepository signals;
  private final SecureRandom random = new SecureRandom();

  public ProjectService(
      ProjectRepository projects,
      ProjectKeyRepository keys,
      ProjectKeyService knownKeys,
      SpanRepository spans,
      LogRepository logs,
      MetricRepository metrics,
      SignalRepository signals) {
    this.projects = projects;
    this.keys = keys;
    this.knownKeys = knownKeys;
    this.spans = spans;
    this.logs = logs;
    this.metrics = metrics;
    this.signals = signals;
  }

  @Transactional(readOnly = true)
  public List<ProjectView> list() {
    Map<Long, List<Arrival>> arrivals = signals.findAll();
    return projects.findAll(Sort.by("name")).stream()
        .map(project -> view(project, arrivals.getOrDefault(project.getId(), List.of())))
        .toList();
  }

  public ProjectView create(ProjectRequest request) {
    Project project = new Project(request.name(), request.platform());
    project.update(request.name(), request.appPackages());
    projects.saveAndFlush(project);
    keys.save(new ProjectKey(project, newKey()));
    return view(project);
  }

  public ProjectView update(long id, ProjectUpdate request) {
    Project project = find(id);
    project.update(request.name(), request.appPackages());
    if (request.storeLogs() != null) {
      project.setStoreLogs(request.storeLogs());
    }
    projects.saveAndFlush(project);
    forgetKeys(id);
    return view(project);
  }

  /** Also deletes the project's keys, issues, events, alerts and all data in ClickHouse. */
  public void delete(long id) {
    find(id);
    forgetKeys(id);
    projects.deleteWithContents(id);
    try {
      spans.deleteProject(id);
      logs.deleteProject(id);
      metrics.deleteProject(id);
    } catch (TelemetryException e) {
      // It can no longer be opened, and ClickHouse deletes it after the retention time.
      log.warn("Data of project {} in ClickHouse stays for now: {}", id, e.getMessage());
    }
  }

  public ProjectView addKey(long projectId) {
    Project project = find(projectId);
    keys.save(new ProjectKey(project, newKey()));
    return view(project);
  }

  public void setKeyActive(long keyId, boolean active) {
    ProjectKey key = keys.findById(keyId).orElseThrow(NotFoundException::new);
    key.setActive(active);
    keys.saveAndFlush(key);
    knownKeys.forget(key.getPublicKey());
  }

  private void forgetKeys(long projectId) {
    keys.findByProjectIdOrderById(projectId).forEach(key -> knownKeys.forget(key.getPublicKey()));
  }

  private Project find(long id) {
    return projects.findById(id).orElseThrow(NotFoundException::new);
  }

  private String newKey() {
    byte[] bytes = new byte[KEY_BYTES];
    random.nextBytes(bytes);
    return "txm_" + HexFormat.of().formatHex(bytes);
  }

  private ProjectView view(Project project) {
    return view(project, signals.findAll().getOrDefault(project.getId(), List.of()));
  }

  private ProjectView view(Project project, List<Arrival> arrivals) {
    List<ProjectView.KeyView> keyViews =
        keys.findByProjectIdOrderById(project.getId()).stream()
            .map(k -> new ProjectView.KeyView(k.getId(), k.getPublicKey(), k.isActive()))
            .toList();
    return new ProjectView(
        project.getId(),
        project.getName(),
        project.getPlatform(),
        project.getAppPackages(),
        project.isStoreLogs(),
        keyViews,
        arrivals);
  }
}
