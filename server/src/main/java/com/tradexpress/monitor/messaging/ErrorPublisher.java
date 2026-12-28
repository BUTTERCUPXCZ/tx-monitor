package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.ErrorMessage;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Saves errors to Kafka and returns only when the broker has confirmed all of them. */
@Component
@Profile("api")
public class ErrorPublisher {
  private final ConfirmedSender sender;

  public ErrorPublisher(ConfirmedSender sender) {
    this.sender = sender;
  }

  public void publish(List<ErrorMessage> errors) {
    sender.send(Topics.RECEIVED, errors, ErrorMessage::errorId);
  }
}
