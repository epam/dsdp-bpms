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
package com.epam.digital.data.platform.bpm.observation.tracing.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.micrometer.tracing.autoconfigure.ConditionalOnEnabledTracingExport;
import org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.BaseTracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.configuration.CamundaEngineTracingConfig;
import com.epam.digital.data.platform.bpm.observation.tracing.processor.DdmBpmSpanDataPublisher;
import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import io.opentelemetry.sdk.trace.export.SpanExporter;

/**
 * Camunda business-process tracing autoconfiguration. Enabled by default. To disable tracing it's
 * required to set property {@code camunda.bpm.tracing.enabled=false}
 *
 * @see CamundaEngineTracingConfig
 */
@Configuration
@ConditionalOnEnabledTracingExport
@ConditionalOnProperty(prefix = "bpm.observation.tracing", name = "enabled", havingValue = "true")
@Import({OpenTelemetrySdkAutoConfiguration.class})
@EnableScheduling
public class DdmBpmTracingConfiguration {

  @Bean
  @ConditionalOnMissingBean(TracingVariablesAccessor.class)
  public TracingVariablesAccessor tracingVariablesAccessor(
      VariableAccessorFactory variableAccessorFactory) {
    return new BaseTracingVariablesAccessor(variableAccessorFactory);
  }

  @Bean
  @ConditionalOnMissingBean(DdmBpmSpanDataPublisher.class)
  public DdmBpmSpanDataPublisher ddmBpmSpanDataProcessor(SpanExporter spanExporter) {
    return new DdmBpmSpanDataPublisher(spanExporter);
  }
}
