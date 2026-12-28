package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.MetricRow;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Saves metrics to Kafka and returns only when the broker has confirmed all of them. */
@Component
@Profile("api")
public class MetricPublisher {
  private final ConfirmedSender sender;

  public MetricPublisher(ConfirmedSender sender) {
    this.sender = sender;
  }

  public void publish(List<MetricRow> metrics) {
    sender.send(Topics.METRICS, metrics, MetricRow::instance);
  }
}
