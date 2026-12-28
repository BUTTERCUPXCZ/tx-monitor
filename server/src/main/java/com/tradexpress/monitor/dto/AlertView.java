package com.tradexpress.monitor.dto;

import java.time.Instant;

/**
 * One time that a limit was passed.
 *
 * @param checkName the uptime check of a DOWN alert, otherwise null
 * @param worst the highest value while it lasted
 */
public record AlertView(
    long id,
    long projectId,
    String projectName,
    String checkName,
    AlertKind kind,
    double threshold,
    double worst,
    Instant startedAt,
    Instant endedAt) {}
