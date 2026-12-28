package com.tradexpress.monitor.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Alerts of the kind DOWN are created with their uptime check. */
public record AlertRuleRequest(
    @Positive long projectId, @NotNull AlertKind kind, @Positive @Max(600_000) double threshold) {

  @AssertTrue(message = "Add an uptime check to be told when an app is down")
  @JsonIgnore
  public boolean isPossible() {
    return kind != AlertKind.DOWN;
  }
}
