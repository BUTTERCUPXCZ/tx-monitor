package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ProjectRequest;
import com.tradexpress.monitor.dto.ProjectUpdate;
import com.tradexpress.monitor.dto.ProjectView;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.model.ProjectKey;
import com.tradexpress.monitor.repository.ProjectKeyRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("api")
@Transactional
public class ProjectService {
  private static final int KEY_BYTES = 16;

  private final ProjectRepository projects;
  private final ProjectKeyRepository keys;
  private final ProjectKeyService knownKeys;
  private final SecureRandom random = new SecureRandom();

  public ProjectService(
      ProjectRepository projects, ProjectKeyRepository keys, ProjectKeyService knownKeys) {
    this.projects = projects;
    this.keys = keys;
    this.knownKeys = knownKeys;
  }

  @Transactional(readOnly = true)
  public List<ProjectView> list() {
    return projects.findAll(Sort.by("name")).stream().map(this::view).toList();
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
    projects.saveAndFlush(project);
    return view(project);
  }

  /** Also deletes the project's keys, issues and events. */
  public void delete(long id) {
    find(id);
    keys.findByProjectIdOrderById(id).forEach(key -> knownKeys.forget(key.getPublicKey()));
    projects.deleteWithContents(id);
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

  private Project find(long id) {
    return projects.findById(id).orElseThrow(NotFoundException::new);
  }

  private String newKey() {
    byte[] bytes = new byte[KEY_BYTES];
    random.nextBytes(bytes);
    return "txm_" + HexFormat.of().formatHex(bytes);
  }

  private ProjectView view(Project project) {
    List<ProjectView.KeyView> keyViews =
        keys.findByProjectIdOrderById(project.getId()).stream()
            .map(k -> new ProjectView.KeyView(k.getId(), k.getPublicKey(), k.isActive()))
            .toList();
    return new ProjectView(
        project.getId(),
        project.getName(),
        project.getPlatform(),
        project.getAppPackages(),
        keyViews);
  }
}
