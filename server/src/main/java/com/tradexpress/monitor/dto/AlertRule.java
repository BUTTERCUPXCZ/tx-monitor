package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;
import java.time.Instant;

/**
 * @param checkName the uptime check of a DOWN alert, otherwise null
 * @param firingSince null while everything is fine
 */
public record AlertRule(
    long id,
    long projectId,
    String projectName,
    Platform platform,
    String checkName,
    AlertKind kind,
    double threshold,
    boolean active,
    Instant firingSince) {}
