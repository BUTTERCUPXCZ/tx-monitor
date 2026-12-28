package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.LogRow;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Saves logs to Kafka and returns only when the broker has confirmed all of them. */
@Component
@Profile("api")
public class LogPublisher {
  private final ConfirmedSender sender;

  public LogPublisher(ConfirmedSender sender) {
    this.sender = sender;
  }

  public void publish(List<LogRow> logs) {
    sender.send(Topics.LOGS, logs, LogRow::logId);
  }
}
