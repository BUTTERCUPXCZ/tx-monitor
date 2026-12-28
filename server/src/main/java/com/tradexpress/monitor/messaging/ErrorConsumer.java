package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.exception.InvalidMessageException;
import com.tradexpress.monitor.service.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Reads errors from Kafka. The offset is saved only after the database transaction succeeds. */
@Component
@Profile("worker")
public class ErrorConsumer {
  private static final Logger log = LoggerFactory.getLogger(ErrorConsumer.class);

  private final EventService events;
  private final JsonMapper json;

  public ErrorConsumer(EventService events, JsonMapper json) {
    this.events = events;
    this.json = json;
  }

  @RetryableTopic(
      attempts = "5",
      backOff = @BackOff(delayString = "${tx-monitor.retry-delay-ms:60000}"),
      autoCreateTopics = "false",
      exclude = InvalidMessageException.class)
  @KafkaListener(topics = Topics.RECEIVED)
  public void receive(String message) {
    events.save(parse(message));
  }

  @DltHandler
  public void failed(String message) {
    log.error("An error message failed every attempt and stays in {}", Topics.FAILED);
  }

  private ErrorMessage parse(String message) {
    ErrorMessage error;
    try {
      error = json.readValue(message, ErrorMessage.class);
    } catch (JacksonException e) {
      // The parser's message can quote received data, so it is left out.
      throw new InvalidMessageException("The message is not valid JSON");
    }
    if (error == null
        || !ErrorMessage.TYPE.equals(error.type())
        || error.version() != ErrorMessage.VERSION) {
      throw new InvalidMessageException("The message type or version is not supported");
    }
    return error;
  }
}
