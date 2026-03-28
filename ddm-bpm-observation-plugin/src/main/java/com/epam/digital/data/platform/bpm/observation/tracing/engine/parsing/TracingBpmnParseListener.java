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
package com.epam.digital.data.platform.bpm.observation.tracing.engine.parsing;

import com.epam.digital.data.platform.bpm.observation.DdmBpmObservationConfigurationProperties.TracingConfiguration.EngineTracingConfiguration;
import com.epam.digital.data.platform.bpm.observation.DdmBpmObservationConfigurationProperties.TracingConfiguration.EngineTracingConfiguration.ActivityType;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.listener.TracingActivityListener;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.listener.TracingProcessInstanceListener;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.camunda.bpm.engine.impl.bpmn.behavior.CallActivityBehavior;
import org.camunda.bpm.engine.impl.bpmn.parser.AbstractBpmnParseListener;
import org.camunda.bpm.engine.impl.core.model.CallableElementParameter;
import org.camunda.bpm.engine.impl.core.variable.mapping.value.ConstantValueProvider;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.camunda.bpm.engine.impl.pvm.process.ProcessDefinitionImpl;
import org.camunda.bpm.engine.impl.pvm.process.ScopeImpl;
import org.camunda.bpm.engine.impl.util.xml.Element;

/**
 * Implementation of {@link AbstractBpmnParseListener} that adds tracing execution listeners to
 * process-instances and activities.
 *
 * @see TracingProcessInstanceListener
 * @see TracingActivityListener
 */
@RequiredArgsConstructor
public class TracingBpmnParseListener extends AbstractBpmnParseListener {

  private final TracingProcessInstanceListener executionListener;
  private final TracingActivityListener activityListener;
  private final TracingVariablesAccessor tracingVariables;
  private final EngineTracingConfiguration configurationProperties;

  @Override
  public void parseServiceTask(Element serviceTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.SERVICE_TASK);
  }

  @Override
  public void parseStartEvent(Element endEventElement, ScopeImpl scope, ActivityImpl endActivity) {
    if (scope instanceof ProcessDefinitionImpl) {
      endActivity.addBuiltInListener(ExecutionListener.EVENTNAME_START, executionListener);
    }
  }

  @Override
  public void parseEndEvent(Element endEventElement, ScopeImpl scope, ActivityImpl endActivity) {
    if (scope instanceof ProcessDefinitionImpl) {
      endActivity.addBuiltInListener(ExecutionListener.EVENTNAME_END, executionListener);
    }
  }

  @Override
  public void parseSubProcess(Element subProcessElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.SUB_PROCESS);
  }

  @Override
  public void parseScriptTask(Element scriptTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.SCRIPT_TASK);
  }

  @Override
  public void parseIntermediateThrowEvent(Element intermediateEventElement, ScopeImpl scope,
      ActivityImpl activity) {
    addActivityListener(activity, ActivityType.INTERMEDIATE_THROW_EVENT);
  }

  @Override
  public void parseIntermediateCatchEvent(Element intermediateEventElement, ScopeImpl scope,
      ActivityImpl activity) {
    addActivityListener(activity, ActivityType.INTERMEDIATE_CATCH_EVENT);
  }

  @Override
  public void parseSendTask(Element sendTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.SEND_TASK);
  }

  @Override
  public void parseReceiveTask(Element receiveTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.RECEIVE_TASK);
  }

  @Override
  public void parseUserTask(Element userTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.USER_TASK);
  }

  @Override
  public void parseBusinessRuleTask(Element businessRuleTaskElement, ScopeImpl scope,
      ActivityImpl activity) {
    addActivityListener(activity, ActivityType.BUSINESS_RULE_TASK);
  }

  @Override
  public void parseManualTask(Element manualTaskElement, ScopeImpl scope, ActivityImpl activity) {
    addActivityListener(activity, ActivityType.MANUAL_TASK);
  }

  @Override
  public void parseCallActivity(Element callActivityElement, ScopeImpl scope,
      ActivityImpl activity) {
    if (Arrays.asList(configurationProperties.getIncludedActivities())
        .contains(ActivityType.CALL_ACTIVITY)) {
      var parentSpanIdElementParameter = createCallableElementParameter(
          tracingVariables.spanId().getName(), tracingVariables.parentSpanId().getName());

      var traceIdElementParameter = createCallableElementParameter(
          tracingVariables.traceId().getName(), tracingVariables.traceId().getName());

      var callActivityBehavior = (CallActivityBehavior) activity.getActivityBehavior();
      var callableElement = callActivityBehavior.getCallableElement();

      callableElement.addInput(parentSpanIdElementParameter);
      callableElement.addInput(traceIdElementParameter);
    }
  }

  private void addActivityListener(ActivityImpl activity, ActivityType activityType) {
    if (Arrays.asList(configurationProperties.getIncludedActivities())
        .contains(activityType)) {
      activity.setScope(true);
      activity.addBuiltInListener(ExecutionListener.EVENTNAME_START, activityListener);
      activity.addBuiltInListener(ExecutionListener.EVENTNAME_END, activityListener);
    }
  }

  private CallableElementParameter createCallableElementParameter(String source, String target) {
    var parentSpanIdElementParameter = new CallableElementParameter();
    parentSpanIdElementParameter.setTarget(target);

    var valueProvider = new ConstantValueProvider(source);
    parentSpanIdElementParameter.setSourceValueProvider(valueProvider);
    return parentSpanIdElementParameter;
  }
}
