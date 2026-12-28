package com.tradexpress.monitor.config;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/** Reads performance data in large batches, because ClickHouse stores few large inserts best. */
@Configuration
@Profile("telemetry")
public class TelemetryKafkaConfig {
  public static final String BATCHES = "telemetryBatches";
  private static final int MAX_ROWS = 5_000;
  private static final int WANTED_BYTES = 500_000;
  private static final int MAX_WAIT_MS = 1_000;
  private static final long RETRY_MS = 5_000;

  @Bean(BATCHES)
  ConcurrentKafkaListenerContainerFactory<String, String> telemetryBatches(
      ConsumerFactory<String, String> defaults) {
    Map<String, Object> settings = new HashMap<>(defaults.getConfigurationProperties());
    settings.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, MAX_ROWS);
    settings.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG, WANTED_BYTES);
    settings.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, MAX_WAIT_MS);
    var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
    factory.setConsumerFactory(new DefaultKafkaConsumerFactory<>(settings));
    factory.setBatchListener(true);
    factory.setCommonErrorHandler(
        new DefaultErrorHandler(new FixedBackOff(RETRY_MS, FixedBackOff.UNLIMITED_ATTEMPTS)));
    return factory;
  }
}
