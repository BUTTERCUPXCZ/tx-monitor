package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.IssueChange;
import com.tradexpress.monitor.repository.IssueRepository;
import com.tradexpress.monitor.repository.OutboxRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** Notes an issue change in the outbox, inside the caller's transaction. */
@Service
public class IssueChanges {
  private final IssueRepository issues;
  private final OutboxRepository outbox;
  private final JsonMapper json;
  private final Clock clock;

  public IssueChanges(
      IssueRepository issues, OutboxRepository outbox, JsonMapper json, Clock clock) {
    this.issues = issues;
    this.outbox = outbox;
    this.json = json;
    this.clock = clock;
  }

  void add(IssueChange.Kind kind, long issueId) {
    issues
        .findById(issueId)
        .map(issue -> IssueChange.of(kind, issue, clock.instant()))
        .ifPresent(change -> outbox.add(issueId, json.writeValueAsString(change)));
  }
}
