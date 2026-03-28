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

package com.epam.digital.data.platform.bpms.storage.listener;

import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import com.epam.digital.data.platform.dataaccessor.sysvar.StartFormCephKeyVariable;
import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link InitStepInfoListener}.
 */
@ExtendWith(MockitoExtension.class)
class InitStepInfoListenerTest {

  private static final String START_FORM_CEPH_KEY = "start-form-key-123";
  private static final String PROCESS_DEFINITION_KEY = "process-definition-key";
  private static final String ACTIVITY_ID = "Activity_StartEvent";
  private static final String PROCESS_INSTANCE_ID = "process-instance-456";

  @InjectMocks
  private InitStepInfoListener listener;

  @Mock
  private StartFormCephKeyVariable startFormCephKeyVariable;

  @Mock
  private ApplicationContextService applicationContextService;

  @Mock
  private ApplicationContextService.Service stepsService;

  @Mock
  private ExecutionEntity execution;

  @Mock
  private NamedVariableReadAccessor<String> startFormCephKeyAccessor;

  @Mock
  private ApplicationStepInfo stepInfo;

  @BeforeEach
  void setUp() {
    lenient().when(applicationContextService.steps()).thenReturn(stepsService);
    when(startFormCephKeyVariable.from(execution)).thenReturn(startFormCephKeyAccessor);
    lenient().when(execution.getProcessDefinitionKey()).thenReturn(PROCESS_DEFINITION_KEY);
    when(execution.getCurrentActivityId()).thenReturn(ACTIVITY_ID);
    lenient().when(execution.getProcessInstanceId()).thenReturn(PROCESS_INSTANCE_ID);
  }

  @Test
  void notify_shouldCopyStepInfo_whenStartFormCephKeyPresent() {
    // Given
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.of(START_FORM_CEPH_KEY));
    when(stepsService.get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY)).thenReturn(Optional.of(stepInfo));

    // When
    listener.notify(execution);

    // Then
    verify(stepsService).get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY);
    verify(stepsService).put(PROCESS_INSTANCE_ID, ACTIVITY_ID, stepInfo);
  }

  @Test
  void notify_shouldNotCopyStepInfo_whenStartFormCephKeyAbsent() {
    // Given
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.empty());

    // When
    listener.notify(execution);

    // Then
    verify(stepsService, never()).get(any(), any());
    verify(stepsService, never()).put(any(), any(), any());
  }

  @Test
  void notify_shouldNotCopyStepInfo_whenStepInfoNotFound() {
    // Given
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.of(START_FORM_CEPH_KEY));
    when(stepsService.get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY)).thenReturn(Optional.empty());

    // When
    listener.notify(execution);

    // Then
    verify(stepsService).get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY);
    verify(stepsService, never()).put(any(), any(), any());
  }

  @Test
  void notify_shouldUseCorrectActivityIdAndProcessInstanceId() {
    // Given
    String customActivityId = "Activity_CustomTask";
    String customProcessDefinitionKey = "custom-process-definition-key";
    String customProcessInstanceId = "process-999";

    when(execution.getCurrentActivityId()).thenReturn(customActivityId);
    when(execution.getProcessDefinitionKey()).thenReturn(customProcessDefinitionKey);
    when(execution.getProcessInstanceId()).thenReturn(customProcessInstanceId);
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.of(START_FORM_CEPH_KEY));
    when(stepsService.get(START_FORM_CEPH_KEY, customProcessDefinitionKey)).thenReturn(Optional.of(stepInfo));

    // When
    listener.notify(execution);

    // Then
    verify(stepsService).get(START_FORM_CEPH_KEY, customProcessDefinitionKey);
    verify(stepsService).put(customProcessInstanceId, customActivityId, stepInfo);
  }

  @Test
  void notify_shouldRetrieveStepInfoFromCorrectSource() {
    // Given
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.of(START_FORM_CEPH_KEY));
    when(stepsService.get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY)).thenReturn(Optional.of(stepInfo));

    // When
    listener.notify(execution);

    // Then
    verify(stepsService).get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY);
  }

  @Test
  void notify_shouldStoreStepInfoToCorrectDestination() {
    // Given
    when(startFormCephKeyAccessor.getOptional()).thenReturn(Optional.of(START_FORM_CEPH_KEY));
    when(stepsService.get(START_FORM_CEPH_KEY, PROCESS_DEFINITION_KEY)).thenReturn(Optional.of(stepInfo));

    // When
    listener.notify(execution);

    // Then
    verify(stepsService).put(PROCESS_INSTANCE_ID, ACTIVITY_ID, stepInfo);
  }
}
