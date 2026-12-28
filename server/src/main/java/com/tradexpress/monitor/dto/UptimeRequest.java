package com.tradexpress.monitor.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.net.URISyntaxException;

/** Creates a check. Only plain web addresses without a user name or password are accepted. */
public record UptimeRequest(
    @Positive long projectId,
    @NotBlank @Size(max = 100) String name,
    @NotNull @Size(max = 2_000) String url) {

  @AssertTrue(message = "The address must start with http:// or https://, without a password")
  @JsonIgnore
  public boolean isUsable() {
    return isWebAddress(url);
  }

  static boolean isWebAddress(String url) {
    if (url == null || !url.matches("(?i)https?://.+")) {
      return false;
    }
    try {
      URI address = new URI(url);
      return address.getHost() != null && address.getRawUserInfo() == null;
    } catch (URISyntaxException e) {
      return false;
    }
  }
}
