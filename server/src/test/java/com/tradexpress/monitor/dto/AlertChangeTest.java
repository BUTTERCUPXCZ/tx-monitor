package com.tradexpress.monitor.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.tradexpress.monitor.model.Platform;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AlertChangeTest {
  @Test
  void namesTheCheckThatIsDown() {
    var rule =
        new AlertRule(1, 2, "Orders", Platform.FASTAPI, "API", AlertKind.DOWN, 2, true, null);
    assertThat(AlertChange.started(rule, 2, Instant.EPOCH).title())
        .isEqualTo("API is down: 2 checks in a row failed");
    assertThat(AlertChange.ended(rule, Instant.EPOCH).title()).isEqualTo("API is up again");
  }
}
