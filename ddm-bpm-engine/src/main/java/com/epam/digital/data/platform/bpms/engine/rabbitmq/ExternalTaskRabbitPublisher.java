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

package com.epam.digital.data.platform.bpms.engine.rabbitmq;

import com.epam.digital.data.platform.bpms.api.dto.ExternalTaskMessage;
import com.epam.digital.data.platform.bpms.engine.config.rabbitmq.ExternalTaskRabbitProperties;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/**
 * Publishes external-task availability notifications to a RabbitMQ topic exchange. Workers consume
 * these notifications and call {@code POST /external-task/{taskId}/lock} to claim the task.
 *
 * <p>The underlying {@link RabbitTemplate} is configured with a
 * {@link org.springframework.core.retry.RetryTemplate} (exponential backoff), so transient
 * broker failures are retried automatically without any additional wrapper code at call sites.
 *
 * <p>Delayed delivery is implemented entirely within the BPMS JVM: {@link #publishWithDelay}
 * schedules a one-shot {@link TaskScheduler} task that calls
 * {@link #publishExternalTaskAvailable} after the specified delay. This removes the dependency on
 * the RabbitMQ Delayed Message Plugin and keeps delay semantics consistent across broker versions.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "bpm.rabbitmq", name = "enabled", havingValue = "true")
public class ExternalTaskRabbitPublisher {

  private final RabbitTemplate externalTaskRabbitTemplate;
  private final ExternalTaskRabbitProperties properties;
  private final TaskScheduler lockExpiryTaskScheduler;

  /**
   * Publishes an immediate availability notification. The routing key is set to the task's topic
   * name so that per-topic bindings on the worker side receive only relevant messages.
   *
   * @param dto the notification payload
   * @throws org.springframework.amqp.AmqpException if the message cannot be sent after all retries
   */
  public void publishExternalTaskAvailable(ExternalTaskMessage dto) {
    externalTaskRabbitTemplate.convertAndSend(
        properties.getExchangeName(),
        dto.getTopicName(),
        dto);
    log.debug("Published external task notification: taskId={}, topic={}",
        dto.getTaskId(), dto.getTopicName());
  }

  /**
   * Schedules an availability notification to be published after {@code delayMs} milliseconds.
   *
   * <p>The delay is implemented via {@link TaskScheduler#schedule} on the BPMS JVM — no
   * broker-side plugin is required. When the scheduled instant arrives,
   * {@link #publishExternalTaskAvailable} is called on a scheduler thread.
   *
   * <p>If {@code delayMs} is zero or negative, the notification is published immediately on the
   * calling thread without scheduling overhead.
   *
   * @param dto     the notification payload
   * @param delayMs delay in milliseconds; values &le; 0 result in immediate publish
   * @throws org.springframework.amqp.AmqpException if {@code delayMs &le; 0} and the publish
   *     fails after all retries; for positive delays the exception is thrown on the scheduler
   *     thread at delivery time
   */
  public void publishWithDelay(ExternalTaskMessage dto, long delayMs) {
    if (delayMs <= 0) {
      publishExternalTaskAvailable(dto);
      return;
    }
    var deliverAt = Instant.now().plusMillis(delayMs);
    lockExpiryTaskScheduler.schedule(() -> {
      log.debug("Delivering scheduled notification: taskId={}, topic={}", dto.getTaskId(),
          dto.getTopicName());
      publishExternalTaskAvailable(dto);
    }, deliverAt);
    log.debug("Scheduled delayed notification: taskId={}, topic={}, delayMs={}",
        dto.getTaskId(), dto.getTopicName(), delayMs);
  }
}
