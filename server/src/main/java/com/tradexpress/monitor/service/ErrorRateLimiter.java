package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.exception.IngestException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Counts errors per project in one-minute windows. The count is kept in this process only. */
@Service
@Profile("api")
public class ErrorRateLimiter {
  private static final long WINDOW_SECONDS = 60;

  private final int limit;
  private final Clock clock;
  private final Map<Long, Window> windows = new ConcurrentHashMap<>();

  public ErrorRateLimiter(MonitorProperties properties, Clock clock) {
    this.limit = properties.ingest().errorsPerMinute();
    this.clock = clock;
  }

  /** Returns how many of the wanted errors may pass. Throws when none may. */
  public int acquire(long projectId, int wanted) {
    if (wanted == 0) {
      return 0;
    }
    long now = clock.instant().getEpochSecond();
    long minute = now / WINDOW_SECONDS;
    int[] granted = new int[1];
    windows.compute(
        projectId,
        (id, window) -> {
          int used = window == null || window.minute() != minute ? 0 : window.used();
          granted[0] = Math.min(wanted, limit - used);
          return new Window(minute, used + granted[0]);
        });
    if (granted[0] == 0) {
      throw IngestException.rateLimited(WINDOW_SECONDS - now % WINDOW_SECONDS);
    }
    return granted[0];
  }

  private record Window(long minute, int used) {}
}
