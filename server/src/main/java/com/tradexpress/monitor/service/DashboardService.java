package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.Chart;
import com.tradexpress.monitor.dto.DashboardRequest;
import com.tradexpress.monitor.dto.DashboardView;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.repository.DashboardRepository;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
@Profile("api")
public class DashboardService {
  private final DashboardRepository dashboards;
  private final JsonMapper json;

  public DashboardService(DashboardRepository dashboards, JsonMapper json) {
    this.dashboards = dashboards;
    this.json = json;
  }

  public List<DashboardView> list() {
    return dashboards.findAll().stream()
        .map(row ->
            new DashboardView(
                row.id(), row.name(), List.of(json.readValue(row.charts(), Chart[].class))))
        .toList();
  }

  public DashboardView create(DashboardRequest request) {
    long id = dashboards.insert(request.name(), json.writeValueAsString(request.charts()));
    return new DashboardView(id, request.name(), request.charts());
  }

  public DashboardView update(long id, DashboardRequest request) {
    String charts = json.writeValueAsString(request.charts());
    if (!dashboards.update(id, request.name(), charts)) {
      throw new NotFoundException();
    }
    return new DashboardView(id, request.name(), request.charts());
  }

  public void delete(long id) {
    dashboards.delete(id);
  }
}
