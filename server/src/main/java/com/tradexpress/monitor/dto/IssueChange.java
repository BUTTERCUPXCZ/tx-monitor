package com.tradexpress.monitor.dto;

import java.time.Instant;

/** Tells listeners that an issue changed. They read the current state from the API. */
public record IssueChange(
    String type,
    int version,
    Kind kind,
    long issueId,
    long projectId,
    String title,
    Level level,
    long eventCount,
    Instant at) {
  public static final String TYPE = "issue.changed";
  public static final int VERSION = 1;

  public enum Kind {
    CREATED,
    REOPENED,
    UPDATED,
    STATUS_CHANGED
  }

  public static IssueChange of(Kind kind, IssueView issue, Instant at) {
    return new IssueChange(
        TYPE,
        VERSION,
        kind,
        issue.id(),
        issue.projectId(),
        issue.title(),
        issue.level(),
        issue.eventCount(),
        at);
  }
}
