package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

public record AlertRuleUpdate(@Positive @Max(600_000) double threshold, boolean active) {}
