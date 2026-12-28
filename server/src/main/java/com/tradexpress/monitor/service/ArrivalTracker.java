package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.Signal;
import com.tradexpress.monitor.repository.SignalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/**
 * Notes what each app sends. It is saved in the background, so that apps never wait for it and can
 * send while the database is down.
 */
@Service
@Profile("api")
public class ArrivalTracker {
  private static final Logger log = LoggerFactory.getLogger(ArrivalTracker.class);

  private final SignalRepository signals;
  private final Clock clock;
  private final Map<Source, Instant> unsaved = new ConcurrentHashMap<>();

  public ArrivalTracker(SignalRepository signals, Clock clock) {
    this.signals = signals;
    this.clock = clock;
  }

  private record Source(long projectId, Signal signal) {}

  public void arrived(long projectId, Signal signal) {
    unsaved.put(new Source(projectId, signal), clock.instant());
  }

  @Scheduled(fixedDelay = 2_000)
  void save() {
    try {
      unsaved.forEach((source, time) -> {
        signals.save(source.projectId(), source.signal(), time);
        // Stays for the next time if newer data arrived while saving.
        unsaved.remove(source, time);
      });
    } catch (DataAccessException | TransactionException e) {
      log.warn("The connection status is saved later: {}", e.getClass().getSimpleName());
    }
  }
}
