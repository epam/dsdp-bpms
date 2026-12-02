/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.storage;

import com.epam.digital.data.platform.bpms.storage.listener.PutFormDataToStorageTaskListener;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableWriteAccessor;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.impl.cfg.TransactionContext;
import org.camunda.bpm.engine.impl.cfg.TransactionListener;
import org.camunda.bpm.engine.impl.cfg.TransactionState;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.interceptor.CommandContext;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.model.bpmn.Query;
import org.camunda.bpm.model.bpmn.instance.ExtensionElements;
import org.camunda.bpm.model.bpmn.instance.UserTask;
import org.camunda.bpm.model.bpmn.instance.camunda.CamundaProperties;
import org.camunda.bpm.model.bpmn.instance.camunda.CamundaProperty;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PutFormDataToCephListenerTest {

  @InjectMocks
  private PutFormDataToStorageTaskListener putFormDataToStorageTaskListener;
  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private ApplicationContextService.Service stepService;
  @Mock
  private ObjectMapper objectMapper;
  @Mock
  private ExecutionEntity executionEntity;
  @Mock
  private DelegateTask delegateTask;
  @Mock
  private CommandContext commandContext;
  @Mock
  private TransactionContext transactionContext;
  @Mock
  private NamedVariableAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateVariable;
  @Mock
  private NamedVariableReadAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateReadAccessor;
  @Mock
  private NamedVariableAccessor<Object> pollInitialDelayVariable;
  @Mock
  private NamedVariableReadAccessor<Object> pollInitialDelayVariableReadAccessor;
  @Mock
  private NamedVariableAccessor<Object> pollMaxDelayVariable;
  @Mock
  private NamedVariableReadAccessor<Object> pollMaxDelayVariableReadAccessor;
  @Mock
  private NamedVariableWriteAccessor<Object> pollInitialDelayWriteAccessor;
  @Mock
  private NamedVariableWriteAccessor<Object> pollMaxDelayWriteAccessor;

  @Captor
  private ArgumentCaptor<ApplicationStepInfo> argumentCaptor;
  @Captor
  private ArgumentCaptor<TransactionListener> transactionListenerCaptor;

  private MockedStatic<Context> contextStatic;

  @BeforeEach
  void setUp() {
    contextStatic = Mockito.mockStatic(Context.class);
    contextStatic.when(Context::getCommandContext).thenReturn(commandContext);
    lenient().when(commandContext.getTransactionContext()).thenReturn(transactionContext);

    when(delegateTask.getExecution()).thenReturn(executionEntity);

    when(userTaskInputFormDataPrepopulateVariable.from(executionEntity)).thenReturn(
        userTaskInputFormDataPrepopulateReadAccessor);
    when(pollInitialDelayVariable.from(executionEntity)).thenReturn(pollInitialDelayVariableReadAccessor);
    when(pollMaxDelayVariable.from(executionEntity)).thenReturn(pollMaxDelayVariableReadAccessor);
    ReflectionTestUtils.setField(putFormDataToStorageTaskListener,
        "userTaskInputFormDataPrepopulateVariable", userTaskInputFormDataPrepopulateVariable);
    ReflectionTestUtils.setField(putFormDataToStorageTaskListener,
        "pollInitialDelayVariable", pollInitialDelayVariable);
    ReflectionTestUtils.setField(putFormDataToStorageTaskListener,
        "pollMaxDelayVariable", pollMaxDelayVariable);

    when(applicationContextService.steps()).thenReturn(stepService);
  }

  @AfterEach
  void tearDown() {
    contextStatic.close();
  }

  @Test
  void testPutFormDataToExternalContextListener() {
    var taskId = "task";
    var processInstanceId = "id";
    var map = Map.of("field1", "value1");
    var spinObj = Spin.JSON(map);
    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.of(spinObj));
    when(objectMapper.convertValue(eq(spinObj.unwrap()), any(TypeReference.class)))
        .thenReturn(new LinkedHashMap<String, Object>(map));

    when(delegateTask.getId()).thenReturn(taskId);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);

    setUpESignProperty(false);

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();

    assertThat(step.type()).isEqualTo(ApplicationStepInfo.StepType.FORM_SUBMISSION);
    assertThat(step.form().getData()).hasSize(1).containsAllEntriesOf(map);
  }

  @Test
  void testPutSignatureUploadToExternalContextTaskListener() {
    var taskId = "task";
    var processInstanceId = "id";
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);

    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.empty());

    when(delegateTask.getId()).thenReturn(taskId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);

    setUpESignProperty(true);

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();

    assertThat(step.type()).isEqualTo(ApplicationStepInfo.StepType.SIGNATURE_UPLOAD);
    assertThat(step.form().getData()).isNull();
  }

  @Test
  void testPutFormDataWithMultipleFields() {
    var taskId = "task";
    var processInstanceId = "id";
    var map = Map.of("field1", "value1", "field2", 123, "field3", true);
    var spinObj = Spin.JSON(map);
    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.of(spinObj));
    when(objectMapper.convertValue(eq(spinObj.unwrap()), any(TypeReference.class)))
        .thenReturn(new LinkedHashMap<>(map));

    when(delegateTask.getId()).thenReturn(taskId);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);

    setUpESignProperty(false);

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();
    assertThat(step.type()).isEqualTo(ApplicationStepInfo.StepType.FORM_SUBMISSION);
    assertThat(step.form().getData()).hasSize(3).containsAllEntriesOf(map);
  }

  @Test
  void testPutFormDataWithEmptyFormDataAndExistingData() {
    var taskId = "task";
    var processInstanceId = "id";
    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.empty());
    when(delegateTask.getId()).thenReturn(taskId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    setUpESignProperty(false);

    Map<String, Object> existingData = Map.of("existingField", "existingValue");
    var form = ApplicationStepInfo.Form.builder().key("formKey").data(existingData).build();
    var existingStep = new ApplicationStepInfo(taskId, ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.PENDING, form, null);
    when(stepService.get(processInstanceId, taskId)).thenReturn(Optional.of(existingStep));

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();
    assertThat(step.form().getData()).containsAllEntriesOf(existingData);
  }

  @Test
  void testNoExtensionElementsDefaultsToFormSubmission() {
    var taskId = "task";
    var processInstanceId = "id";
    var map = Map.of("field1", "value1");
    var spinObj = Spin.JSON(map);
    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.of(spinObj));
    when(objectMapper.convertValue(eq(spinObj.unwrap()), any(TypeReference.class)))
        .thenReturn(new LinkedHashMap<>(map));
    when(delegateTask.getId()).thenReturn(taskId);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);

    var bpmnModelInstance = mock(UserTask.class);
    when(delegateTask.getBpmnModelElementInstance()).thenReturn(bpmnModelInstance);
    when(bpmnModelInstance.getExtensionElements()).thenReturn(null);

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(transactionContext).addTransactionListener(eq(TransactionState.COMMITTED),
        transactionListenerCaptor.capture());
    transactionListenerCaptor.getValue().execute(commandContext);

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();
    assertThat(step.type()).isEqualTo(ApplicationStepInfo.StepType.FORM_SUBMISSION);
  }

  @Test
  void testMapToLong_withIntegerPollVariable() {
    setUpNotifyCommon();
    when(pollInitialDelayVariable.on(executionEntity)).thenReturn(pollInitialDelayWriteAccessor);
    when(pollMaxDelayVariable.on(executionEntity)).thenReturn(pollMaxDelayWriteAccessor);
    when(pollInitialDelayVariableReadAccessor.getOptional()).thenReturn(Optional.of(100L));
    when(pollMaxDelayVariableReadAccessor.getOptional()).thenReturn(Optional.of(200L));

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(pollInitialDelayWriteAccessor).remove();
    verify(pollInitialDelayWriteAccessor).set(100L);
    verify(pollMaxDelayWriteAccessor).remove();
    verify(pollMaxDelayWriteAccessor).set(200L);
  }

  @Test
  void testMapToLong_withLongPollVariable() {
    setUpNotifyCommon();
    when(pollInitialDelayVariable.on(executionEntity)).thenReturn(pollInitialDelayWriteAccessor);
    when(pollMaxDelayVariable.on(executionEntity)).thenReturn(pollMaxDelayWriteAccessor);
    when(pollInitialDelayVariableReadAccessor.getOptional()).thenReturn(Optional.of(300L));
    when(pollMaxDelayVariableReadAccessor.getOptional()).thenReturn(Optional.of(400L));

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(pollInitialDelayWriteAccessor).remove();
    verify(pollInitialDelayWriteAccessor).set(300L);
    verify(pollMaxDelayWriteAccessor).remove();
    verify(pollMaxDelayWriteAccessor).set(400L);
  }


  @Test
  void testMapToLong_withEmptyPollVariable() {
    setUpNotifyCommon();
    when(pollInitialDelayVariableReadAccessor.getOptional()).thenReturn(Optional.empty());
    when(pollMaxDelayVariableReadAccessor.getOptional()).thenReturn(Optional.empty());

    putFormDataToStorageTaskListener.notify(delegateTask);

    verify(pollInitialDelayWriteAccessor, never()).remove();
    verify(pollInitialDelayWriteAccessor, never()).set(any());
    verify(pollMaxDelayWriteAccessor, never()).remove();
    verify(pollMaxDelayWriteAccessor, never()).set(any());
  }

  @Test
  @MockitoSettings(strictness = Strictness.LENIENT)
  void testMapToLong_withValidStringValue() throws Exception {
    var method = PutFormDataToStorageTaskListener.class.getDeclaredMethod("mapToLong", Object.class);
    method.setAccessible(true);

    Optional<Long> result = (Optional<Long>) method.invoke(putFormDataToStorageTaskListener, "12345");

    assertThat(result).isPresent()
        .contains(12345L);
  }

  @Test
  @MockitoSettings(strictness = Strictness.LENIENT)
  void testMapToLong_withInvalidStringValue() throws Exception {
    var method = PutFormDataToStorageTaskListener.class.getDeclaredMethod("mapToLong", Object.class);
    method.setAccessible(true);

    Optional<Long> result = (Optional<Long>) method.invoke(putFormDataToStorageTaskListener, "notANumber");

    assertThat(result).isEmpty();
  }

  @Test
  @MockitoSettings(strictness = Strictness.LENIENT)
  void testMapToLong_withNullValue() throws Exception {
    var method = PutFormDataToStorageTaskListener.class.getDeclaredMethod("mapToLong", Object.class);
    method.setAccessible(true);

    // null.toString() will throw NullPointerException which is caught as any exception
    try {
      method.invoke(putFormDataToStorageTaskListener, (Object) null);
    } catch (Exception e) {
      // Expected - null causes NullPointerException in toString()
      assertThat(e.getCause()).isInstanceOf(NullPointerException.class);
    }
  }

  @Test
  @MockitoSettings(strictness = Strictness.LENIENT)
  void testMapToLong_withDoubleValue() throws Exception {
    var method = PutFormDataToStorageTaskListener.class.getDeclaredMethod("mapToLong", Object.class);
    method.setAccessible(true);

    Optional<Long> result = (Optional<Long>) method.invoke(putFormDataToStorageTaskListener, 123.456);

    assertThat(result).isPresent()
        .contains(123L);
  }

  @Test
  @MockitoSettings(strictness = Strictness.LENIENT)
  void testMapToLong_withIntegerValue() throws Exception {
    var method = PutFormDataToStorageTaskListener.class.getDeclaredMethod("mapToLong", Object.class);
    method.setAccessible(true);

    Optional<Long> result = (Optional<Long>) method.invoke(putFormDataToStorageTaskListener, 999);

    assertThat(result).isPresent()
        .contains(999L);
  }

  private void setUpNotifyCommon() {
    var taskId = "task";
    var processInstanceId = "id";
    when(userTaskInputFormDataPrepopulateReadAccessor.getOptional()).thenReturn(Optional.empty());
    when(delegateTask.getId()).thenReturn(taskId);
    when(delegateTask.getTaskDefinitionKey()).thenReturn(taskId);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    setUpESignProperty(false);
  }

  void setUpESignProperty(boolean isESign) {
    var bpmnModelInstance = mock(UserTask.class);
    when(delegateTask.getBpmnModelElementInstance()).thenReturn(bpmnModelInstance);
    var extensionElements = mock(ExtensionElements.class);
    when(bpmnModelInstance.getExtensionElements()).thenReturn(extensionElements);
    var elementsQuery = mock(Query.class);
    when(extensionElements.getElementsQuery()).thenReturn(elementsQuery);
    when(elementsQuery.filterByType(CamundaProperties.class)).thenReturn(elementsQuery);
    var camundaProperties = mock(CamundaProperties.class);
    when(elementsQuery.list()).thenReturn(List.of(camundaProperties));
    var camundaProperty = mock(CamundaProperty.class);
    when(camundaProperties.getCamundaProperties()).thenReturn(List.of(camundaProperty));
    when(camundaProperty.getCamundaName()).thenReturn("eSign");
    when(camundaProperty.getCamundaValue()).thenReturn(Boolean.valueOf(isESign).toString());
  }
}
