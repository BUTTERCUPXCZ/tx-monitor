package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.DashboardRequest;
import com.tradexpress.monitor.dto.DashboardView;
import com.tradexpress.monitor.service.DashboardService;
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
@RequestMapping("/api/v1/dashboards")
public class DashboardController {
  private final DashboardService dashboards;

  public DashboardController(DashboardService dashboards) {
    this.dashboards = dashboards;
  }

  @GetMapping
  public List<DashboardView> list() {
    return dashboards.list();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DashboardView create(@Valid @RequestBody DashboardRequest request) {
    return dashboards.create(request);
  }

  @PatchMapping("/{id}")
  public DashboardView update(@PathVariable long id, @Valid @RequestBody DashboardRequest request) {
    return dashboards.update(id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    dashboards.delete(id);
  }
}
