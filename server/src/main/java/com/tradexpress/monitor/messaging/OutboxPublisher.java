package com.tradexpress.monitor.messaging;

import com.tradexpress.monitor.repository.OutboxRepository;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Sends outbox entries to Kafka and deletes them after the broker confirms. */
@Component
@Profile("worker")
public class OutboxPublisher {
  private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
  private static final int BATCH = 200;
  private static final int CONFIRM_SECONDS = 6;

  private final OutboxRepository outbox;
  private final KafkaTemplate<String, String> kafka;

  public OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafka) {
    this.outbox = outbox;
    this.kafka = kafka;
  }

  @Scheduled(fixedDelay = 300)
  @Transactional
  public void publish() throws InterruptedException {
    List<OutboxRepository.Entry> entries = outbox.lockNext(BATCH);
    if (entries.isEmpty()) {
      return;
    }
    try {
      CompletableFuture.allOf(
              entries.stream()
                  .map(e -> kafka.send(Topics.ISSUES, Long.toString(e.issueId()), e.payload()))
                  .toArray(CompletableFuture[]::new))
          .get(CONFIRM_SECONDS, TimeUnit.SECONDS);
      outbox.delete(entries.stream().map(OutboxRepository.Entry::id).toList());
    } catch (ExecutionException | TimeoutException | KafkaException e) {
      log.warn("Issue changes wait in the outbox because Kafka did not confirm them");
    }
  }
}
