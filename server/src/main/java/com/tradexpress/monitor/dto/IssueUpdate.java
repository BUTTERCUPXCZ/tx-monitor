package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.IssueStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record IssueUpdate(
    @NotEmpty @Size(max = 100) List<@NotNull Long> ids, @NotNull IssueStatus status) {}
