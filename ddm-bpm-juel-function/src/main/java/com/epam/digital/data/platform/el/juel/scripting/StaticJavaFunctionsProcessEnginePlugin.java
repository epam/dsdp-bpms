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

package com.epam.digital.data.platform.el.juel.scripting;

import com.epam.digital.data.platform.bpms.spi.api.juel.scripting.groovy.StaticJavaFunctionsGroovyScriptEnvResolver;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.impl.cfg.AbstractProcessEnginePlugin;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Camunda Process Engine Plugin that adds {@link StaticJavaFunctionsGroovyScriptEnvResolver} to
 * process engine configuration
 *
 * @see StaticJavaFunctionsGroovyScriptEnvResolver StaticJavaFunctionsGroovyScriptResolver
 */
@Configuration
@RequiredArgsConstructor
public class StaticJavaFunctionsProcessEnginePlugin extends AbstractProcessEnginePlugin {

  private final List<StaticJavaFunctionsGroovyScriptEnvResolver> staticJavaFunctionsGroovyScriptEnvResolvers;

  @Override
  public void postInit(ProcessEngineConfigurationImpl processEngineConfiguration) {
    staticJavaFunctionsGroovyScriptEnvResolvers.forEach(
        staticJavaFunctionsGroovyScriptEnvResolver ->
            processEngineConfiguration
                .getEnvScriptResolvers()
                .add(staticJavaFunctionsGroovyScriptEnvResolver));
  }
}
