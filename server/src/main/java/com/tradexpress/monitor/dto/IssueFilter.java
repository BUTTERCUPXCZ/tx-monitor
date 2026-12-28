package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.IssueStatus;
import com.tradexpress.monitor.model.Platform;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Query parameters of the issue list. Every filter is optional. */
public record IssueFilter(
    Long projectId,
    IssueStatus status,
    Level level,
    Side side,
    @Size(max = 200) String environment,
    @Size(max = 200) String release,
    @Size(max = 200) String q,
    Sort sort,
    @Min(0) @Max(10_000) Integer page,
    @Min(1) @Max(100) Integer size) {
  public IssueFilter {
    sort = sort == null ? Sort.LAST_SEEN : sort;
    page = page == null ? 0 : page;
    size = size == null ? 50 : size;
  }

  public enum Side {
    FRONTEND,
    BACKEND;

    public boolean includes(Platform platform) {
      return (platform == Platform.REACT) == (this == FRONTEND);
    }
  }

  public enum Sort {
    LAST_SEEN("i.last_seen DESC"),
    FIRST_SEEN("i.first_seen DESC"),
    EVENTS("i.event_count DESC");

    private final String sql;

    Sort(String sql) {
      this.sql = sql;
    }

    public String sql() {
      return sql;
    }
  }
}
