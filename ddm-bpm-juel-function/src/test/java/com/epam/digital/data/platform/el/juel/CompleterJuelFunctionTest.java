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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.dataaccessor.VariableAccessor;
import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.completer.CompleterVariablesAccessor;
import com.epam.digital.data.platform.dataaccessor.completer.CompleterVariablesReadAccessor;
import com.epam.digital.data.platform.el.juel.dto.UserDto;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.Optional;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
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
class CompleterJuelFunctionTest {

  @Mock
  private ExecutionEntity executionEntity;
  @Mock
  private ApplicationContext applicationContext;
  @Mock
  private TokenParser parser;
  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private JwtClaimsDto jwtClaimsDto;
  @Mock
  private ApplicationStepInfo.Form formDataDto;
  @Mock
  private VariableAccessorFactory variableAccessorFactory;
  @Mock
  private VariableAccessor variableAccessor;
  @Mock
  private CompleterVariablesAccessor completerVariablesAccessor;
  @Mock
  private CompleterVariablesReadAccessor completerVariablesReadAccessor;
  @InjectMocks
  private CompleterJuelFunction completerJuelFunction;

  @BeforeEach
  void setUp() {
    Context.setExecutionContext(executionEntity);
    completerJuelFunction.setApplicationContext(applicationContext);
    lenient().when(applicationContext.getBean(TokenParser.class)).thenReturn(parser);
    when(applicationContext.getBean(VariableAccessorFactory.class))
        .thenReturn(variableAccessorFactory);
    when(variableAccessorFactory.from(executionEntity)).thenReturn(variableAccessor);
    lenient().when(applicationContext.getBean(CompleterVariablesAccessor.class))
        .thenReturn(completerVariablesAccessor);
    lenient().when(completerVariablesAccessor.from(executionEntity))
        .thenReturn(completerVariablesReadAccessor);
  }

  @Test
  void shouldGetExistedCompleter() {
    var expect = new UserDto("testUser", null, null);
    when(variableAccessor.getVariable("completer-juel-function-result-object-test"))
        .thenReturn(expect);

    var result = CompleterJuelFunction.completer("test");

    assertSame(expect, result);
  }

  @Test
  void shouldGetCompleterFromVarNameAndFormDataAccessToken() {
    var accessToken = "testToken";
    var preferredName = "userName";
    var language = "en";
    var taskDefinitionKey = "taskDefinitionKey";
    var processInstanceId = "processInstanceId";
    var jsonClaims = "{\"fullName\": \"test user\"}";
    when(applicationContext.getBean(ApplicationContextService.class)).thenReturn(
        applicationContextService);
    var service = mock(ApplicationContextService.Service.class);
    when(applicationContextService.steps()).thenReturn(service);
    ApplicationStepInfo stepInfo = new ApplicationStepInfo("", null, null, formDataDto, null);
    when(service.get(processInstanceId, taskDefinitionKey)).thenReturn(Optional.of(stepInfo));
    when(completerVariablesReadAccessor.getTaskCompleter(taskDefinitionKey))
        .thenReturn(Optional.of(preferredName));
    when(completerVariablesReadAccessor.getTaskCompleterToken(taskDefinitionKey))
        .thenReturn(Optional.of(accessToken));
    when(executionEntity.getRootProcessInstanceId()).thenReturn(processInstanceId);
    when(formDataDto.getToken()).thenReturn(jsonClaims);
    when(formDataDto.getLanguage()).thenReturn(language);
    when(parser.deserializeClaims(jsonClaims)).thenReturn(jwtClaimsDto);

    var actualUserDto = CompleterJuelFunction.completer(taskDefinitionKey);

    assertThat(actualUserDto.getUserName()).isEqualTo(preferredName);
    assertThat(actualUserDto.getAccessToken()).isEqualTo(accessToken);
  }

  @Test
  void shouldGetCompleterFromVarNameAndVarAccessToken() {
    var accessToken = "testToken";
    var preferredName = "userName";
    var taskDefinitionKey = "taskDefinitionKey";

    var environment = Mockito.mock(Environment.class);
    when(applicationContext.getEnvironment()).thenReturn(environment);
    when(environment.getProperty("global.language", String.class)).thenReturn("en");
    when(completerVariablesReadAccessor.getTaskCompleter(taskDefinitionKey))
        .thenReturn(Optional.of(preferredName));
    when(completerVariablesReadAccessor.getTaskCompleterToken(taskDefinitionKey))
        .thenReturn(Optional.of(accessToken));
    when(applicationContext.getBean(ApplicationContextService.class)).thenReturn(
        applicationContextService);
    var service = mock(ApplicationContextService.Service.class);
    when(applicationContextService.steps()).thenReturn(service);

    when(parser.parseClaims(accessToken)).thenReturn(jwtClaimsDto);

    var actualUserDto = CompleterJuelFunction.completer(taskDefinitionKey);

    assertThat(actualUserDto.getUserName()).isEqualTo(preferredName);
    assertThat(actualUserDto.getAccessToken()).isEqualTo(accessToken);
    assertThat(actualUserDto.getLanguage()).isEqualTo("en");
  }
}
