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

package com.epam.digital.data.platform.bpms.storage.schedule;

import com.epam.digital.data.platform.storage.file.service.DistributedLockService;
import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.camunda.bpm.engine.history.HistoricProcessInstanceQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BPDeleteSchedulerTest {

  @InjectMocks
  private BPDeleteScheduler bpDeleteScheduler;

  @Mock
  private HistoryService historyService;

  @Mock
  private RuntimeService runtimeService;

  @Mock
  private DistributedLockService distributedLockService;

  @Mock
  private HistoricProcessInstanceQuery query;

  @Captor
  private ArgumentCaptor<Date> dateCaptor;


  @BeforeEach
  void setUp() {
    ReflectionTestUtils.setField(bpDeleteScheduler, "ttl", Duration.ofDays(30));
    ReflectionTestUtils.setField(bpDeleteScheduler, "batchSize", 100);
    // Mock distributed lock service to always acquire the lock
    when(distributedLockService.tryAcquireLock(anyString())).thenReturn(true);
  }


  @Test
  void shouldNotRunCleanupWhenLockCannotBeAcquired() {
    // Given - another instance already has the lock
    when(distributedLockService.tryAcquireLock("business-process-cleaner-job")).thenReturn(false);

    // When
    bpDeleteScheduler.cleanup();

    // Verify - cleanup should not run at all
    verify(distributedLockService).tryAcquireLock("business-process-cleaner-job");
    verify(historyService, never()).createHistoricProcessInstanceQuery();
    verify(runtimeService, never()).deleteProcessInstancesAsync(anyList(), any(), anyString(), eq(false), eq(false));
  }

  @Test
  void shouldDeleteOldProcessInstancesInSingleBatch() {
    // Given
    var process1 = mockHistoricProcessInstance("process-1");
    var process2 = mockHistoricProcessInstance("process-2");
    var process3 = mockHistoricProcessInstance("process-3");
    List<HistoricProcessInstance> oldProcesses = List.of(process1, process2, process3);

    when(historyService.createHistoricProcessInstanceQuery()).thenReturn(query);
    when(query.rootProcessInstances()).thenReturn(query);
    when(query.unfinished()).thenReturn(query);
    when(query.startedBefore(any(Date.class))).thenReturn(query);
    when(query.listPage(0, 100)).thenReturn(oldProcesses).thenReturn(Collections.emptyList());

    // When
    bpDeleteScheduler.cleanup();

    // Verify - individual synchronous deletions
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-1"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-2"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-3"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
  }

  @Test
  void shouldDeleteOldProcessInstancesInMultipleBatches() {
    // Given - tests deletion across multiple batches
    var process1 = mockHistoricProcessInstance("process-1");
    var process2 = mockHistoricProcessInstance("process-2");
    var process3 = mockHistoricProcessInstance("process-3");
    var process4 = mockHistoricProcessInstance("process-4");

    List<HistoricProcessInstance> firstBatch = List.of(process1, process2);
    List<HistoricProcessInstance> secondBatch = List.of(process3, process4);

    when(historyService.createHistoricProcessInstanceQuery()).thenReturn(query);
    when(query.rootProcessInstances()).thenReturn(query);
    when(query.unfinished()).thenReturn(query);
    when(query.startedBefore(any(Date.class))).thenReturn(query);
    when(query.listPage(0, 100))
        .thenReturn(firstBatch)
        .thenReturn(secondBatch)
        .thenReturn(Collections.emptyList());

    // When
    bpDeleteScheduler.cleanup();

    // Verify - individual deletions for all processes
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-1"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-2"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-3"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
    verify(runtimeService, times(1)).deleteProcessInstance(
        eq("process-4"),
        eq("Terminating outdated processes"),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
  }

  @Test
  void shouldNotDeleteAnythingWhenNoOldProcessesFound() {
    // Given
    when(historyService.createHistoricProcessInstanceQuery()).thenReturn(query);
    when(query.rootProcessInstances()).thenReturn(query);
    when(query.unfinished()).thenReturn(query);
    when(query.startedBefore(any(Date.class))).thenReturn(query);
    when(query.listPage(0, 100)).thenReturn(Collections.emptyList());

    // When
    bpDeleteScheduler.cleanup();

    // Verify
    verify(runtimeService, never()).deleteProcessInstance(
        anyString(),
        anyString(),
        eq(false),
        eq(false),
        eq(true),
        eq(false)
    );
  }

  @Test
  void shouldUseCorrectThresholdDate() {
    // Given
    ReflectionTestUtils.setField(bpDeleteScheduler, "ttl", Duration.ofDays(45));

    when(historyService.createHistoricProcessInstanceQuery()).thenReturn(query);
    when(query.rootProcessInstances()).thenReturn(query);
    when(query.unfinished()).thenReturn(query);
    when(query.startedBefore(any(Date.class))).thenReturn(query);
    when(query.listPage(0, 100)).thenReturn(Collections.emptyList());

    // When
    bpDeleteScheduler.cleanup();

    // Verify
    verify(query).startedBefore(dateCaptor.capture());
    Date threshold = dateCaptor.getValue();

    // Threshold should be approximately 45 days ago
    long now = System.currentTimeMillis();
    long expectedThreshold = now - (45L * 24 * 60 * 60 * 1000);
    long actualThreshold = threshold.getTime();

    // Allow 1 second tolerance
    assertThat(actualThreshold).isBetween(expectedThreshold - 1000, expectedThreshold + 1000);
  }



  private HistoricProcessInstance mockHistoricProcessInstance(String id) {
    HistoricProcessInstance instance = mock(HistoricProcessInstance.class);
    when(instance.getId()).thenReturn(id);
    return instance;
  }
}
