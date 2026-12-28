package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Counts data per project and day (UTC). The count is kept in this process only. */
@Service
@Profile("api")
public class DailyLimiter {
  private final MonitorProperties.Telemetry limits;
  private final Clock clock;
  private final Map<Counter, Usage> usages = new ConcurrentHashMap<>();

  /** Each kind of data has its own limit. */
  public enum Data {
    SPANS,
    LOGS,
    METRICS
  }

  public DailyLimiter(MonitorProperties properties, Clock clock) {
    this.limits = properties.telemetry();
    this.clock = clock;
  }

  /** Returns how many of the wanted entries may pass. */
  public int acquire(Data data, long projectId, int wanted) {
    int limit =
        switch (data) {
          case SPANS -> limits.spansPerDay();
          case LOGS -> limits.logsPerDay();
          case METRICS -> limits.metricsPerDay();
        };
    long day = Duration.ofSeconds(clock.instant().getEpochSecond()).toDays();
    int[] granted = new int[1];
    usages.compute(
        new Counter(data, projectId),
        (counter, usage) -> {
          int used = usage == null || usage.day() != day ? 0 : usage.used();
          granted[0] = Math.min(wanted, limit - used);
          return new Usage(day, used + granted[0]);
        });
    return granted[0];
  }

  private record Counter(Data data, long projectId) {}

  private record Usage(long day, int used) {}
}
