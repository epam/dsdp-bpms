/*
 * Copyright 2021-2026 EPAM Systems.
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
import com.epam.digital.data.platform.dataaccessor.sysvar.StartMessagePayloadStorageKeyVariable;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagePayloadCleanerEndEventListenerTest {

  private static final String PROCESS_INSTANCE_ID = "processInstanceId";
  private static final String PROCESS_DEFINITION_ID = "processDefinitionId";
  private static final String PROCESS_DEFINITION_KEY = "processDefinitionKey";
  private static final String STORAGE_KEY = "storageKey123";

  @Mock
  private MessagePayloadStorageService messagePayloadStorageService;
  @Mock
  private StartMessagePayloadStorageKeyVariable startMessagePayloadStorageKeyVariable;
  @Mock
  private NamedVariableReadAccessor<String> namedVariableReadAccessor;
  @Mock
  private ExecutionEntity executionEntity;

  private MessagePayloadCleanerEndEventListener listener;

  @BeforeEach
  void setUp() {
    TaskExecutor taskExecutor = new SyncTaskExecutor();
    listener = new MessagePayloadCleanerEndEventListener(
        messagePayloadStorageService,
        startMessagePayloadStorageKeyVariable,
        taskExecutor
    );

    when(executionEntity.getProcessInstanceId()).thenReturn(PROCESS_INSTANCE_ID);
    when(executionEntity.getProcessDefinitionId()).thenReturn(PROCESS_DEFINITION_ID);
    when(executionEntity.getProcessDefinitionKey()).thenReturn(PROCESS_DEFINITION_KEY);
  }

  @Test
  void shouldDeleteMessagePayloadWhenStorageKeyIsPresent() {
    // given
    when(startMessagePayloadStorageKeyVariable.from(executionEntity))
        .thenReturn(namedVariableReadAccessor);
    when(namedVariableReadAccessor.get()).thenReturn(STORAGE_KEY);

    // when
    listener.notify(executionEntity);

    // then
    verify(startMessagePayloadStorageKeyVariable).from(executionEntity);
    verify(messagePayloadStorageService).deleteMessagePayload(PROCESS_DEFINITION_KEY, STORAGE_KEY);
  }

  @Test
  void shouldNotDeleteMessagePayloadWhenStorageKeyIsNull() {
    // given
    when(startMessagePayloadStorageKeyVariable.from(executionEntity))
        .thenReturn(namedVariableReadAccessor);
    when(namedVariableReadAccessor.get()).thenReturn(null);

    // when
    listener.notify(executionEntity);

    // then
    verify(startMessagePayloadStorageKeyVariable).from(executionEntity);
    verify(messagePayloadStorageService, never()).deleteMessagePayload(any(), any());
  }

  @Test
  void shouldHandleExceptionWhenDeletingMessagePayloadFails() {
    // given
    when(startMessagePayloadStorageKeyVariable.from(executionEntity))
        .thenReturn(namedVariableReadAccessor);
    when(namedVariableReadAccessor.get()).thenReturn(STORAGE_KEY);
    doThrow(new RuntimeException("Storage service error"))
        .when(messagePayloadStorageService)
        .deleteMessagePayload(PROCESS_DEFINITION_KEY, STORAGE_KEY);

    // when
    listener.notify(executionEntity);

    // then
    verify(startMessagePayloadStorageKeyVariable).from(executionEntity);
    verify(messagePayloadStorageService).deleteMessagePayload(PROCESS_DEFINITION_KEY, STORAGE_KEY);
    // Exception should be caught and logged, not propagated
  }

  @Test
  void shouldGetProcessDefinitionIdAndInstanceIdForLogging() {
    // given
    when(startMessagePayloadStorageKeyVariable.from(executionEntity))
        .thenReturn(namedVariableReadAccessor);
    when(namedVariableReadAccessor.get()).thenReturn(STORAGE_KEY);

    // when
    listener.notify(executionEntity);

    // then
    verify(executionEntity).getProcessInstanceId();
    verify(executionEntity).getProcessDefinitionId();
    verify(executionEntity).getProcessDefinitionKey();
  }
}
