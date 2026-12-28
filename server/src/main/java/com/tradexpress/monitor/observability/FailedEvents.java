package com.tradexpress.monitor.observability;

import com.tradexpress.monitor.dto.SystemStatus;
import com.tradexpress.monitor.messaging.Topics;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

/** Counts the messages in the failed topic, which has one partition. */
@Component
@Profile("api")
public class FailedEvents {
  private static final int TIMEOUT_SECONDS = 3;
  private static final TopicPartition FAILED = new TopicPartition(Topics.FAILED, 0);

  private final KafkaAdmin kafkaAdmin;

  public FailedEvents(KafkaAdmin kafkaAdmin) {
    this.kafkaAdmin = kafkaAdmin;
  }

  public SystemStatus status() throws InterruptedException, ExecutionException, TimeoutException {
    try (Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties())) {
      return new SystemStatus(
          offset(admin, OffsetSpec.latest()) - offset(admin, OffsetSpec.earliest()));
    }
  }

  private static long offset(Admin admin, OffsetSpec spec)
      throws InterruptedException, ExecutionException, TimeoutException {
    return admin
        .listOffsets(Map.of(FAILED, spec))
        .partitionResult(FAILED)
        .get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .offset();
  }
}
