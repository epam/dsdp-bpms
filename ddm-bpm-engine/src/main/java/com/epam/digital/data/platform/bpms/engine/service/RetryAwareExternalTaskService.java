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

package com.epam.digital.data.platform.bpms.engine.service;

import java.time.Instant;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.impl.ExternalTaskServiceImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/**
 * Extension of {@link ExternalTaskServiceImpl} that fires {@link ExternalTaskAvailableEvent} for
 * every transition where an external task becomes available for workers to lock.
 *
 * <p>Three transitions are covered, all in one place:
 * <ul>
 *   <li>{@link #handleFailure} with remaining retries — delayed event with
 *       {@code delayMs = retryTimeout}.
 *   <li>{@link #unlock} (REST API) — immediate event ({@code delayMs = 0}).
 *   <li>Lock expiration (worker crash) — {@link #lock} schedules a one-shot check at the lock's
 *       expiry time; the check publishes only if the {@code lockExpirationTime} has not been
 *       changed by a subsequent {@code handleFailure} or {@code unlock} call, ensuring exactly one
 *       event per availability transition with no duplicates.
 * </ul>
 *
 * <p>Only active when {@code bpm.rabbitmq.enabled=true}.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "bpm.rabbitmq", name = "enabled", havingValue = "true")
public class RetryAwareExternalTaskService extends ExternalTaskServiceImpl {

  private final ApplicationEventPublisher eventPublisher;
  private final TaskScheduler taskScheduler;

  public RetryAwareExternalTaskService(ApplicationEventPublisher eventPublisher,
      TaskScheduler taskScheduler) {
    this.eventPublisher = eventPublisher;
    this.taskScheduler = taskScheduler;
  }

  /**
   * Overrides only the most-specific 8-parameter variant. Camunda's less-specific
   * {@code handleFailure} overloads all delegate to this one via {@code this}, so overriding here
   * is sufficient to intercept every call path without double-publishing.
   *
   * <p>Publishes an {@link ExternalTaskAvailableEvent} with {@code delayMs = retryTimeout} when
   * retries remain, so that workers are notified exactly when the task becomes eligible again.
   */
  @Override
  public void handleFailure(String externalTaskId, String workerId,
      String errorMessage, String errorDetails, int retries, long retryTimeout,
      Map<String, Object> variables, Map<String, Object> localVariables) {
    super.handleFailure(externalTaskId, workerId, errorMessage, errorDetails, retries,
        retryTimeout, variables, localVariables);
    if (retries <= 0) {
      return;
    }
    var task = createExternalTaskQuery().externalTaskId(externalTaskId).singleResult();
    publishAvailableEvent(
        externalTaskId,
        task != null ? task.getActivityId(): null,
        task != null ? task.getTopicName() : null,
        task != null ? task.getProcessInstanceId() : null,
        task != null ? task.getProcessDefinitionKey() : null,
        retryTimeout);
    log.debug("Scheduled available event after failure: taskId={}, topic={}, retries={}, delayMs={}",
        externalTaskId, task != null ? task.getTopicName() : null, retries, retryTimeout);
  }

  /**
   * Publishes an immediate {@link ExternalTaskAvailableEvent} ({@code delayMs = 0}) after the lock
   * is cleared so workers are notified without waiting.
   *
   * @param externalTaskId the id of the external task to unlock
   */
  @Override
  public void unlock(String externalTaskId) {
    super.unlock(externalTaskId);
    var task = createExternalTaskQuery().externalTaskId(externalTaskId).singleResult();
    if (task == null) {
      log.warn("Cannot publish available event after unlock for taskId={}: task not found",
          externalTaskId);
      return;
    }
    publishAvailableEvent(externalTaskId, task.getActivityId(), task.getTopicName(), task.getProcessInstanceId(),
        task.getProcessDefinitionKey(), 0L);
    log.debug("Published available event after unlock: taskId={}, topic={}",
        externalTaskId, task.getTopicName());
  }

  /**
   * Schedules a one-shot check at the lock's expiry time to handle the worker-crash scenario.
   *
   * <p>When the check fires, it queries the task's current {@code lockExpirationTime}:
   * <ul>
   *   <li>If unchanged — the worker crashed without calling {@code handleFailure} or
   *       {@code unlock} — an immediate {@link ExternalTaskAvailableEvent} is published.
   *   <li>If changed or cleared — {@code handleFailure} or {@code unlock} already published
   *       the correct event — the check is a no-op.
   * </ul>
   *
   * <p>This guarantees exactly one notification per availability transition with no duplicates.
   *
   * @param externalTaskId the id of the task to lock
   * @param workerId       the worker acquiring the lock
   * @param lockDuration   lock duration in milliseconds
   */
  @Override
  public void lock(String externalTaskId, String workerId, long lockDuration) {
    super.lock(externalTaskId, workerId, lockDuration);
    var task = createExternalTaskQuery().externalTaskId(externalTaskId).singleResult();
    if (task == null || task.getLockExpirationTime() == null) {
      log.warn("Cannot schedule lock-expiry check for taskId={}: task or lock expiry not found",
          externalTaskId);
      return;
    }
    var expectedExpiry = task.getLockExpirationTime().toInstant();
    taskScheduler.schedule(() -> checkAndPublishOnExpiry(externalTaskId, expectedExpiry),
        expectedExpiry);
    log.debug("Scheduled lock-expiry check: taskId={}, topic={}, expiry={}",
        externalTaskId, task.getTopicName(), expectedExpiry);
  }

  private void checkAndPublishOnExpiry(String taskId, Instant expectedExpiry) {
    var task = createExternalTaskQuery().externalTaskId(taskId).singleResult();
    if (task == null) {
      return;
    }
    var actualExpiry = task.getLockExpirationTime();
    if (actualExpiry == null || !actualExpiry.toInstant().equals(expectedExpiry)) {
      return;
    }
    publishAvailableEvent(taskId, task.getActivityId(), task.getTopicName(), task.getProcessInstanceId(),
        task.getProcessDefinitionKey(), 0L);
    log.debug("Published lock-expiry event for crashed worker: taskId={}", taskId);
  }

  private void publishAvailableEvent(String taskId, String activityId, String topicName, String processInstanceId,
      String processDefinitionKey, long delayMs) {
    var event = ExternalTaskAvailableEvent.builder()
        .taskId(taskId)
        .activityId(activityId)
        .topicName(topicName)
        .processInstanceId(processInstanceId)
        .processDefinitionKey(processDefinitionKey)
        .delayMs(delayMs)
        .build();
    eventPublisher.publishEvent(event);
  }
}
