package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Replaces the editable fields of a project. Without storeLogs, that choice stays as it is. */
public record ProjectUpdate(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Size(max = 20) List<@NotNull @Pattern(regexp = "[\\w./-]{1,200}") String> appPackages,
    Boolean storeLogs) {}
