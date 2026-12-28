package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.EventDetail;
import com.tradexpress.monitor.dto.EventSummary;
import com.tradexpress.monitor.dto.FilterOptions;
import com.tradexpress.monitor.dto.IssueFilter;
import com.tradexpress.monitor.dto.IssueUpdate;
import com.tradexpress.monitor.dto.IssueView;
import com.tradexpress.monitor.dto.Page;
import com.tradexpress.monitor.service.IssueService;
import com.tradexpress.monitor.service.LiveUpdates;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@Profile("api")
@RequestMapping("/api/v1")
public class IssueController {
  private final IssueService issues;
  private final LiveUpdates updates;

  public IssueController(IssueService issues, LiveUpdates updates) {
    this.issues = issues;
    this.updates = updates;
  }

  @GetMapping("/issues")
  public Page<IssueView> search(@Valid @ModelAttribute IssueFilter filter) {
    return issues.search(filter);
  }

  @GetMapping("/filters")
  public FilterOptions filters() {
    return issues.filterOptions();
  }

  @PatchMapping("/issues")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void update(@Valid @RequestBody IssueUpdate update) {
    issues.updateStatus(update);
  }

  @GetMapping("/issues/{id}")
  public IssueView get(@PathVariable long id) {
    return issues.get(id);
  }

  @GetMapping("/issues/{id}/events")
  public List<EventSummary> events(
      @PathVariable long id,
      @RequestParam(required = false) Long before,
      @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
    return issues.events(id, before, limit);
  }

  @GetMapping("/events/{id}")
  public EventDetail event(@PathVariable long id) {
    return issues.event(id);
  }

  @GetMapping("/events/{id}/related")
  public List<EventSummary> related(@PathVariable long id) {
    return issues.related(id);
  }

  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream() {
    return updates.connect();
  }
}
