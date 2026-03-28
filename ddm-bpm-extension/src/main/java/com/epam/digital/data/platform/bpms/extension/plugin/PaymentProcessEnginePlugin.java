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

package com.epam.digital.data.platform.bpms.extension.plugin;

import com.epam.digital.data.platform.bpms.extension.listener.camunda.PaymentBpmnParseListener;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.impl.cfg.AbstractProcessEnginePlugin;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.springframework.context.annotation.Configuration;

/**
 * Camunda process engine plugin that adds {@link PaymentBpmnParseListener} to list of custom pre
 * BPMN parse listeners.
 */
@Configuration
@RequiredArgsConstructor
public class PaymentProcessEnginePlugin extends AbstractProcessEnginePlugin {

  private final PaymentBpmnParseListener paymentBpmnParseListener;

  @Override
  public void preInit(ProcessEngineConfigurationImpl processEngineConfiguration) {
    var preParseListeners = processEngineConfiguration.getCustomPreBPMNParseListeners();

    if (preParseListeners == null) {
      preParseListeners = new ArrayList<>();
      processEngineConfiguration.setCustomPreBPMNParseListeners(preParseListeners);
    }
    preParseListeners.add(paymentBpmnParseListener);
  }
}
