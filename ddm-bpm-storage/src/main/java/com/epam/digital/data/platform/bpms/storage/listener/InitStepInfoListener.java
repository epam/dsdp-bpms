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

import com.epam.digital.data.platform.dataaccessor.sysvar.StartFormCephKeyVariable;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.springframework.stereotype.Component;

/**
 * Execution listener that propagates step information from the start form to the current start activity.
 * <p>
 * This listener is used to copy {@link com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo}
 * from the start form context (identified by {@code start_form_ceph_key}) to the current process
 * instance context, associating it with the current activity ID.
 * <p>
 * The listener only executes if the {@code start_form_ceph_key} variable is present in the execution context.
 *
 * @see ExecutionListener
 * @see ApplicationContextService
 * @see StartFormCephKeyVariable
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitStepInfoListener implements ExecutionListener {

  private final StartFormCephKeyVariable startFormCephKeyVariable;
  private final ApplicationContextService applicationContextService;

  /**
   * Propagates step information from start form to the current activity.
   * <p>
   * Retrieves the step info from the start form storage using {@code start_form_ceph_key} and
   * the current activity ID, then stores it under the process instance ID and current activity ID.
   *
   * @param execution the current execution context
   */
  @Override
  public void notify(DelegateExecution execution) {
    var startFormCephKeyOptional = startFormCephKeyVariable.from(execution).getOptional();

    if (startFormCephKeyOptional.isEmpty()) {
      log.trace("Start form ceph key not found in execution {}. Skipping step info initialization.",
          execution.getCurrentActivityId());
      return;
    }

    var startFormCephKey = startFormCephKeyOptional.get();
    var processDefinitionKey = ((ExecutionEntity) execution).getProcessDefinitionKey();
    var activityId = execution.getCurrentActivityId();
    var processInstanceId = execution.getProcessInstanceId();

    log.debug("Initializing step info for activity '{}' in process instance '{}' from start form key '{}'",
        activityId, processInstanceId, startFormCephKey);

    var initStepInfo = applicationContextService.steps().get(startFormCephKey, processDefinitionKey);

    if (initStepInfo.isEmpty()) {
      log.warn("No step info found for start form key '{}' and activity '{}'. " +
              "Cannot initialize step info for process instance '{}'",
          startFormCephKey, activityId, processInstanceId);
      return;
    }

    applicationContextService.steps().put(processInstanceId, activityId, initStepInfo.get());

    log.debug("Successfully initialized step info for activity '{}' in process instance '{}'",
        activityId, processInstanceId);
  }
}