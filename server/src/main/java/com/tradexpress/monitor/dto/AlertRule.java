package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;
import java.time.Instant;

/**
 * @param firingSince null while everything is fine
 */
public record AlertRule(
    long id,
    long projectId,
    String projectName,
    Platform platform,
    AlertKind kind,
    double threshold,
    boolean active,
    Instant firingSince) {}
