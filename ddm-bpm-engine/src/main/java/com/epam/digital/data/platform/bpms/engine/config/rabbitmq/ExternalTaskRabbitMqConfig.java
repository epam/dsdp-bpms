/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.bpms.engine.config.rabbitmq;

import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Duration;

/**
 * Wires the RabbitMQ exchange and {@link RabbitTemplate} used to publish external-task
 * notifications. The template is configured with a {@link RetryTemplate} (exponential backoff) so
 * that transient broker failures are retried transparently on the calling thread. Only activates
 * when {@code bpm.rabbitmq.enabled=true}.
 */
@Configuration
@ConditionalOnProperty(prefix = "bpm.rabbitmq", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(ExternalTaskRabbitProperties.class)
public class ExternalTaskRabbitMqConfig {

  @Bean
  public TopicExchange externalTaskExchange(ExternalTaskRabbitProperties properties) {
    return ExchangeBuilder.topicExchange(properties.getExchangeName()).durable(true).build();
  }

  @Bean
  public JacksonJsonMessageConverter externalTaskRabbitMessageConverter() {
    return new JacksonJsonMessageConverter();
  }

  /**
   * {@link RabbitTemplate} for external-task notifications. A {@link RetryTemplate} with
   * exponential backoff is attached so that publish failures due to transient broker unavailability
   * are retried automatically without any additional wrapper code at call sites.
   *
   * @param connectionFactory                  AMQP connection factory
   * @param externalTaskRabbitMessageConverter JSON message converter
   * @param properties                         retry tuning properties
   * @return configured template
   */
  @Bean
  public RabbitTemplate externalTaskRabbitTemplate(
      ConnectionFactory connectionFactory,
      JacksonJsonMessageConverter externalTaskRabbitMessageConverter,
      ExternalTaskRabbitProperties properties) {
    var template = new RabbitTemplate(connectionFactory);
    template.setMessageConverter(externalTaskRabbitMessageConverter);
    template.setMandatory(true);
    template.setRetryTemplate(buildRetryTemplate(properties));
    return template;
  }

  /**
   * {@link TaskScheduler} used to fire one-shot lock-expiry checks in
   * {@link com.epam.digital.data.platform.bpms.engine.service.RetryAwareExternalTaskService}.
   */
  @Bean
  public TaskScheduler lockExpiryTaskScheduler(
      @Value("${bpm.rabbitmq.lock-expiry-check-pool-size}") int poolSize) {
    var scheduler = new ThreadPoolTaskScheduler();
    scheduler.setPoolSize(poolSize);
    scheduler.setThreadNamePrefix("lock-expiry-check-");
    return scheduler;
  }

  private RetryTemplate buildRetryTemplate(ExternalTaskRabbitProperties properties) {
    var retryPolicy = RetryPolicy.builder()
        .maxRetries(properties.getNotificationRetryAttempts())
        .delay(Duration.ofMillis(properties.getNotificationRetryInitialIntervalMs()))
        .multiplier(properties.getNotificationRetryMultiplier())
        .maxDelay(Duration.ofMillis(properties.getNotificationRetryMaxIntervalMs()))
        .build();

    var template = new RetryTemplate();
    template.setRetryPolicy(retryPolicy);
    return template;
  }
}
