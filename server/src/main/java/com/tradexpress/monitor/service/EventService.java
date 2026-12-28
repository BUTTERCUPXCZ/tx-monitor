package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.model.Project;
import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.repository.IssueRepository;
import com.tradexpress.monitor.repository.ProjectRepository;
import java.util.Optional;
import java.util.OptionalLong;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Saves each error once and adds it to its issue, in one transaction. */
@Service
@Profile("worker")
public class EventService {
  /** Usually one event is too many. More are left from a higher limit. */
  private static final int CLEANUP_BATCH = 100;

  private final EventRepository events;
  private final IssueRepository issues;
  private final ProjectRepository projects;
  private final GroupingService grouping;
  private final IssueChanges changes;
  private final JsonMapper json;
  private final int eventsPerIssue;

  public EventService(
      EventRepository events,
      IssueRepository issues,
      ProjectRepository projects,
      GroupingService grouping,
      IssueChanges changes,
      JsonMapper json,
      MonitorProperties properties) {
    this.events = events;
    this.issues = issues;
    this.projects = projects;
    this.grouping = grouping;
    this.changes = changes;
    this.json = json;
    this.eventsPerIssue = properties.eventsPerIssue();
  }

  @Transactional
  public void save(ErrorMessage error) {
    Optional<Project> project = projects.findById(error.projectId());
    if (project.isEmpty()) {
      return; // The project was deleted while its error waited in Kafka.
    }
    OptionalLong eventId = events.insertIfAbsent(error, json.writeValueAsString(error));
    if (eventId.isPresent()) {
      addToIssue(eventId.getAsLong(), error, project.get());
    }
  }

  /** Groups an event that was saved before issues existed. */
  @Transactional
  public void groupSaved(long eventId, ErrorMessage error) {
    projects.findById(error.projectId()).ifPresent(found -> addToIssue(eventId, error, found));
  }

  private void addToIssue(long eventId, ErrorMessage error, Project project) {
    var recorded = issues.record(error, grouping.group(error, project.getAppPackages()));
    events.attach(eventId, recorded.issueId());
    if (recorded.eventCount() > eventsPerIssue) {
      events.deleteBeyondNewest(recorded.issueId(), eventsPerIssue, CLEANUP_BATCH);
    }
    changes.add(recorded.kind(), recorded.issueId());
  }
}
