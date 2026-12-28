package com.tradexpress.monitor.observability;

import java.util.OptionalLong;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ReplicaInfo;
import org.apache.kafka.common.Node;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

/** Measures the messages that Kafka keeps on disk. */
@Component
@Profile("api")
public class KafkaStorage {
  private static final int TIMEOUT_SECONDS = 3;

  private final KafkaAdmin kafkaAdmin;

  public KafkaStorage(KafkaAdmin kafkaAdmin) {
    this.kafkaAdmin = kafkaAdmin;
  }

  /** Nothing while Kafka is not reachable. */
  public OptionalLong bytes() {
    try (Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties())) {
      var brokers =
          admin.describeCluster().nodes().get(TIMEOUT_SECONDS, TimeUnit.SECONDS).stream()
              .map(Node::id)
              .toList();
      return OptionalLong.of(
          admin
              .describeLogDirs(brokers)
              .allDescriptions()
              .get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
              .values()
              .stream()
              .flatMap(folders -> folders.values().stream())
              .flatMap(folder -> folder.replicaInfos().values().stream())
              .mapToLong(ReplicaInfo::size)
              .sum());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return OptionalLong.empty();
    } catch (ExecutionException | TimeoutException e) {
      return OptionalLong.empty();
    }
  }
}
