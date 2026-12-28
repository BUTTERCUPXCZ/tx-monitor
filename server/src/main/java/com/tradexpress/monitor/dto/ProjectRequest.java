package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Creates a project, or replaces its editable fields. The platform cannot change afterwards. */
public record ProjectRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull Platform platform,
    @Size(max = 20) List<@NotNull @Pattern(regexp = "[\\w./-]{1,200}") String> appPackages) {
  public ProjectRequest {
    appPackages = appPackages == null ? List.of() : appPackages;
  }
}
