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

import com.epam.digital.data.platform.bpms.spi.api.juel.AbstractApplicationContextAwareJuelFunction;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.springframework.stereotype.Component;

@Component
public class GetExternalVariableJuelFunction  extends AbstractApplicationContextAwareJuelFunction {

  private static final String JUEL_FUNCTION_NAME = "get_external_variable";

  protected GetExternalVariableJuelFunction() {
    super(JUEL_FUNCTION_NAME, String.class);
  }

  public static Object get_external_variable(String variableName) {
    final var applicationContextService = getBean(ApplicationContextService.class);
    final var processInstanceId = getExecution().getProcessInstanceId();

    return applicationContextService.vars().get(processInstanceId, variableName).orElse(null);
  }
}
