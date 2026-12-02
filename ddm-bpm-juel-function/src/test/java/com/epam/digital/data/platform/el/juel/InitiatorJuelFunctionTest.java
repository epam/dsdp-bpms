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

package com.epam.digital.data.platform.el.juel;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.dataaccessor.VariableAccessor;
import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.initiator.InitiatorVariablesAccessor;
import com.epam.digital.data.platform.dataaccessor.initiator.InitiatorVariablesReadAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import com.epam.digital.data.platform.dataaccessor.sysvar.StartFormCephKeyVariable;
import com.epam.digital.data.platform.el.juel.dto.UserDto;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.Optional;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

@ExtendWith(MockitoExtension.class)
class InitiatorJuelFunctionTest {

  @Mock
  private ExecutionEntity executionEntity;
  @Mock
  private ApplicationContext applicationContext;
  @Mock
  private TokenParser parser;
  @Mock
  private JwtClaimsDto jwtClaimsDto;
  @Mock
  private VariableAccessorFactory variableAccessorFactory;
  @Mock
  private VariableAccessor variableAccessor;
  @Mock
  private InitiatorVariablesAccessor initiatorVariablesAccessor;
  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private InitiatorVariablesReadAccessor initiatorVariablesReadAccessor;
  @InjectMocks
  private InitiatorJuelFunction initiatorJuelFunction;

  @BeforeEach
  void setUp() {
    Context.setExecutionContext(executionEntity);
    initiatorJuelFunction.setApplicationContext(applicationContext);

    when(applicationContext.getBean(VariableAccessorFactory.class)).thenReturn(
        variableAccessorFactory);
    when(variableAccessorFactory.from(executionEntity)).thenReturn(variableAccessor);
    lenient().when(applicationContext.getBean(InitiatorVariablesAccessor.class))
        .thenReturn(initiatorVariablesAccessor);
    lenient().when(initiatorVariablesAccessor.from(executionEntity))
        .thenReturn(initiatorVariablesReadAccessor);
  }

  @Test
  void existedInitiator() {
    var expect = new UserDto("userDto", null, null);
    when(variableAccessor.getVariable("initiator-juel-function-result-object")).thenReturn(expect);

    var result = InitiatorJuelFunction.initiator();

    assertSame(expect, result);
  }

  @Test
  void initiatorWithTokenNoFormReturned() {
    var expectName = "userDto";
    var token = "token";

    var processDefinition = Mockito.mock(ProcessDefinitionEntity.class);
    when(executionEntity.getProcessDefinition()).thenReturn(processDefinition);
    var initial = Mockito.mock(ActivityImpl.class);
    when(processDefinition.getInitial()).thenReturn(initial);
    when(initial.getId()).thenReturn("start_event");
    when(applicationContext.getBean(ApplicationContextService.class)).thenReturn(applicationContextService);
    var service = mock(ApplicationContextService.Service.class);
    when(applicationContextService.steps()).thenReturn(service);
    when(service.get(anyString(), nullable(String.class))).thenReturn(Optional.empty());
    var startFormVariable = Mockito.mock(StartFormCephKeyVariable.class);
    when(applicationContext.getBean(StartFormCephKeyVariable.class)).thenReturn(startFormVariable);
    var startFormReadVariable = Mockito.mock(NamedVariableReadAccessor.class);
    when(startFormVariable.from(executionEntity)).thenReturn(startFormReadVariable);
    when(startFormReadVariable.get()).thenReturn("someId");
    var environment = Mockito.mock(Environment.class);
    when(applicationContext.getEnvironment()).thenReturn(environment);
    when(environment.getProperty("global.language", String.class)).thenReturn("en");
    when(applicationContext.getBean(TokenParser.class)).thenReturn(parser);
    when(initiatorVariablesReadAccessor.getInitiatorName()).thenReturn(Optional.of(expectName));
    when(initiatorVariablesReadAccessor.getInitiatorAccessToken()).thenReturn(Optional.of(token));
    when(parser.parseClaims(token)).thenReturn(jwtClaimsDto);

    var result = InitiatorJuelFunction.initiator();

    assertSame(expectName, result.getUserName());
    assertSame(token, result.getAccessToken());
    assertThat(result)
        .hasFieldOrPropertyWithValue("language", "en");
  }

  @Test
  void initiatorWithToken() {
    var expectName = "userDto";
    var token = "token";

    var processDefinition = Mockito.mock(ProcessDefinitionEntity.class);
    when(executionEntity.getProcessDefinition()).thenReturn(processDefinition);
    var initial = Mockito.mock(ActivityImpl.class);
    when(processDefinition.getInitial()).thenReturn(initial);
    when(initial.getId()).thenReturn("start_event");
    when(applicationContext.getBean(ApplicationContextService.class)).thenReturn(applicationContextService);
    var service = mock(ApplicationContextService.Service.class);
    when(applicationContextService.steps()).thenReturn(service);
    ApplicationStepInfo stepInfo = new ApplicationStepInfo("", null,
        null,ApplicationStepInfo.Form.builder().token(token).language("en").build() , null);
    when(service.get(anyString(), nullable(String.class))).thenReturn(Optional.of(stepInfo));
    var startFormVariable = Mockito.mock(StartFormCephKeyVariable.class);
    when(applicationContext.getBean(StartFormCephKeyVariable.class)).thenReturn(startFormVariable);
    var startFormReadVariable = Mockito.mock(NamedVariableReadAccessor.class);
    when(startFormVariable.from(executionEntity)).thenReturn(startFormReadVariable);
    when(startFormReadVariable.get()).thenReturn("someId");
    when(applicationContext.getBean(TokenParser.class)).thenReturn(parser);
    when(parser.deserializeClaims(token)).thenReturn(jwtClaimsDto);
    when(initiatorVariablesReadAccessor.getInitiatorAccessToken()).thenReturn(Optional.of(token));
    when(parser.deserializeClaims(token)).thenReturn(jwtClaimsDto);
    when(jwtClaimsDto.getPreferredUsername()).thenReturn(expectName);

    var result = InitiatorJuelFunction.initiator();

    assertSame(expectName, result.getUserName());
    assertSame(token, result.getAccessToken());
    assertThat(result)
        .hasFieldOrPropertyWithValue("language", "en");
  }
}
