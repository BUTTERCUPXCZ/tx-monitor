package com.tradexpress.monitor.service;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.repository.UptimeRepository;
import com.tradexpress.monitor.repository.UptimeRepository.Due;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

/** Runs the uptime checks that are due, side by side, so a slow address does not delay others. */
@Component
@Profile("worker")
public class UptimeJob {
  private static final Logger log = LoggerFactory.getLogger(UptimeJob.class);
  private static final int BATCH = 50;

  private final UptimeRepository uptime;
  private final UptimeChecker checker;
  private final UptimeChanges changes;
  private final Duration interval;
  private final Clock clock;

  public UptimeJob(
      UptimeRepository uptime,
      UptimeChecker checker,
      UptimeChanges changes,
      MonitorProperties properties,
      Clock clock) {
    this.uptime = uptime;
    this.checker = checker;
    this.changes = changes;
    this.interval = properties.uptimeInterval();
    this.clock = clock;
  }

  @Scheduled(fixedDelay = 1_000)
  public void run() {
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      uptime
          .takeDue(clock.instant(), interval, BATCH)
          .forEach(check -> threads.execute(() -> run(check)));
    } catch (DataAccessException e) {
      log.warn("Uptime was not checked: {}", e.getMessage());
    }
  }

  private void run(Due check) {
    try {
      changes.save(check, checker.check(check.url()));
    } catch (DataAccessException | TransactionException e) {
      log.warn("The result of uptime check {} was not saved: {}", check.id(), e.getMessage());
    }
  }
}
