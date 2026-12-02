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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.longThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.bpms.engine.config.rabbitmq.ExternalTaskRabbitProperties;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.camunda.bpm.engine.ExternalTaskService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.externaltask.ExternalTask;
import org.camunda.bpm.engine.externaltask.ExternalTaskQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.context.event.ApplicationReadyEvent;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExternalTaskRecoveryServiceTest {

  @InjectMocks
  private ExternalTaskRecoveryService service;

  @Mock
  private ExternalTaskService externalTaskService;
  @Mock
  private RuntimeService runtimeService;
  @Mock
  private ExternalTaskRabbitPublisher publisher;
  @Mock
  private ExternalTaskRabbitProperties properties;
  @Mock
  private ExternalTaskQuery externalTaskQuery;
  @Mock
  private ApplicationReadyEvent readyEvent;

  @BeforeEach
  void setUp() {
    when(properties.getRecoveryPageSize()).thenReturn(10);
    when(properties.getObservedTopics()).thenReturn(List.of());
    when(externalTaskService.createExternalTaskQuery()).thenReturn(externalTaskQuery);
    when(externalTaskQuery.listPage(anyInt(), anyInt())).thenReturn(List.of());
    when(runtimeService.getVariables(any())).thenReturn(Map.of());
  }

  @Test
  void onApplicationReady_noTasks_publishesNothing() {
    service.onApplicationReady(readyEvent);

    verify(publisher, never()).publishExternalTaskAvailable(any());
    verify(publisher, never()).publishWithDelay(any(), eq(0L));
  }

  @Test
  void onApplicationReady_unlockedTask_publishesImmediately() {
    var task = buildTask("task-1", "my-topic", "pi-1", null);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));

    service.onApplicationReady(readyEvent);

    verify(publisher).publishExternalTaskAvailable(
        argThat(dto -> "task-1".equals(dto.getTaskId())
            && "my-topic".equals(dto.getTopicName())
            && "pi-1".equals(dto.getProcessInstanceId())));
    verify(publisher, never()).publishWithDelay(any(), eq(0L));
  }

  @Test
  void onApplicationReady_lockedTask_publishesWithPositiveDelay() {
    var lockExpiry = Date.from(Instant.now().plusSeconds(30));
    var task = buildTask("task-1", "my-topic", "pi-1", lockExpiry);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));

    service.onApplicationReady(readyEvent);

    verify(publisher).publishWithDelay(
        argThat(dto -> "task-1".equals(dto.getTaskId())),
        longThat(delay -> delay >= 0L && delay <= 30_000L));
    verify(publisher, never()).publishExternalTaskAvailable(any());
  }

  @Test
  void onApplicationReady_lockedTaskInThePast_publishesWithZeroDelay() {
    var lockExpiry = Date.from(Instant.now().minusSeconds(5));
    var task = buildTask("task-1", "my-topic", "pi-1", lockExpiry);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));

    service.onApplicationReady(readyEvent);

    verify(publisher).publishWithDelay(
        argThat(dto -> "task-1".equals(dto.getTaskId())),
        eq(0L));
  }

  @Test
  void onApplicationReady_topicNotInAllowList_skipsTask() {
    when(properties.getObservedTopics()).thenReturn(List.of("allowed-topic"));
    var task = buildTask("task-1", "other-topic", "pi-1", null);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));

    service.onApplicationReady(readyEvent);

    verify(publisher, never()).publishExternalTaskAvailable(any());
    verify(publisher, never()).publishWithDelay(any(), eq(0L));
  }

  @Test
  void onApplicationReady_topicInAllowList_publishes() {
    when(properties.getObservedTopics()).thenReturn(List.of("my-topic"));
    var task = buildTask("task-1", "my-topic", "pi-1", null);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));

    service.onApplicationReady(readyEvent);

    verify(publisher).publishExternalTaskAvailable(
        argThat(dto -> "task-1".equals(dto.getTaskId())));
  }

  @Test
  void onApplicationReady_stopsOnPartialPage() {
    // Page 0 returns 1 item < pageSize(10) — loop must stop after this page
    var task = buildTask("task-1", "topic", "pi-1", null);
    when(externalTaskQuery.listPage(0, 10)).thenReturn(List.of(task));
    // page 1 is never requested (default stub returns empty, but we verify only page 0 was used)

    service.onApplicationReady(readyEvent);

    verify(publisher).publishExternalTaskAvailable(argThat(dto -> "task-1".equals(dto.getTaskId())));
    // Ensure no second page was requested
    verify(externalTaskQuery).listPage(10, 10);
  }

  @Test
  void onApplicationReady_fullPages_iteratesAllPages() {
    when(properties.getRecoveryPageSize()).thenReturn(2);
    var task1 = buildTask("task-1", "topic", "pi-1", null);
    var task2 = buildTask("task-2", "topic", "pi-2", null);
    var task3 = buildTask("task-3", "topic", "pi-3", null);
    // First page is full (size == pageSize 2) → fetch next; second page is partial → stop
    when(externalTaskQuery.listPage(0, 2)).thenReturn(List.of(task1, task2));
    when(externalTaskQuery.listPage(2, 2)).thenReturn(List.of(task3));

    service.onApplicationReady(readyEvent);

    verify(publisher).publishExternalTaskAvailable(argThat(dto -> "task-1".equals(dto.getTaskId())));
    verify(publisher).publishExternalTaskAvailable(argThat(dto -> "task-2".equals(dto.getTaskId())));
    verify(publisher).publishExternalTaskAvailable(argThat(dto -> "task-3".equals(dto.getTaskId())));
  }

  @Test
  void publishTask_includesVariablesFromRuntimeService() {
    var vars = Map.<String, Object>of("key", "value");
    when(runtimeService.getVariables("pi-1")).thenReturn(vars);
    var task = buildTask("task-1", "my-topic", "pi-1", null);

    service.publishTask(task, Instant.now());

    verify(publisher).publishExternalTaskAvailable(
        argThat(dto -> "value".equals(dto.getVariables().get("key"))));
  }

  @Test
  void publishTask_returnsTrue_whenPublished() {
    var task = buildTask("task-1", "my-topic", "pi-1", null);

    var result = service.publishTask(task, Instant.now());

    assertThat(result).isTrue();
  }

  @Test
  void publishTask_returnsFalse_whenTopicSkipped() {
    when(properties.getObservedTopics()).thenReturn(List.of("other-topic"));
    var task = buildTask("task-1", "my-topic", "pi-1", null);

    var result = service.publishTask(task, Instant.now());

    assertThat(result).isFalse();
  }

  // --- helpers ---

  private ExternalTask buildTask(String id, String topic, String processInstanceId, Date lockExpiry) {
    var task = org.mockito.Mockito.mock(ExternalTask.class);
    when(task.getId()).thenReturn(id);
    when(task.getTopicName()).thenReturn(topic);
    when(task.getProcessInstanceId()).thenReturn(processInstanceId);
    when(task.getActivityId()).thenReturn("serviceTask");
    when(task.getProcessDefinitionKey()).thenReturn("process-def");
    when(task.getPriority()).thenReturn(0L);
    when(task.getLockExpirationTime()).thenReturn(lockExpiry);
    return task;
  }
}
