package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Searches requests. Everything but the period may be left out. */
public record TraceFilter(
    @Positive Long projectId,
    @NotNull TimeRange range,
    @Size(max = 200) String q,
    Boolean failedOnly,
    @PositiveOrZero @Max(86_400_000) Integer minMs,
    Boolean slowestFirst,
    @PositiveOrZero @Max(10_000) Integer offset) {}
