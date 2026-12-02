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

package com.epam.digital.data.platform.el.juel.plugin;

import java.util.List;

import com.epam.digital.data.platform.bpms.spi.api.juel.AbstractApplicationContextAwareJuelFunction;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.impl.cfg.AbstractProcessEnginePlugin;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.springframework.stereotype.Component;

/**
 * A process-engine plugin which adds the custom juel functions for Expression Language.
 * <p>
 * <b>In case of duplicate function names will resolve last found function</b>
 *
 * @see AbstractApplicationContextAwareJuelFunction Base class for all custom JUEL functions
 */
@Component
@RequiredArgsConstructor
public class JuelJavaFunctionsProcessEnginePlugin extends AbstractProcessEnginePlugin {

  private final List<AbstractApplicationContextAwareJuelFunction> juelFunctions;

  @Override
  public void postInit(ProcessEngineConfigurationImpl processEngineConfiguration) {
    var expressionManager = processEngineConfiguration.getExpressionManager();

    juelFunctions.stream()
        .map(AbstractApplicationContextAwareJuelFunction::getJuelFunctionMethod)
        .forEach(method -> expressionManager.addFunction(method.getName(), method));
  }
}
