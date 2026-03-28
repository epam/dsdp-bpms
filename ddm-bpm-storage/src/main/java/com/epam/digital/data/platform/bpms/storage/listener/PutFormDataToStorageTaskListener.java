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

package com.epam.digital.data.platform.bpms.storage.listener;

import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.model.bpmn.instance.camunda.CamundaProperties;
import org.camunda.spin.json.SpinJsonNode;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * The class represents an implementation of {@link TaskListener} listener that is used to save
 * {@code userTaskInputFormDataPrepopulate} user task input parameter to ceph.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PutFormDataToStorageTaskListener implements TaskListener {

  private static final String SIGN_PROPERTY = "eSign";

  private static final MapTypeReference FORM_DATA_TYPE = new MapTypeReference();

  private final ApplicationContextService applicationContextService;
  private final ObjectMapper objectMapper;

  @SystemVariable(name = "userTaskInputFormDataPrepopulate", isTransient = true)
  private NamedVariableAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateVariable;

  @Override
  public void notify(DelegateTask delegateTask) {
    var formDataPrepopulate =
        userTaskInputFormDataPrepopulateVariable.from(delegateTask.getExecution()).getOptional();

    var taskDefinitionKey = delegateTask.getTaskDefinitionKey();
    var processInstanceId = ((ExecutionEntity) delegateTask.getExecution()).getRootProcessInstanceId();

    var taskId = delegateTask.getId();
    var stepType = getStepType(delegateTask);

    var data = formDataPrepopulate.map(f -> objectMapper.convertValue(f.unwrap(), FORM_DATA_TYPE))
        .orElseGet(() -> getExistingFormData(processInstanceId, taskDefinitionKey));
    var form = ApplicationStepInfo.Form.builder()
        .key(delegateTask.getBpmnModelElementInstance().getCamundaFormKey()).data(data).build();
    var step = new ApplicationStepInfo(taskId, stepType, ApplicationStepInfo.Status.PENDING, form, null);

    log.debug("""
            Putting form-submission step to storage.
            Step-id - {}
            Process-definition-id - {}
            Application-id - {}""",
        taskDefinitionKey, delegateTask.getProcessDefinitionId(), processInstanceId);

    applicationContextService.steps().put(processInstanceId, taskDefinitionKey, step);
  }

  private Map<String, Object> getExistingFormData(
      String processInstanceId, String taskDefinitionKey) {
    return applicationContextService.steps()
        .<ApplicationStepInfo>get(processInstanceId, taskDefinitionKey)
        .map(ApplicationStepInfo::form)
        .map(ApplicationStepInfo.Form::getData)
        .orElse(null);
  }

  private static ApplicationStepInfo.StepType getStepType(DelegateTask delegateTask) {
    var extensionElements = delegateTask.getBpmnModelElementInstance().getExtensionElements();
    if (extensionElements == null) {
      return ApplicationStepInfo.StepType.FORM_SUBMISSION;
    }
    var isSignTask = extensionElements
        .getElementsQuery().filterByType(CamundaProperties.class).list()
        .stream()
        .flatMap(e -> e.getCamundaProperties().stream())
        .filter(camundaProperty -> SIGN_PROPERTY.equals(camundaProperty.getCamundaName()))
        .anyMatch(camundaProperty -> Boolean.TRUE.toString().equals(camundaProperty.getCamundaValue()));

    return isSignTask ? ApplicationStepInfo.StepType.SIGNATURE_UPLOAD :
        ApplicationStepInfo.StepType.FORM_SUBMISSION;
  }

  private static class MapTypeReference extends TypeReference<Map<String, Object>> {

  }
}
