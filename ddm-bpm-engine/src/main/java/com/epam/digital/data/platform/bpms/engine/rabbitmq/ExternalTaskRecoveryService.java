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
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.ExternalTaskService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.externaltask.ExternalTask;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Startup recovery service that re-publishes RabbitMQ notifications for all external tasks that
 * were left in an actionable state when BPMS last stopped.
 *
 * <p>Triggered once by {@link ApplicationReadyEvent} — after the full Spring context and Camunda
 * engine are initialised — so that workers do not miss tasks created before the restart.
 *
 * <p>Two groups of tasks are handled:
 * <ul>
 *   <li><strong>Unlocked tasks</strong> ({@code lockExpirationTime == null}): the task is free to
 *       be claimed. An immediate notification is published via
 *       {@link ExternalTaskRabbitPublisher#publishExternalTaskAvailable}.
 *   <li><strong>Locked tasks</strong> ({@code lockExpirationTime != null}): a worker may already
 *       be processing the task, or the worker crashed before the previous BPMS shutdown cleared the
 *       lock. A delayed notification is published via
 *       {@link ExternalTaskRabbitPublisher#publishWithDelay} with
 *       {@code delayMs = max(0, lockExpirationTime - now)}, so the message arrives in workers'
 *       queues only after the existing lock has expired.
 * </ul>
 *
 * <p>Tasks are fetched in pages of {@link ExternalTaskRabbitProperties#getRecoveryPageSize()} to
 * avoid loading the entire backlog into memory at once.
 *
 * <p>If {@link ExternalTaskRabbitProperties#getObservedTopics()} is non-empty, only tasks whose
 * topic appears in that allow-list are published — consistent with the behaviour of
 * {@link RabbitMqExternalTaskActivityBehavior}.
 *
 * <p>Only active when {@code bpm.rabbitmq.enabled=true}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "bpm.rabbitmq", name = "enabled", havingValue = "true")
public class ExternalTaskRecoveryService {

  private final ExternalTaskService externalTaskService;
  private final RuntimeService runtimeService;
  private final ExternalTaskRabbitPublisher publisher;
  private final ExternalTaskRabbitProperties properties;

  /**
   * Scans all pending external tasks on application startup and re-publishes RabbitMQ
   * notifications so that workers that were offline during a BPMS restart do not miss tasks.
   *
   * @param event the Spring {@link ApplicationReadyEvent} fired after context refresh
   */
  @EventListener
  public void onApplicationReady(ApplicationReadyEvent event) {
    log.info("Starting external task recovery: publishing notifications for pending tasks");
    var pageSize = properties.getRecoveryPageSize();
    var now = Instant.now();
    int firstResult = 0;
    int published = 0;

    List<ExternalTask> page;
    do {
      page = externalTaskService.createExternalTaskQuery()
          .listPage(firstResult, pageSize);
      if (page.isEmpty()) {
        break;
      }
      for (var task : page) {
        if (publishTask(task, now)) {
          published++;
        }
      }
      firstResult += pageSize;
    } while (!page.isEmpty());

    log.info("External task recovery complete: {} notification(s) published", published);
  }

  /**
   * Publishes a single recovery notification for {@code task}.
   *
   * <p>Returns {@code true} if a notification was sent, {@code false} if the task was skipped
   * (topic not in allow-list or variables could not be fetched).
   *
   * @param task the external task to recover
   * @param now  current instant used to compute the delay for locked tasks
   * @return {@code true} if the notification was published
   */
  boolean publishTask(ExternalTask task, Instant now) {
    var observedTopics = properties.getObservedTopics();
    if (!observedTopics.isEmpty() && !observedTopics.contains(task.getTopicName())) {
      log.debug("Skipping recovery for taskId={}: topic {} not in observed-topics list",
          task.getId(), task.getTopicName());
      return false;
    }

    var variables = runtimeService.getVariables(task.getProcessInstanceId());
    var dto = ExternalTaskMessage.builder()
        .taskId(task.getId())
        .activityId(task.getActivityId())
        .topicName(task.getTopicName())
        .processInstanceId(task.getProcessInstanceId())
        .processDefinitionKey(task.getProcessDefinitionKey())
        .priority(task.getPriority())
        .variables(variables)
        .build();

    var lockExpiry = task.getLockExpirationTime();
    if (lockExpiry == null) {
      publisher.publishExternalTaskAvailable(dto);
      log.debug("Recovery: published immediate notification for unlocked taskId={}, topic={}",
          task.getId(), task.getTopicName());
    } else {
      var delayMs = Math.max(0L, lockExpiry.toInstant().toEpochMilli() - now.toEpochMilli());
      publisher.publishWithDelay(dto, delayMs);
      log.debug(
          "Recovery: published delayed notification for locked taskId={}, topic={}, delayMs={}",
          task.getId(), task.getTopicName(), delayMs);
    }
    return true;
  }
}
