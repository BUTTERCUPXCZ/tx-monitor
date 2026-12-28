package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.MetricInfo;
import com.tradexpress.monitor.dto.MetricView;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.service.MetricService;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1/metrics")
public class MetricController {
  private final MetricService metrics;

  public MetricController(MetricService metrics) {
    this.metrics = metrics;
  }

  @GetMapping("/names")
  public List<MetricInfo> names(@RequestParam long projectId) {
    return metrics.names(projectId);
  }

  @GetMapping
  public MetricView view(
      @RequestParam long projectId,
      @RequestParam @Size(max = 200) String metric,
      @RequestParam TimeRange range) {
    return metrics.view(projectId, metric, range);
  }
}
