package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Selects requests of one app. The endpoint and failedOnly may be left out. */
public record RequestFilter(
    @Positive long projectId,
    @NotNull TrafficKind kind,
    @NotNull Instant from,
    @NotNull Instant to,
    @Size(max = 1000) String endpoint,
    Boolean failedOnly) {}
