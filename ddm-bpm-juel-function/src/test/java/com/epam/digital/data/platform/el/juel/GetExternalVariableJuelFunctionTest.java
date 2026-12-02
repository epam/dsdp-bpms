/*
 * Copyright 2025 EPAM Systems.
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

import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetExternalVariableJuelFunctionTest {

  @InjectMocks
  private GetExternalVariableJuelFunction getExternalVariableJuelFunction;
  @Mock
  private ApplicationContext applicationContext;
  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private ApplicationContextService.Service varsService;
  @Mock
  private ExecutionEntity execution;

  @Test
  void setTransientVariable() {
    var contextId = UUID.randomUUID().toString();
    var variableName = "varName";
    var variableValue = "varValue";

    Context.setExecutionContext(execution);
    when(execution.getProcessInstanceId()).thenReturn(contextId);
    getExternalVariableJuelFunction.setApplicationContext(applicationContext);
    when(applicationContext.getBean(ApplicationContextService.class)).thenReturn(applicationContextService);
    when(applicationContextService.vars()).thenReturn(varsService);
    when(varsService.get(contextId, variableName)).thenReturn(Optional.of(variableValue));

    GetExternalVariableJuelFunction.get_external_variable(variableName);

    verify(varsService).get(contextId, variableName);
  }
}
