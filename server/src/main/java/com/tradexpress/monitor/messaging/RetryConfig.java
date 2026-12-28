package com.tradexpress.monitor.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.kafka.retrytopic.DestinationTopic;
import org.springframework.kafka.retrytopic.RetryTopicComponentFactory;
import org.springframework.kafka.retrytopic.RetryTopicConfigurationSupport;
import org.springframework.kafka.retrytopic.RetryTopicNamesProviderFactory;
import org.springframework.kafka.retrytopic.SuffixingRetryTopicNamesProviderFactory;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Retry rules. While the database is unreachable the worker waits, so messages stay in Kafka. Other
 * failures move to the retry topic and, after the last attempt, to the failed topic.
 */
@Configuration
@Profile("worker")
public class RetryConfig extends RetryTopicConfigurationSupport {
  private static final long DATABASE_WAIT_MS = 5_000;

  @Bean
  TaskScheduler retryScheduler() {
    ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    scheduler.setPoolSize(3);
    return scheduler;
  }

  @Override
  protected void configureBlockingRetries(BlockingRetriesConfigurer blockingRetries) {
    blockingRetries
        .retryOn(CannotCreateTransactionException.class, DataAccessResourceFailureException.class)
        .backOff(new FixedBackOff(DATABASE_WAIT_MS, FixedBackOff.UNLIMITED_ATTEMPTS));
  }

  @Override
  protected RetryTopicComponentFactory createComponentFactory() {
    return new RetryTopicComponentFactory() {
      @Override
      public RetryTopicNamesProviderFactory retryTopicNamesProviderFactory() {
        return new MonitorTopicNames();
      }
    };
  }

  /** Uses the documented topic names instead of the default suffixes. */
  private static final class MonitorTopicNames extends SuffixingRetryTopicNamesProviderFactory {
    @Override
    public RetryTopicNamesProvider createRetryTopicNamesProvider(
        DestinationTopic.Properties properties) {
      return new SuffixingRetryTopicNamesProvider(properties) {
        @Override
        public String getTopicName(String topic) {
          if (properties.isDltTopic()) {
            return Topics.FAILED;
          }
          return properties.isRetryTopic() ? Topics.RETRY : topic;
        }
      };
    }
  }
}
