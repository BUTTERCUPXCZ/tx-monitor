package com.tradexpress.monitor.dto;

import java.time.Instant;

/**
 * One time that a limit was passed.
 *
 * @param worst the highest value while it lasted
 */
public record AlertView(
    long id,
    long projectId,
    String projectName,
    AlertKind kind,
    double threshold,
    double worst,
    Instant startedAt,
    Instant endedAt) {}
