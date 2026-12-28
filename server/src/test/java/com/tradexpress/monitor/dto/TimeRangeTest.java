package com.tradexpress.monitor.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TimeRangeTest {
  private static final Instant NOW = Instant.parse("2026-12-28T06:07:08Z");

  @Test
  void startsAtAWholeStep() {
    assertThat(TimeRange.HOUR.start(NOW)).isEqualTo("2026-12-28T05:08:00Z");
    assertThat(TimeRange.DAY.start(NOW)).isEqualTo("2026-12-27T06:15:00Z");
  }

  @ParameterizedTest
  @EnumSource
  void lastStepContainsNow(TimeRange range) {
    Instant end = range.start(NOW).plus(range.step().multipliedBy(range.steps()));
    assertThat(NOW).isBefore(end).isAfterOrEqualTo(end.minus(range.step()));
  }
}
