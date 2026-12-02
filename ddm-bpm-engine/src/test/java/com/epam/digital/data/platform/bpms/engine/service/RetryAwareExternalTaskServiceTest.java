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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Date;
import org.camunda.bpm.engine.externaltask.ExternalTask;
import org.camunda.bpm.engine.externaltask.ExternalTaskQuery;
import org.camunda.bpm.engine.impl.interceptor.CommandExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.TaskScheduler;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RetryAwareExternalTaskServiceTest {

  private RetryAwareExternalTaskService service;

  @Mock
  private ApplicationEventPublisher eventPublisher;
  @Mock
  private TaskScheduler taskScheduler;
  @Mock
  private CommandExecutor commandExecutor;
  @Mock
  private ExternalTaskQuery taskQuery;
  @Mock
  private ExternalTask externalTask;

  private static final String TASK_ID = "task-1";
  private static final String WORKER_ID = "worker-1";
  private static final String TOPIC = "my-topic";
  private static final String PI_ID = "pi-1";

  @BeforeEach
  void setUp() {
    service = spy(new RetryAwareExternalTaskService(eventPublisher, taskScheduler));
    service.setCommandExecutor(commandExecutor);
    when(commandExecutor.execute(any())).thenReturn(null);

    doReturn(taskQuery).when(service).createExternalTaskQuery();
    doReturn(taskQuery).when(taskQuery).externalTaskId(any());
    doReturn(externalTask).when(taskQuery).singleResult();
    when(externalTask.getTopicName()).thenReturn(TOPIC);
    when(externalTask.getProcessInstanceId()).thenReturn(PI_ID);
  }

  @Test
  void handleFailure_withRetries_publishesDelayedEvent() {
    service.handleFailure(TASK_ID, WORKER_ID, "error", "details", 2, 5000L);

    verify(eventPublisher).publishEvent(
        argThat((ExternalTaskAvailableEvent ev) ->
            TASK_ID.equals(ev.getTaskId())
            && TOPIC.equals(ev.getTopicName())
            && PI_ID.equals(ev.getProcessInstanceId())
            && ev.getDelayMs() == 5000L));
  }

  @Test
  void handleFailure_zeroRetries_doesNotPublishEvent() {
    service.handleFailure(TASK_ID, WORKER_ID, "error", "details", 0, 0L);

    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void handleFailure_fiveParamVariant_withRetries_publishesEvent() {
    service.handleFailure(TASK_ID, WORKER_ID, "error", 3, 2000L);

    verify(eventPublisher).publishEvent(any(ExternalTaskAvailableEvent.class));
  }

  @Test
  void handleFailure_eightParamVariant_withRetries_publishesEvent() {
    service.handleFailure(TASK_ID, WORKER_ID, "error", "details", 1, 1000L, null, null);

    verify(eventPublisher).publishEvent(any(ExternalTaskAvailableEvent.class));
  }

  @Test
  void unlock_taskFound_publishesImmediateEvent() {
    service.unlock(TASK_ID);

    verify(eventPublisher).publishEvent(
        argThat((ExternalTaskAvailableEvent ev) ->
            TASK_ID.equals(ev.getTaskId())
            && TOPIC.equals(ev.getTopicName())
            && PI_ID.equals(ev.getProcessInstanceId())
            && ev.getDelayMs() == 0L));
  }

  @Test
  void unlock_taskNotFound_doesNotPublishEvent() {
    doReturn(null).when(taskQuery).singleResult();

    service.unlock(TASK_ID);

    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void lock_schedulesExpiryCheckAtLockExpiry() {
    var expiry = new Date(System.currentTimeMillis() + 60000L);
    when(externalTask.getLockExpirationTime()).thenReturn(expiry);

    service.lock(TASK_ID, WORKER_ID, 60000L);

    verify(taskScheduler).schedule(any(Runnable.class), eq(expiry.toInstant()));
    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void lock_taskNotFound_doesNotSchedule() {
    doReturn(null).when(taskQuery).singleResult();

    service.lock(TASK_ID, WORKER_ID, 60000L);

    verify(taskScheduler, never()).schedule(any(), any(Instant.class));
    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void lock_expiryCheck_lockUnchanged_publishesImmediateEvent() {
    var expiry = new Date(System.currentTimeMillis() + 60000L);
    when(externalTask.getLockExpirationTime()).thenReturn(expiry);

    var runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    service.lock(TASK_ID, WORKER_ID, 60000L);
    verify(taskScheduler).schedule(runnableCaptor.capture(), any(Instant.class));

    runnableCaptor.getValue().run();

    verify(eventPublisher).publishEvent(
        argThat((ExternalTaskAvailableEvent ev) ->
            TASK_ID.equals(ev.getTaskId())
            && TOPIC.equals(ev.getTopicName())
            && PI_ID.equals(ev.getProcessInstanceId())
            && ev.getDelayMs() == 0L));
  }

  @Test
  void lock_expiryCheck_lockChangedByHandleFailure_skipsPublish() {
    var originalExpiry = new Date(System.currentTimeMillis() + 60000L);
    when(externalTask.getLockExpirationTime()).thenReturn(originalExpiry);

    var runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    service.lock(TASK_ID, WORKER_ID, 60000L);
    verify(taskScheduler).schedule(runnableCaptor.capture(), any(Instant.class));

    // Simulate handleFailure having updated the lock expiry to a different value
    var newExpiry = new Date(System.currentTimeMillis() + 5000L);
    when(externalTask.getLockExpirationTime()).thenReturn(newExpiry);

    runnableCaptor.getValue().run();

    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void lock_expiryCheck_lockClearedByUnlock_skipsPublish() {
    var expiry = new Date(System.currentTimeMillis() + 60000L);
    when(externalTask.getLockExpirationTime()).thenReturn(expiry);

    var runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    service.lock(TASK_ID, WORKER_ID, 60000L);
    verify(taskScheduler).schedule(runnableCaptor.capture(), any(Instant.class));

    // Simulate unlock having cleared the lock expiry
    when(externalTask.getLockExpirationTime()).thenReturn(null);

    runnableCaptor.getValue().run();

    verify(eventPublisher, never()).publishEvent(any());
  }

  @Test
  void lock_expiryCheck_taskCompleted_skipsPublish() {
    var expiry = new Date(System.currentTimeMillis() + 60000L);
    when(externalTask.getLockExpirationTime()).thenReturn(expiry);

    var runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    service.lock(TASK_ID, WORKER_ID, 60000L);
    verify(taskScheduler).schedule(runnableCaptor.capture(), any(Instant.class));

    // Simulate task having been completed and removed
    doReturn(null).when(taskQuery).singleResult();

    runnableCaptor.getValue().run();

    verify(eventPublisher, never()).publishEvent(any());
  }
}
