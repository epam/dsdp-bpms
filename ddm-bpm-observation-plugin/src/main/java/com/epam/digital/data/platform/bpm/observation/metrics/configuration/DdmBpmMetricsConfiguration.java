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

package com.epam.digital.data.platform.bpm.observation.metrics.configuration;

import com.epam.digital.data.platform.bpm.observation.DdmBpmObservationConfigurationProperties;
import com.epam.digital.data.platform.bpm.observation.metrics.binder.CamundaMeterBinder;
import com.epam.digital.data.platform.bpm.observation.metrics.externaltask.ExternalTaskMeterBinder;
import com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock.FetchAndLockHandlerMeterBinder;
import com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock.ObservableFetchAndLockHandler;
import com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock.init.ObservableFetchAndLockContextListener;
import io.micrometer.observation.ObservationRegistry;
import org.camunda.bpm.BpmPlatform;
import org.camunda.bpm.engine.ProcessEngine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@ConditionalOnClass(BpmPlatform.class)
@Import(DdmBpmMetricsConfiguration.ExternalTaskMetricsConfiguration.class)
@ConditionalOnProperty(prefix = "bpm.observation.metrics", name = "enabled", havingValue = "true")
public class DdmBpmMetricsConfiguration {

  @Bean
  public CamundaMeterBinder camundaMeterBinder(ProcessEngine processEngine,
      DdmBpmObservationConfigurationProperties configurationProperties) {
    return new CamundaMeterBinder(processEngine, configurationProperties.getMetrics());
  }

  @Configuration
  @ConditionalOnProperty(prefix = "bpm.observation.metrics.external-task", name = "enabled", havingValue = "true")
  public static class ExternalTaskMetricsConfiguration {
    @Bean
    public ExternalTaskMeterBinder externalTaskMeterBinder(ProcessEngine processEngine) {
      return new ExternalTaskMeterBinder(processEngine);
    }

    @Bean
    @ConditionalOnClass(ObservableFetchAndLockHandler.class)
    public FetchAndLockHandlerMeterBinder longPollingMeterBinder() {
      return new FetchAndLockHandlerMeterBinder();
    }

    @Bean
    @ConditionalOnClass(ObservableFetchAndLockHandler.class)
    public ObservableFetchAndLockContextListener fetchAndLockMetricsContextListener(
        ObservationRegistry observationRegistry) {
      return new ObservableFetchAndLockContextListener(observationRegistry);
    }
  }
}
