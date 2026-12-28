package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.SpanRow;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Saves performance data to Kafka and returns only when the broker has confirmed all of it. */
@Component
@Profile("api")
public class SpanPublisher {
  private final ConfirmedSender sender;

  public SpanPublisher(ConfirmedSender sender) {
    this.sender = sender;
  }

  public void publish(List<SpanRow> spans) {
    sender.send(Topics.SPANS, spans, SpanRow::traceId);
  }
}
