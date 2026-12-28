package com.tradexpress.monitor.dto;

import java.time.Instant;

/**
 * A check with its newest result.
 *
 * @param up null before the first check
 */
public record UptimeCheck(
    long id,
    long projectId,
    String projectName,
    String name,
    String url,
    boolean active,
    Boolean up,
    Instant checkedAt,
    Double durationMs,
    String problem) {}
