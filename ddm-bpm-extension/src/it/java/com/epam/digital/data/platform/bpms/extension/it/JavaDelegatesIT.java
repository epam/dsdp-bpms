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

package com.epam.digital.data.platform.bpms.extension.it;

import com.epam.digital.data.platform.dataaccessor.sysvar.ProcessCompletionResultVariable;
import com.google.common.collect.ImmutableMap;
import org.camunda.bpm.engine.history.HistoricVariableInstance;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

class JavaDelegatesIT extends BaseIT {

  @Test
  @Deployment(resources = {"bpmn/delegate/testDefineProcessStatus.bpmn"})
  void shouldSaveProcessStatusAsSysVariable() {
    var status = "awesome";
    Map<String, Object> vars = ImmutableMap.of("status", status);
    var processInstance = runtimeService
        .startProcessInstanceByKey("testDefineProcessStatus_key", "key", vars);

    assertThat(processInstance.isEnded()).isTrue();

    var resultVariables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstance.getId()).list().stream()
        .collect(toMap(HistoricVariableInstance::getName, HistoricVariableInstance::getValue,
            (o1, o2) -> o1));
    assertThat(resultVariables).containsEntry(
        ProcessCompletionResultVariable.SYS_VAR_PROCESS_COMPLETION_RESULT, status);
  }
}
