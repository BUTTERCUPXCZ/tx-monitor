package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.model.ProjectKey;
import com.tradexpress.monitor.repository.ProjectKeyRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import com.tradexpress.monitor.security.AccessTokenService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the configured projects on first start, until projects can be made in the desktop app.
 */
@Component
@Profile("api")
public class ProjectBootstrap implements ApplicationRunner {
  private final MonitorProperties properties;
  private final ProjectRepository projects;
  private final ProjectKeyRepository keys;
  private final AccessTokenService tokens;

  public ProjectBootstrap(
      MonitorProperties properties,
      ProjectRepository projects,
      ProjectKeyRepository keys,
      AccessTokenService tokens) {
    this.properties = properties;
    this.projects = projects;
    this.keys = keys;
    this.tokens = tokens;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (properties.accessToken() != null) {
      tokens.register("desktop", properties.accessToken());
    }
    for (MonitorProperties.BootstrapProject item : properties.bootstrap()) {
      if (!projects.existsByName(item.name())) {
        Project project = projects.save(new Project(item.name(), item.platform()));
        keys.save(new ProjectKey(project, item.key()));
      }
    }
  }
}
