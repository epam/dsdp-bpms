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
import java.util.List;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.impl.bpmn.parser.BpmnParseListener;
import org.camunda.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentProcessEnginePluginTest {

  @Mock
  PaymentBpmnParseListener paymentBpmnParseListener;
  @InjectMocks
  PaymentProcessEnginePlugin plugin;

  @Mock
  ProcessEngineConfigurationImpl processEngineConfiguration;

  @Captor
  ArgumentCaptor<List<BpmnParseListener>> argumentCaptor;

  @Test
  void testNoPreParseListeners() {
    Mockito.doReturn(null)
        .when(processEngineConfiguration).getCustomPreBPMNParseListeners();

    plugin.preInit(processEngineConfiguration);

    Mockito.verify(processEngineConfiguration)
        .setCustomPreBPMNParseListeners(argumentCaptor.capture());

    var actualListenerList = argumentCaptor.getValue();
    Assertions.assertThat(actualListenerList).hasSize(1).contains(paymentBpmnParseListener);
  }

  @Test
  void testPreParseListeners() {
    var actualList = new ArrayList<>();
    Mockito.doReturn(actualList)
        .when(processEngineConfiguration).getCustomPreBPMNParseListeners();

    plugin.preInit(processEngineConfiguration);

    Mockito.verify(processEngineConfiguration, Mockito.never())
        .setCustomPreBPMNParseListeners(Mockito.anyList());

    Assertions.assertThat(actualList).hasSize(1).contains(paymentBpmnParseListener);
  }

}
