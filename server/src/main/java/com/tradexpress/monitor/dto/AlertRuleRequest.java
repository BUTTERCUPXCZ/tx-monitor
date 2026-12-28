package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AlertRuleRequest(
    @Positive long projectId, @NotNull AlertKind kind, @Positive @Max(600_000) double threshold) {}
