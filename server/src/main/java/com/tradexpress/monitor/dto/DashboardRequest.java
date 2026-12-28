package com.tradexpress.monitor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Creates a dashboard or replaces it. */
public record DashboardRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Size(max = 20) List<@NotNull @Valid Chart> charts) {}
