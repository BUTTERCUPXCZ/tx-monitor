package com.tradexpress.monitor.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * One graph of a dashboard.
 *
 * @param metric only for METRIC, the name of the metric
 */
public record Chart(@Positive long projectId, @NotNull Type type, @Size(max = 200) String metric) {
  public enum Type {
    RESPONSE_TIME,
    REQUESTS,
    ERROR_RATE,
    METRIC
  }

  @AssertTrue(message = "A metric graph needs the name of its metric")
  @JsonIgnore
  public boolean isComplete() {
    return type != Type.METRIC || (metric != null && !metric.isBlank());
  }
}
