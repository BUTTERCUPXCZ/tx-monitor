package com.tradexpress.monitor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;

/**
 * Turns off Spring's log line for every message that Kafka did not confirm. All senders wait for
 * the confirmation and log one warning themselves, while a short outage would add a line per
 * message.
 */
@Configuration
public class KafkaSendingConfig {
  @Bean
  ProducerListener<Object, Object> quietProducerListener() {
    return new ProducerListener<>() {};
  }
}
