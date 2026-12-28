package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.AppPerformance;
import com.tradexpress.monitor.dto.PerformanceView;
import com.tradexpress.monitor.dto.RequestFilter;
import com.tradexpress.monitor.dto.RequestView;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.dto.TraceFilter;
import com.tradexpress.monitor.dto.TraceSummary;
import com.tradexpress.monitor.dto.TraceView;
import com.tradexpress.monitor.dto.TrafficKind;
import com.tradexpress.monitor.service.PerformanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1")
public class PerformanceController {
  private final PerformanceService performance;

  public PerformanceController(PerformanceService performance) {
    this.performance = performance;
  }

  @GetMapping("/performance")
  public PerformanceView overview(
      @RequestParam long projectId, @RequestParam TrafficKind kind, @RequestParam TimeRange range) {
    return performance.overview(projectId, kind, range);
  }

  @GetMapping("/performance/apps")
  public List<AppPerformance> apps(@RequestParam TimeRange range) {
    return performance.apps(range);
  }

  @GetMapping("/performance/requests")
  public List<RequestView> requests(@Valid @ModelAttribute RequestFilter filter) {
    return performance.slowestRequests(filter);
  }

  @GetMapping("/traces")
  public List<TraceSummary> traces(@Valid @ModelAttribute TraceFilter filter) {
    return performance.traces(filter);
  }

  @GetMapping("/traces/{traceId}")
  public TraceView trace(@PathVariable @Pattern(regexp = "[0-9a-f]{32}") String traceId) {
    return performance.trace(traceId);
  }
}
