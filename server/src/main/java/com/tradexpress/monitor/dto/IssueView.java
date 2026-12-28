package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.IssueStatus;
import com.tradexpress.monitor.model.Platform;
import java.time.Instant;

public record IssueView(
    long id,
    long projectId,
    String projectName,
    Platform platform,
    String exceptionType,
    String title,
    String location,
    Level level,
    IssueStatus status,
    long eventCount,
    Instant firstSeen,
    Instant lastSeen) {}
