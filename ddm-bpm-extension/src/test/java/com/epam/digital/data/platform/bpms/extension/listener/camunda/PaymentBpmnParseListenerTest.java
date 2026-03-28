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

import java.util.List;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.camunda.bpm.engine.impl.bpmn.behavior.UserTaskActivityBehavior;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.camunda.bpm.engine.impl.pvm.process.ScopeImpl;
import org.camunda.bpm.engine.impl.task.TaskDefinition;
import org.camunda.bpm.engine.impl.util.xml.Element;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentBpmnParseListenerTest {

  @Mock
  CreatePaymentIntentListener createPaymentIntentListener;
  CheckPaymentStatusListener checkPaymentStatusListener;
  @InjectMocks
  PaymentBpmnParseListener parseListener;

  @Mock
  Element userTaskElement;
  @Mock
  ScopeImpl scope;
  @Mock
  ActivityImpl activity;

  @Test
  void parseUserTaskNoExtensionElements() {
    Mockito.doReturn(null).when(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);

    parseListener.parseUserTask(userTaskElement, scope, activity);

    Mockito.verify(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.verifyNoMoreInteractions(userTaskElement);
    Mockito.verifyNoInteractions(scope, activity);
  }

  @Test
  void parseUserTaskNoProperties() {
    Mockito.doReturn(userTaskElement).when(userTaskElement)
        .element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.doReturn(null).when(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);

    parseListener.parseUserTask(userTaskElement, scope, activity);

    Mockito.verify(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.verify(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.verifyNoMoreInteractions(userTaskElement);
    Mockito.verifyNoInteractions(scope, activity);
  }

  @Test
  void parseUserTaskNoPaymentProperty() {
    Mockito.doReturn(userTaskElement).when(userTaskElement)
        .element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.doReturn(userTaskElement).when(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.doReturn(List.of(userTaskElement)).when(userTaskElement).elements();
    Mockito.doReturn(null).when(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);

    parseListener.parseUserTask(userTaskElement, scope, activity);

    Mockito.verify(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.verify(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.verify(userTaskElement).elements();
    Mockito.verify(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);
    Mockito.verifyNoMoreInteractions(userTaskElement);
    Mockito.verifyNoInteractions(scope, activity);
  }

  @Test
  void parseUserTaskPaymentPropertyIsNotTrue() {
    Mockito.doReturn(userTaskElement).when(userTaskElement)
        .element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.doReturn(userTaskElement).when(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.doReturn(List.of(userTaskElement)).when(userTaskElement).elements();
    Mockito.doReturn("payment").when(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);
    Mockito.doReturn(null).when(userTaskElement).attribute(BPMN_ATTRIBUTE_VALUE);

    parseListener.parseUserTask(userTaskElement, scope, activity);

    Mockito.verify(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.verify(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.verify(userTaskElement).elements();
    Mockito.verify(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);
    Mockito.verify(userTaskElement).attribute(BPMN_ATTRIBUTE_VALUE);
    Mockito.verifyNoMoreInteractions(userTaskElement);
    Mockito.verifyNoInteractions(scope, activity);
  }

  @Test
  void parseUserTaskPaymentPropertyIsTrue() {
    Mockito.doReturn(userTaskElement).when(userTaskElement)
        .element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.doReturn(userTaskElement).when(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.doReturn(List.of(userTaskElement)).when(userTaskElement).elements();
    Mockito.doReturn("payment").when(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);
    Mockito.doReturn("true").when(userTaskElement).attribute(BPMN_ATTRIBUTE_VALUE);

    var activityBehaviour = Mockito.mock(UserTaskActivityBehavior.class);
    Mockito.doReturn(activityBehaviour).when(activity).getActivityBehavior();
    var taskDefinition = Mockito.mock(TaskDefinition.class);
    Mockito.doReturn(taskDefinition).when(activityBehaviour).getTaskDefinition();

    parseListener.parseUserTask(userTaskElement, scope, activity);

    Mockito.verify(userTaskElement).element(BPMN_ELEMENT_EXTENSION_ELEMENTS);
    Mockito.verify(userTaskElement).element(CAMUNDA_ELEMENT_PROPERTIES);
    Mockito.verify(userTaskElement).elements();
    Mockito.verify(userTaskElement).attribute(BPMN_ATTRIBUTE_NAME);
    Mockito.verify(userTaskElement).attribute(BPMN_ATTRIBUTE_VALUE);
    Mockito.verifyNoMoreInteractions(userTaskElement);

    Mockito.verify(activity).getActivityBehavior();
    Mockito.verify(activityBehaviour).getTaskDefinition();
    Mockito.verify(taskDefinition)
        .addTaskListener(TaskListener.EVENTNAME_CREATE, createPaymentIntentListener);
    Mockito.verify(taskDefinition)
        .addTaskListener(TaskListener.EVENTNAME_COMPLETE, checkPaymentStatusListener);
    Mockito.verifyNoMoreInteractions(activity, activityBehaviour, taskDefinition);

    Mockito.verifyNoInteractions(scope);
  }
}
