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
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.impl.PriorityProvider;
import org.camunda.bpm.engine.impl.bpmn.behavior.ExternalTaskActivityBehavior;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.camunda.bpm.engine.impl.cfg.TransactionContext;
import org.camunda.bpm.engine.impl.cfg.TransactionListener;
import org.camunda.bpm.engine.impl.cfg.TransactionState;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.core.variable.mapping.value.ParameterValueProvider;
import org.camunda.bpm.engine.impl.interceptor.CommandContext;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionManager;
import org.camunda.bpm.engine.impl.persistence.entity.ExternalTaskManager;
import org.camunda.bpm.engine.impl.persistence.entity.HistoricExternalTaskLogManager;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Slf4j
@ExtendWith(MockitoExtension.class)
class RabbitMqExternalTaskActivityBehaviorTest {

  static final String TOPIC_NAME = "topicName";

  RabbitMqExternalTaskActivityBehavior behavior;
  @Mock
  ParameterValueProvider topicName;
  @Mock
  ParameterValueProvider paramValueProvider;
  @Mock
  ExternalTaskRabbitPublisher publisher;
  @Mock
  ExternalTaskRabbitProperties properties;

  @Mock
  ExecutionEntity execution;

  @Captor
  ArgumentCaptor<TransactionListener> listenerCaptor;
  @Captor
  ArgumentCaptor<ExternalTaskMessage> externalTaskMessageCaptor;

  @BeforeEach
  void setUp() {
    behavior = new RabbitMqExternalTaskActivityBehavior(topicName, paramValueProvider, publisher, properties);

    var processEngineConfiguration = mock(ProcessEngineConfigurationImpl.class);
    Context.setProcessEngineConfiguration(processEngineConfiguration);

    var commandContext = mock(CommandContext.class);
    Context.setCommandContext(commandContext);

    var transactionContext = mock(TransactionContext.class);
    doReturn(transactionContext).when(commandContext).getTransactionContext();
  }

  @AfterEach
  void tearDown() {
    Context.removeProcessEngineConfiguration();
  }

  @ParameterizedTest
  @MethodSource("validAvailableTopics")
  void shouldPublishExternalTaskToRabbitMq(List<String> observedTopics) throws Exception {
    var processEngineConfiguration = Context.getProcessEngineConfiguration();

    PriorityProvider<ExternalTaskActivityBehavior> priorityProvider = mock(PriorityProvider.class);
    doReturn(priorityProvider).when(processEngineConfiguration).getExternalTaskPriorityProvider();

    doReturn(0L).when(priorityProvider).determinePriority(execution, behavior, null);

    var externalTaskManager = mock(ExternalTaskManager.class);
    var commandContext = Context.getCommandContext();
    doReturn(externalTaskManager).when(commandContext).getExternalTaskManager();

    var processDefinitionEntity = mock(ProcessDefinitionEntity.class);
    doReturn(processDefinitionEntity).when(execution).getProcessDefinition();

    var executionManager = mock(ExecutionManager.class);
    doReturn(executionManager).when(commandContext).getExecutionManager();
    doReturn(execution).when(executionManager).findExecutionById("someId");
    doReturn("someId").when(execution).getId();

    var historicExternalTaskLogManager = mock(HistoricExternalTaskLogManager.class);
    doReturn(historicExternalTaskLogManager).when(commandContext).getHistoricExternalTaskLogManager();

    doReturn(observedTopics).when(properties).getObservedTopics();
    doReturn(TOPIC_NAME).when(topicName).getValue(any());

    doReturn("someProcessInstanceId").when(execution).getProcessInstanceId();

    behavior.execute(execution);

    var transactionContext = Context.getCommandContext().getTransactionContext();
    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED), listenerCaptor.capture());

    var listener = listenerCaptor.getValue();
    listener.execute(Context.getCommandContext());

    verify(publisher).publishExternalTaskAvailable(externalTaskMessageCaptor.capture());

    var externalTaskMessage = externalTaskMessageCaptor.getValue();
    assertThat(externalTaskMessage)
        .hasFieldOrProperty("taskId")
        .hasFieldOrPropertyWithValue("processInstanceId", "someProcessInstanceId");
  }

  @Test
  void shouldNotPublishExternalTaskToRabbitMq() throws Exception {
    doReturn(List.of("topic1")).when(properties).getObservedTopics();
    doReturn("otherTopic").when(topicName).getValue(any());

    behavior.execute(execution);

    var transactionContext = Context.getCommandContext().getTransactionContext();
    verify(transactionContext, never()).addTransactionListener(any(), any());
  }

  private static List<List<String>> validAvailableTopics() {
    return List.of(
        List.of(),
        List.of(TOPIC_NAME),
        List.of("topic1", TOPIC_NAME)
    );
  }
}
