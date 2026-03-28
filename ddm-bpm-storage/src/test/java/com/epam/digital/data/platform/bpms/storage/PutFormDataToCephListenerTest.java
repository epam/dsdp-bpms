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
import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.model.bpmn.Query;
import org.camunda.bpm.model.bpmn.instance.ExtensionElements;
import org.camunda.bpm.model.bpmn.instance.UserTask;
import org.camunda.bpm.model.bpmn.instance.camunda.CamundaProperties;
import org.camunda.bpm.model.bpmn.instance.camunda.CamundaProperty;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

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
  private NamedVariableAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateVariable;
  @Mock
  private NamedVariableReadAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateReadAccessor;

  @Captor
  private ArgumentCaptor<ApplicationStepInfo> argumentCaptor;

  @BeforeEach
  void setUp() {
    when(delegateTask.getExecution()).thenReturn(executionEntity);

    when(userTaskInputFormDataPrepopulateVariable.from(executionEntity)).thenReturn(
        userTaskInputFormDataPrepopulateReadAccessor);
    ReflectionTestUtils.setField(putFormDataToStorageTaskListener,
        "userTaskInputFormDataPrepopulateVariable", userTaskInputFormDataPrepopulateVariable);

    when(applicationContextService.steps()).thenReturn(stepService);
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

    verify(stepService).put(eq(processInstanceId), eq(taskId), argumentCaptor.capture());
    var step = argumentCaptor.getValue();

    assertThat(step.type()).isEqualTo(ApplicationStepInfo.StepType.SIGNATURE_UPLOAD);
    assertThat(step.form().getData()).isNull();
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
