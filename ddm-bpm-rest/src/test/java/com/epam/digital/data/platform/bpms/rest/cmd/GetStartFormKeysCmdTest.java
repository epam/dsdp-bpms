/*
 * Copyright 2023 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.rest.cmd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.camunda.bpm.engine.RepositoryService;
import org.camunda.bpm.engine.delegate.Expression;
import org.camunda.bpm.engine.exception.NullValueException;
import org.camunda.bpm.engine.impl.ProcessEngineImpl;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.form.FormDefinition;
import org.camunda.bpm.engine.impl.interceptor.CommandContext;
import org.camunda.bpm.engine.impl.persistence.deploy.cache.DeploymentCache;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.camunda.bpm.engine.repository.ProcessDefinitionQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetStartFormKeysCmdTest {

  @InjectMocks
  private GetStartFormKeysCmd getStartFormKeysCmd;

  @Mock
  private CommandContext commandContext;

  @Mock
  private ProcessDefinitionEntity processDefinitionEntity;

  @Mock
  private FormDefinition startFormDefinition;

  @Mock
  private ProcessEngineConfigurationImpl processEngineConfiguration;

  @Mock
  private ProcessEngineImpl processEngine;

  @Mock
  private RepositoryService repositoryService;

  @Mock
  private ProcessDefinitionQuery processDefinitionQuery;

  @Mock
  private DeploymentCache deploymentCache;

  @BeforeEach
  void setUp() {
    Context.setProcessEngineConfiguration(processEngineConfiguration);
  }

  @AfterEach
  void tearDown() {
    Context.removeProcessEngineConfiguration();
  }

  @Test
  void shouldReturnEmptyMapWhenProcessDefinitionIdsAreNull() {
    getStartFormKeysCmd = new GetStartFormKeysCmd(null);

    var result = getStartFormKeysCmd.execute(commandContext);

    assertThat(result).isEmpty();
  }

  @Test
  void shouldReturnEmptyMapWhenProcessDefinitionIdsAreEmpty() {
    getStartFormKeysCmd = new GetStartFormKeysCmd(Collections.emptySet());

    var result = getStartFormKeysCmd.execute(commandContext);

    assertThat(result).isEmpty();
  }

  @Test
  void shouldThrowExceptionWhenFormKeyIsNull() {
    when(processDefinitionEntity.getStartFormDefinition()).thenReturn(startFormDefinition);
    when(startFormDefinition.getFormKey()).thenReturn(null);

    assertThrows(IllegalStateException.class, () -> getStartFormKeysCmd.getStartFormKey(processDefinitionEntity));
  }

  @Test
  void execute_shouldFilterOutNotCachedProcessDefinitions() {
    var cmd = new GetStartFormKeysCmd(Set.of("process-1"));

    when(processEngineConfiguration.getProcessEngine()).thenReturn(processEngine);
    when(processEngineConfiguration.getDeploymentCache()).thenReturn(deploymentCache);
    when(processEngine.getRepositoryService()).thenReturn(repositoryService);
    when(repositoryService.createProcessDefinitionQuery()).thenReturn(processDefinitionQuery);
    when(processDefinitionQuery.processDefinitionIdIn(any())).thenReturn(processDefinitionQuery);
    when(processDefinitionQuery.list()).thenReturn(List.of(processDefinitionEntity));
    when(processDefinitionEntity.hasStartFormKey()).thenReturn(true);
    when(processDefinitionEntity.getId()).thenReturn("process-1");
    doThrow(new NullValueException("Not in cache"))
      .when(deploymentCache).resolveProcessDefinition(processDefinitionEntity);

    var result = cmd.execute(commandContext);

    assertThat(result).isEmpty();
  }

  @Test
  void execute_shouldIncludeCachedProcessDefinitions() {
    var cmd = new GetStartFormKeysCmd(Set.of("process-1"));
    var formKeyExpression = mock(Expression.class);

    when(processEngineConfiguration.getProcessEngine()).thenReturn(processEngine);
    when(processEngineConfiguration.getDeploymentCache()).thenReturn(deploymentCache);
    when(processEngine.getRepositoryService()).thenReturn(repositoryService);
    when(repositoryService.createProcessDefinitionQuery()).thenReturn(processDefinitionQuery);
    when(processDefinitionQuery.processDefinitionIdIn(any())).thenReturn(processDefinitionQuery);
    when(processDefinitionQuery.list()).thenReturn(List.of(processDefinitionEntity));
    when(processDefinitionEntity.hasStartFormKey()).thenReturn(true);
    when(processDefinitionEntity.getId()).thenReturn("process-1");
    when(deploymentCache.resolveProcessDefinition(processDefinitionEntity))
      .thenReturn(processDefinitionEntity);
    when(processDefinitionEntity.getStartFormDefinition()).thenReturn(startFormDefinition);
    when(startFormDefinition.getFormKey()).thenReturn(formKeyExpression);
    when(formKeyExpression.getExpressionText()).thenReturn("form-key-1");

    var result = cmd.execute(commandContext);

    assertThat(result).hasSize(1);
    assertThat(result).containsEntry("process-1", "form-key-1");
  }
}
