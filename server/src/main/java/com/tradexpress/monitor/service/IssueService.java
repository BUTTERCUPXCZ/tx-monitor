package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.EventDetail;
import com.tradexpress.monitor.dto.EventSummary;
import com.tradexpress.monitor.dto.FilterOptions;
import com.tradexpress.monitor.dto.IssueChange;
import com.tradexpress.monitor.dto.IssueFilter;
import com.tradexpress.monitor.dto.IssueUpdate;
import com.tradexpress.monitor.dto.IssueView;
import com.tradexpress.monitor.dto.Page;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.parser.StackParsers;
import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.repository.IssueRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** What the desktop app can read and change about issues. */
@Service
@Profile("api")
public class IssueService {
  private static final int MAX_RELATED = 50;

  private final IssueRepository issues;
  private final EventRepository events;
  private final ProjectRepository projects;
  private final StackParsers parsers;
  private final IssueChanges changes;
  private final JsonMapper json;
  private final Clock clock;

  public IssueService(
      IssueRepository issues,
      EventRepository events,
      ProjectRepository projects,
      StackParsers parsers,
      IssueChanges changes,
      JsonMapper json,
      Clock clock) {
    this.issues = issues;
    this.events = events;
    this.projects = projects;
    this.parsers = parsers;
    this.changes = changes;
    this.json = json;
    this.clock = clock;
  }

  public Page<IssueView> search(IssueFilter filter) {
    return issues.search(filter);
  }

  public FilterOptions filterOptions() {
    return events.findFilterOptions();
  }

  public IssueView get(long id) {
    return issues.findById(id).orElseThrow(NotFoundException::new);
  }

  @Transactional
  public void updateStatus(IssueUpdate update) {
    issues
        .updateStatus(update.ids(), update.status(), clock.instant())
        .forEach(id -> changes.add(IssueChange.Kind.STATUS_CHANGED, id));
  }

  public List<EventSummary> events(long issueId, Long beforeId, int limit) {
    get(issueId);
    return events.findByIssue(issueId, beforeId, limit);
  }

  public EventDetail event(long id) {
    var stored = events.findById(id).orElseThrow(NotFoundException::new);
    ErrorMessage error = json.readValue(stored.payload(), ErrorMessage.class);
    List<String> packages =
        projects.findById(error.projectId()).map(Project::getAppPackages).orElse(List.of());
    var stack = parsers.parse(error.language(), error.stacktrace(), packages);
    return new EventDetail(stored.id(), stored.issueId(), error, stack.frames());
  }

  public List<EventSummary> related(long eventId) {
    events.findById(eventId).orElseThrow(NotFoundException::new);
    return events.findRelated(eventId, MAX_RELATED);
  }
}
