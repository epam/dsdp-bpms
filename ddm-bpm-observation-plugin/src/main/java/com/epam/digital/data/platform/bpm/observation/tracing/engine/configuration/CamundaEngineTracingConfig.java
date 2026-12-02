/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.bpm.observation.tracing.engine.configuration;

import com.epam.digital.data.platform.bpm.observation.DdmBpmObservationConfigurationProperties;
import com.epam.digital.data.platform.bpm.observation.tracing.configuration.DdmBpmTracingConfiguration;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.configuration.CamundaEngineTracingConfig.DdmEngineTracingEnabledCondition;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.listener.TracingActivityListener;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.listener.TracingProcessInstanceListener;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.parsing.TracingBpmnParseListener;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.plugin.TracingProcessEnginePlugin;
import com.epam.digital.data.platform.bpm.observation.tracing.processor.DdmBpmSpanDataPublisher;
import io.micrometer.tracing.Tracer;
import org.camunda.bpm.BpmPlatform;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.AllNestedConditions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.micrometer.tracing.autoconfigure.ConditionalOnEnabledTracingExport;
import org.springframework.boot.micrometer.tracing.autoconfigure.TracingProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Configuration class for business-process tracing. Enabled by default. To disable bp tracing it's
 * required to set property {@code camunda.bpm.tracing.engine.enabled=false}
 *
 * @see DdmBpmTracingConfiguration
 */
@Configuration
@ConditionalOnEnabledTracingExport
@ConditionalOnClass(BpmPlatform.class)
@Conditional(DdmEngineTracingEnabledCondition.class)
@Import(DdmBpmTracingConfiguration.class)
public class CamundaEngineTracingConfig {

  @Bean
  public TracingActivityListener tracingActivityListener(DdmBpmSpanDataPublisher spanDataPublisher, 
      TracingVariablesAccessor tracingVariables, Tracer tracer,
      @Value("${bpm.observation.tracing.service-name}") String serviceName) {
    return new TracingActivityListener(spanDataPublisher, tracingVariables, tracer, serviceName);
  }

  @Bean
  public TracingProcessInstanceListener tracingProcessInstanceListener(DdmBpmSpanDataPublisher spanDataPublisher,
      TracingVariablesAccessor tracingVariables, Tracer tracer,
      @Value("${bpm.observation.tracing.service-name}") String serviceName,
      TracingProperties tracingProperties) {
    return new TracingProcessInstanceListener(spanDataPublisher, tracingVariables, tracer, serviceName,
        tracingProperties.getSampling().getProbability());
  }

  @Bean
  public TracingBpmnParseListener tracingBpmnParseListener(
      TracingActivityListener tracingActivityListener,
      TracingProcessInstanceListener tracingProcessInstanceListener,
      TracingVariablesAccessor tracingVariablesAccessor,
      DdmBpmObservationConfigurationProperties configurationProperties) {
    return new TracingBpmnParseListener(tracingProcessInstanceListener, tracingActivityListener,
        tracingVariablesAccessor, configurationProperties.getTracing().getEngine());
  }

  @Bean
  public TracingProcessEnginePlugin tracingProcessEnginePlugin(
      TracingBpmnParseListener tracingBpmnParseListener) {
    return new TracingProcessEnginePlugin(tracingBpmnParseListener);
  }

  static class DdmEngineTracingEnabledCondition extends AllNestedConditions {

    public DdmEngineTracingEnabledCondition() {
      super(ConfigurationPhase.PARSE_CONFIGURATION);
    }

    @ConditionalOnProperty(prefix = "bpm.observation.tracing", name = "enabled", havingValue = "true")
    static class EnabledDdmTracingCondition {

    }

    @ConditionalOnProperty(prefix = "bpm.observation.tracing.engine", name = "enabled", havingValue = "true",
        matchIfMissing = true)
    static class EnabledDdmEngineTracingCondition {

    }
  }
}
