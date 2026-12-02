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

import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.impl.cfg.TransactionListener;
import org.camunda.bpm.engine.impl.cfg.TransactionState;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.interceptor.CommandContext;
import org.camunda.bpm.engine.impl.cfg.TransactionContext;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompleteTaskListenerTest {

  private static final String PROCESS_INSTANCE_ID = "process-instance-123";
  private static final String TASK_DEFINITION_KEY = "task-def-key";

  @InjectMocks
  private CompleteTaskListener listener;

  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private ApplicationContextService.Service stepsService;
  @Mock
  private DelegateTask delegateTask;
  @Mock
  private ExecutionEntity execution;
  @Mock
  private CommandContext commandContext;
  @Mock
  private TransactionContext transactionContext;

  @Captor
  private ArgumentCaptor<TransactionListener> transactionListenerCaptor;
  @Captor
  private ArgumentCaptor<ApplicationStepInfo> stepCaptor;

  private MockedStatic<Context> contextStatic;

  @BeforeEach
  void setUp() {
    contextStatic = Mockito.mockStatic(Context.class);
    contextStatic.when(Context::getCommandContext).thenReturn(commandContext);
    lenient().when(commandContext.getTransactionContext()).thenReturn(transactionContext);

    when(delegateTask.getExecution()).thenReturn(execution);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(TASK_DEFINITION_KEY);
    when(execution.getRootProcessInstanceId()).thenReturn(PROCESS_INSTANCE_ID);
    when(applicationContextService.steps()).thenReturn(stepsService);
  }

  @AfterEach
  void tearDown() {
    contextStatic.close();
  }

  @Test
  void notify_shouldUpdateStepStatusToSuccess_whenStepInfoFound() {
    var existingStep = new ApplicationStepInfo(
        "step-id",
        ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.PENDING,
        ApplicationStepInfo.Form.builder().key("form-key").build(),
        Map.of("key", "value")
    );
    when(stepsService.get(PROCESS_INSTANCE_ID, TASK_DEFINITION_KEY))
        .thenReturn(Optional.of(existingStep));

    listener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepsService).put(eq(PROCESS_INSTANCE_ID), eq(TASK_DEFINITION_KEY), stepCaptor.capture());
    assertThat(stepCaptor.getValue().status()).isEqualTo(ApplicationStepInfo.Status.SUCCESS);
  }

  @Test
  void notify_shouldPreserveAllOtherStepFields_whenUpdatingStatus() {
    var form = ApplicationStepInfo.Form.builder().key("my-form").build();
    var details = Map.<String, Object>of("extra", "data");
    var existingStep = new ApplicationStepInfo(
        "original-id",
        ApplicationStepInfo.StepType.SIGNATURE_UPLOAD,
        ApplicationStepInfo.Status.PENDING,
        form,
        details
    );
    when(stepsService.get(PROCESS_INSTANCE_ID, TASK_DEFINITION_KEY))
        .thenReturn(Optional.of(existingStep));

    listener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepsService).put(eq(PROCESS_INSTANCE_ID), eq(TASK_DEFINITION_KEY), stepCaptor.capture());
    var saved = stepCaptor.getValue();
    assertThat(saved.id()).isEqualTo("original-id");
    assertThat(saved.type()).isEqualTo(ApplicationStepInfo.StepType.SIGNATURE_UPLOAD);
    assertThat(saved.form()).isSameAs(form);
    assertThat(saved.details()).isSameAs(details);
  }

  @Test
  void notify_shouldNotRegisterTransactionListener_whenStepInfoNotFound() {
    when(stepsService.get(PROCESS_INSTANCE_ID, TASK_DEFINITION_KEY))
        .thenReturn(Optional.empty());

    listener.notify(delegateTask);

    verify(transactionContext, never()).addTransactionListener(any(), any());
    verify(stepsService, never()).put(any(), any(), any());
  }

  @Test
  void notify_shouldUseRootProcessInstanceId() {
    var rootProcessInstanceId = "root-process-789";
    when(execution.getRootProcessInstanceId()).thenReturn(rootProcessInstanceId);
    when(stepsService.get(rootProcessInstanceId, TASK_DEFINITION_KEY))
        .thenReturn(Optional.empty());

    listener.notify(delegateTask);

    verify(stepsService).get(rootProcessInstanceId, TASK_DEFINITION_KEY);
  }

  @Test
  void notify_shouldLookUpStepByTaskDefinitionKey() {
    var customTaskKey = "custom-task-key";
    when(delegateTask.getTaskDefinitionKey()).thenReturn(customTaskKey);
    when(stepsService.get(PROCESS_INSTANCE_ID, customTaskKey)).thenReturn(Optional.empty());

    listener.notify(delegateTask);

    verify(stepsService).get(PROCESS_INSTANCE_ID, customTaskKey);
  }
}
