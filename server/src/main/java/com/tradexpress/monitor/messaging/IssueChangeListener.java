package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.service.LiveUpdates;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Passes issue and alert changes to connected desktop apps. Every API process needs all changes, so
 * each one uses its own consumer group and starts at the newest message.
 */
@Component
@Profile("api")
public class IssueChangeListener {
  private final LiveUpdates updates;

  public IssueChangeListener(LiveUpdates updates) {
    this.updates = updates;
  }

  @KafkaListener(
      topics = Topics.ISSUES,
      groupId = "tx-monitor-api-#{T(java.util.UUID).randomUUID()}",
      concurrency = "1",
      properties = "auto.offset.reset=latest")
  public void changed(String message) {
    updates.send(message);
  }
}
