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
import com.epam.digital.data.platform.bpms.engine.service.ExternalTaskAvailableEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.impl.history.event.HistoricExternalTaskLogEntity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Listens for external task availability events and publishes notifications to RabbitMQ.
 *
 * <p>Handles two event sources:
 * <ul>
 *   <li>{@link HistoricExternalTaskLogEntity} Spring events published by Camunda's
 *       {@code EventPublisherPlugin} — covers task creation ({@code EXTERNAL_TASK_CREATE}).
 *   <li>{@link ExternalTaskAvailableEvent} — covers unlock, handleFailure with retries,
 *       and lock expiry (fired by
 *       {@link com.epam.digital.data.platform.bpms.engine.service.RetryAwareExternalTaskService}).
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "bpm.rabbitmq", name = "enabled", havingValue = "true")
public class ExternalTaskAvailableEventListener {

  private final ExternalTaskRabbitPublisher publisher;
  private final RuntimeService runtimeService;

  /**
   * Handles an available event by publishing a notification to RabbitMQ.
   *
   * @param event the event fired by
   *     {@link com.epam.digital.data.platform.bpms.engine.service.RetryAwareExternalTaskService}
   */
  @EventListener
  public void onExternalTaskAvailable(ExternalTaskAvailableEvent event) {
    if (event.getTopicName() == null) {
      log.warn("Cannot publish notification for taskId={}: topicName is null", event.getTaskId());
      return;
    }
    var variables = runtimeService.getVariables(event.getProcessInstanceId());
    var dto = ExternalTaskMessage.builder()
        .taskId(event.getTaskId())
        .activityId(event.getActivityId())
        .topicName(event.getTopicName())
        .processInstanceId(event.getProcessInstanceId())
        .processDefinitionKey(event.getProcessDefinitionKey())
        .variables(variables)
        .build();
    if (event.getDelayMs() > 0) {
      publisher.publishWithDelay(dto, event.getDelayMs());
      log.debug("Published delayed notification: taskId={}, topic={}, delayMs={}",
          event.getTaskId(), event.getTopicName(), event.getDelayMs());
    } else {
      publisher.publishExternalTaskAvailable(dto);
      log.debug("Published immediate notification: taskId={}, topic={}",
          event.getTaskId(), event.getTopicName());
    }
  }
}
