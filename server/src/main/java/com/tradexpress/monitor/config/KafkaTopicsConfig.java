package com.tradexpress.monitor.config;

import com.tradexpress.monitor.messaging.Topics;
import java.time.Duration;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

/** Creates the topics at startup, because automatic topic creation is off in the broker. */
@Configuration
public class KafkaTopicsConfig {
  @Bean
  NewTopics monitorTopics() {
    return new NewTopics(
        topic(Topics.RECEIVED, 6, Duration.ofDays(7)),
        topic(Topics.RETRY, 3, Duration.ofDays(7)),
        topic(Topics.FAILED, 1, Duration.ofDays(14)),
        topic(Topics.ISSUES, 3, Duration.ofDays(1)),
        telemetry(Topics.SPANS),
        telemetry(Topics.LOGS),
        telemetry(Topics.METRICS));
  }

  /** Holds a day of data while ClickHouse is down, within a fixed disk size. */
  private static NewTopic telemetry(String name) {
    return TopicBuilder.name(name)
        .partitions(3)
        .replicas(1)
        .config(TopicConfig.RETENTION_MS_CONFIG, Long.toString(Duration.ofDays(1).toMillis()))
        .config(TopicConfig.RETENTION_BYTES_CONFIG, Integer.toString(256 * 1024 * 1024))
        .config(TopicConfig.SEGMENT_BYTES_CONFIG, Integer.toString(64 * 1024 * 1024))
        .build();
  }

  private static NewTopic topic(String name, int partitions, Duration retention) {
    return TopicBuilder.name(name)
        .partitions(partitions)
        .replicas(1)
        .config(TopicConfig.RETENTION_MS_CONFIG, Long.toString(retention.toMillis()))
        .build();
  }
}
