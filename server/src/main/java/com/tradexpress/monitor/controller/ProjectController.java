package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.KeyUpdate;
import com.tradexpress.monitor.dto.ProjectRequest;
import com.tradexpress.monitor.dto.ProjectUpdate;
import com.tradexpress.monitor.dto.ProjectView;
import com.tradexpress.monitor.service.ProjectService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1")
public class ProjectController {
  private final ProjectService projects;

  public ProjectController(ProjectService projects) {
    this.projects = projects;
  }

  @GetMapping("/projects")
  public List<ProjectView> list() {
    return projects.list();
  }

  @PostMapping("/projects")
  @ResponseStatus(HttpStatus.CREATED)
  public ProjectView create(@Valid @RequestBody ProjectRequest request) {
    return projects.create(request);
  }

  @PatchMapping("/projects/{id}")
  public ProjectView update(@PathVariable long id, @Valid @RequestBody ProjectUpdate request) {
    return projects.update(id, request);
  }

  @DeleteMapping("/projects/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    projects.delete(id);
  }

  @PostMapping("/projects/{id}/keys")
  @ResponseStatus(HttpStatus.CREATED)
  public ProjectView addKey(@PathVariable long id) {
    return projects.addKey(id);
  }

  @PatchMapping("/keys/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void updateKey(@PathVariable long id, @Valid @RequestBody KeyUpdate update) {
    projects.setKeyActive(id, update.active());
  }
}
