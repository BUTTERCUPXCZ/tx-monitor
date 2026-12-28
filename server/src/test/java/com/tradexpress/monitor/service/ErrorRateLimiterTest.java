package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.exception.IngestException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class ErrorRateLimiterTest {
  private static final Instant START = Instant.parse("2026-12-28T06:00:10Z");
  private final MonitorProperties properties =
      new MonitorProperties(
          new MonitorProperties.Ingest(100, 5),
          null,
          30,
          500,
          java.time.Duration.ofSeconds(60),
          null,
          List.of());

  @Test
  void acceptsUpToTheLimitThenRefusesPerProject() {
    ErrorRateLimiter limiter = new ErrorRateLimiter(properties, fixed(START));
    assertThat(limiter.acquire(1, 3)).isEqualTo(3);
    assertThat(limiter.acquire(1, 3)).isEqualTo(2);
    assertThatExceptionOfType(IngestException.class)
        .isThrownBy(() -> limiter.acquire(1, 1))
        .satisfies(e -> assertThat(e.retryAfterSeconds()).isEqualTo(50));
    assertThat(limiter.acquire(2, 1)).isEqualTo(1);
    assertThat(limiter.acquire(1, 0)).isZero();
  }

  @Test
  void startsAgainInTheNextMinute() {
    MovableClock clock = new MovableClock(START);
    ErrorRateLimiter limiter = new ErrorRateLimiter(properties, clock);
    limiter.acquire(1, 5);
    clock.now = START.plus(Duration.ofMinutes(1));
    assertThat(limiter.acquire(1, 5)).isEqualTo(5);
  }

  private static Clock fixed(Instant instant) {
    return Clock.fixed(instant, ZoneOffset.UTC);
  }

  private static final class MovableClock extends Clock {
    private Instant now;

    MovableClock(Instant now) {
      this.now = now;
    }

    @Override
    public Instant instant() {
      return now;
    }

    @Override
    public ZoneOffset getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }
  }
}
