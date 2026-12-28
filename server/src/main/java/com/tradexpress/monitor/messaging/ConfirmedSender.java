package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.exception.IngestException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Sends messages as JSON and waits until the broker has confirmed all of them. */
@Component
@Profile("api")
public class ConfirmedSender {
  private static final int CONFIRM_SECONDS = 6;

  private final KafkaTemplate<String, String> kafka;
  private final JsonMapper json;

  public ConfirmedSender(KafkaTemplate<String, String> kafka, JsonMapper json) {
    this.kafka = kafka;
    this.json = json;
  }

  <T> void send(String topic, List<T> messages, Function<T, String> key) {
    try {
      CompletableFuture.allOf(
              messages.stream()
                  .map(m -> kafka.send(topic, key.apply(m), json.writeValueAsString(m)))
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
