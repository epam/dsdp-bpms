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

package com.epam.digital.data.platform.el.juel;

import com.epam.digital.data.platform.bpms.spi.api.juel.AbstractApplicationContextAwareJuelFunction;
import com.epam.digital.data.platform.dataaccessor.sysvar.StartFormCephKeyVariable;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.apache.commons.lang3.StringUtils;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;

import java.util.Optional;

public abstract class AbstractSubmissionJuelFunction extends
    AbstractApplicationContextAwareJuelFunction {

  /**
   * Inherited constructor of AbstractSubmissionJuelFunction
   */
  protected AbstractSubmissionJuelFunction(String juelFunctionName, Class<?>... paramTypes) {
    super(juelFunctionName, paramTypes);
  }

  protected static Optional<ApplicationStepInfo> getFormDataFromStorage(String bpmnElementId,
                                                                        ExecutionEntity execution) {
    var startEventId = execution.getProcessDefinition().getInitial().getId();
    ApplicationContextService contextService = getBean(ApplicationContextService.class);
    if (bpmnElementId.equals(startEventId)) {
      var applicationId = getStartFormStorageKey();
      if (StringUtils.isBlank(applicationId)) {
        return Optional.empty();
      }
      var key = execution.getProcessDefinition().getKey();
      return contextService.steps().get(applicationId, key);
    } else {
      var applicationId = execution.getRootProcessInstanceId();
      return contextService.steps().get(applicationId, bpmnElementId);
    }
  }

  private static String getStartFormStorageKey() {
    final var execution = getExecution();
    final var startFormCephKeyVariable = getBean(StartFormCephKeyVariable.class);
    return startFormCephKeyVariable.from(execution).get();
  }
}
