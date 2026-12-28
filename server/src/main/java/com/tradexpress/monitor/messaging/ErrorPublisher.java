package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.exception.IngestException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Saves errors to Kafka and returns only when the broker has confirmed all of them. */
@Component
@Profile("api")
public class ErrorPublisher {
  private static final int CONFIRM_SECONDS = 6;

  private final KafkaTemplate<String, String> kafka;
  private final JsonMapper json;

  public ErrorPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
    this.kafka = kafka;
    this.json = json;
  }

  public void publish(List<ErrorMessage> errors) {
    try {
      CompletableFuture.allOf(
              errors.stream()
                  .map(e -> kafka.send(Topics.RECEIVED, e.errorId(), json.writeValueAsString(e)))
                  .toArray(CompletableFuture[]::new))
          .get(CONFIRM_SECONDS, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw IngestException.unavailable(e);
    } catch (ExecutionException | TimeoutException | KafkaException e) {
      throw IngestException.unavailable(e);
    }
  }
}
