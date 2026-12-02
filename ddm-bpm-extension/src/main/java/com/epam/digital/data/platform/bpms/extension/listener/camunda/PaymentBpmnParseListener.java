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

package com.epam.digital.data.platform.bpms.extension.listener.camunda;

import static org.camunda.bpm.model.bpmn.impl.BpmnModelConstants.BPMN_ATTRIBUTE_NAME;
import static org.camunda.bpm.model.bpmn.impl.BpmnModelConstants.BPMN_ATTRIBUTE_VALUE;
import static org.camunda.bpm.model.bpmn.impl.BpmnModelConstants.BPMN_ELEMENT_EXTENSION_ELEMENTS;
import static org.camunda.bpm.model.bpmn.impl.BpmnModelConstants.CAMUNDA_ELEMENT_PROPERTIES;

import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.camunda.bpm.engine.impl.bpmn.behavior.UserTaskActivityBehavior;
import org.camunda.bpm.engine.impl.bpmn.parser.AbstractBpmnParseListener;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.camunda.bpm.engine.impl.pvm.process.ScopeImpl;
import org.camunda.bpm.engine.impl.util.xml.Element;
import org.springframework.stereotype.Component;

/**
 * Camunda BPMN parse listener that adds {@link CreatePaymentIntentListener} to user tasks with
 * {@code payment} extension property.
 */
@Component
@RequiredArgsConstructor
public class PaymentBpmnParseListener extends AbstractBpmnParseListener {

  public static final String PAYMENT_PROPERTY = "payment";

  private final CreatePaymentIntentListener createPaymentIntentListener;
  private final CheckPaymentStatusListener checkPaymentStatusListener;

  @Override
  public void parseUserTask(Element userTaskElement, ScopeImpl scope, ActivityImpl activity) {
    if (isPaymentUserTask(userTaskElement)) {
      var userTaskActivityBehavior = ((UserTaskActivityBehavior) activity.getActivityBehavior());
      var taskDefinition = userTaskActivityBehavior.getTaskDefinition();
      taskDefinition.addTaskListener(TaskListener.EVENTNAME_CREATE, createPaymentIntentListener);
      taskDefinition.addTaskListener(TaskListener.EVENTNAME_COMPLETE, checkPaymentStatusListener);
    }
  }

  private boolean isPaymentUserTask(Element userTaskElement) {
    var extensionElements = userTaskElement.element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    if (Objects.isNull(extensionElements)) {
      return false;
    }
    var properties = extensionElements.element(CAMUNDA_ELEMENT_PROPERTIES);
    if (Objects.isNull(properties)) {
      return false;
    }
    return properties.elements().stream()
        .anyMatch(property -> PAYMENT_PROPERTY.equals(property.attribute(BPMN_ATTRIBUTE_NAME))
            && Boolean.parseBoolean(property.attribute(BPMN_ATTRIBUTE_VALUE)));
  }
}
