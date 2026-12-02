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

import com.epam.digital.data.platform.bpms.spi.api.juel.AbstractApplicationContextAwareJuelFunction;
import com.epam.digital.data.platform.dataaccessor.completer.CompleterVariablesAccessor;
import com.epam.digital.data.platform.dataaccessor.completer.CompleterVariablesReadAccessor;
import com.epam.digital.data.platform.el.juel.dto.UserDto;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Class with JUEL function that resolves a completer info object
 *
 * @see CompleterJuelFunction#completer(String) The function itself
 */
@Component
public class CompleterJuelFunction extends AbstractApplicationContextAwareJuelFunction {

  private static final String JUEL_FUNCTION_NAME = "completer";
  private static final String COMPLETER_OBJ_NAME_FORMAT = "completer-juel-function-result-object" +
      "-%s";

  public CompleterJuelFunction() {
    super(JUEL_FUNCTION_NAME, String.class);
  }

  /**
   * Static JUEL function that resolves an {@link UserDto} object of the user-task completer
   * <p>
   * Checks if there already is an object with completer info in Camunda execution context and
   * returns it if it exists or else reads token from storage, parses token claims and creates an
   * {@link UserDto} object with all found data
   *
   * @return completer {@link UserDto} representation
   */
  public static UserDto completer(String taskDefinitionKey) {
    final var variableAccessor = getVariableAccessor();

    var completerResultObjectName = String.format(COMPLETER_OBJ_NAME_FORMAT, taskDefinitionKey);
    UserDto storedObject = variableAccessor.getVariable(completerResultObjectName);

    if (Objects.nonNull(storedObject)) {
      return storedObject;
    }

    final var execution = getExecution();
    var userDto = createUserDto(taskDefinitionKey, execution.getRootProcessInstanceId());
    variableAccessor.removeVariable(completerResultObjectName);
    variableAccessor.setVariableTransient(completerResultObjectName, userDto);
    return userDto;
  }

  private static UserDto createUserDto(String taskDefinitionKey, String processInstanceId) {
    final var completerVariablesReadAccessor = completerVariablesReadAccessor();
    var varCompleterName = completerVariablesReadAccessor.getTaskCompleter(taskDefinitionKey)
        .orElse(null);
    var varCompleterAccessToken = completerVariablesReadAccessor.getTaskCompleterToken(
        taskDefinitionKey);

    var formDataOptional = getFormData(taskDefinitionKey, processInstanceId);
    if (formDataOptional.isPresent()) {
      var formData = formDataOptional.get();
      var completerAccessToken = varCompleterAccessToken.orElse(null);
      var language = formData.form().getLanguage();
      String claimsJson = formDataOptional.get().form().getToken();
      var claims = claimsJson!=null ? deserializeClaims(claimsJson) : parseClaims(completerAccessToken);
      return new UserDto(varCompleterName, completerAccessToken, language, claims);
    } else {
      String token = null;
      var language = getPropertyValue("global.language", String.class);
      JwtClaimsDto jwtClaimsDto = null;
      if (varCompleterAccessToken.isPresent()) {
        token = varCompleterAccessToken.get();
        jwtClaimsDto = parseClaims(token);
      }
      return new UserDto(varCompleterName, token, language, jwtClaimsDto);
    }
  }

  protected static Optional<ApplicationStepInfo> getFormData(String bpmnElementId,
                                                             String processInstanceId) {
    ApplicationContextService contextService = getBean(ApplicationContextService.class);
    return contextService.steps().get(processInstanceId, bpmnElementId);
  }

  private static CompleterVariablesReadAccessor completerVariablesReadAccessor() {
    final var execution = getExecution();
    final var completerVariablesAccessor = getBean(CompleterVariablesAccessor.class);
    return completerVariablesAccessor.from(execution);
  }
}
