package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Selects logs, newest first. Only the range is required.
 *
 * @param level this level and more serious ones
 * @param before with beforeId, the last log already shown
 */
public record LogFilter(
    @NotNull TimeRange range,
    @Positive Long projectId,
    LogLevel level,
    @Size(max = 200) String q,
    @Pattern(regexp = "[0-9a-f]{32}") String traceId,
    Instant before,
    @Pattern(regexp = "[0-9a-f]{64}") String beforeId) {}
