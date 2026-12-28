package com.tradexpress.monitor.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UptimeUpdate(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Size(max = 2_000) String url,
    boolean active) {

  @AssertTrue(message = "The address must start with http:// or https://, without a password")
  @JsonIgnore
  public boolean isUsable() {
    return UptimeRequest.isWebAddress(url);
  }
}
