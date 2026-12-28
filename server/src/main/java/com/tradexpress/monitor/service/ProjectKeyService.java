package com.tradexpress.monitor.service;

import com.tradexpress.monitor.exception.IngestException;
import com.tradexpress.monitor.repository.ProjectKeyRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/**
 * Finds the project of a key. Known keys are remembered briefly, and a little longer while the
 * database is down, so errors can still reach Kafka.
 */
@Service
@Profile("api")
public class ProjectKeyService {
  static final Duration FRESH = Duration.ofSeconds(30);
  static final Duration USABLE_WHILE_DOWN = Duration.ofMinutes(10);
  private static final Pattern FORMAT = Pattern.compile("txm_[0-9a-f]{32}");

  private final ProjectKeyRepository keys;
  private final Clock clock;
  private final Map<String, Entry> known = new ConcurrentHashMap<>();

  public ProjectKeyService(ProjectKeyRepository keys, Clock clock) {
    this.keys = keys;
    this.clock = clock;
  }

  public long requireProjectId(String key) {
    if (key == null || !FORMAT.matcher(key).matches()) {
      throw IngestException.unauthorized();
    }
    Entry entry = known.get(key);
    if (entry != null && entry.isYoungerThan(FRESH, clock.instant())) {
      return entry.projectId();
    }
    return load(key, entry);
  }

  /** Makes a change to a key count at once instead of after the cache time. */
  void forget(String key) {
    known.remove(key);
  }

  private long load(String key, Entry previous) {
    Optional<Long> projectId;
    try {
      projectId = keys.findProjectIdByActiveKey(key);
    } catch (DataAccessException | TransactionException e) {
      if (previous != null && previous.isYoungerThan(USABLE_WHILE_DOWN, clock.instant())) {
        return previous.projectId();
      }
      throw IngestException.unavailable(e);
    }
    if (projectId.isEmpty()) {
      known.remove(key);
      throw IngestException.unauthorized();
    }
    known.put(key, new Entry(projectId.get(), clock.instant()));
    return projectId.get();
  }

  private record Entry(long projectId, Instant loadedAt) {
    boolean isYoungerThan(Duration age, Instant now) {
      return loadedAt.plus(age).isAfter(now);
    }
  }
}
