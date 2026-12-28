package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.repository.AccountRepository;
import com.tradexpress.monitor.repository.AlertRepository;
import com.tradexpress.monitor.repository.EventRepository;
import com.tradexpress.monitor.repository.UptimeRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Deletes old events, alerts, uptime results and sign-ins. Issues and their counts stay. It runs
 * shortly after each start and then daily, because a laptop is often off at a fixed hour.
 */
@Component
@Profile("worker")
public class RetentionJob {
  private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);
  private static final int BATCH = 5_000;

  private final EventRepository events;
  private final AlertRepository alerts;
  private final UptimeRepository uptime;
  private final AccountRepository accounts;
  private final Duration retention;
  private final Clock clock;

  public RetentionJob(
      EventRepository events,
      AlertRepository alerts,
      UptimeRepository uptime,
      AccountRepository accounts,
      MonitorProperties properties,
      Clock clock) {
    this.events = events;
    this.alerts = alerts;
    this.uptime = uptime;
    this.accounts = accounts;
    this.retention = Duration.ofDays(properties.retentionDays());
    this.clock = clock;
  }

  @Scheduled(initialDelay = 1, fixedDelay = 24 * 60, timeUnit = TimeUnit.MINUTES)
  public void deleteOldEvents() {
    Instant limit = clock.instant().minus(retention);
    alerts.deleteEndedBefore(limit);
    uptime.deleteResultsBefore(limit);
    accounts.deleteExpiredSignIns();
    long total = 0;
    int deleted;
    do {
      deleted = events.deleteReceivedBefore(limit, BATCH);
      total += deleted;
    } while (deleted == BATCH);
    if (total > 0) {
      log.info("Deleted {} events older than {} days", total, retention.toDays());
    }
  }
}
