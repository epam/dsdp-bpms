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

package com.epam.digital.data.platform.bpms.engine.config.parse;

import com.epam.digital.data.platform.bpms.engine.config.rabbitmq.ExternalTaskRabbitProperties;
import com.epam.digital.data.platform.bpms.engine.rabbitmq.ExternalTaskRabbitPublisher;
import com.epam.digital.data.platform.bpms.engine.rabbitmq.RabbitMqExternalTaskActivityBehavior;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.ActivityTypes;
import org.camunda.bpm.engine.impl.HistoryTimeToLiveParser;
import org.camunda.bpm.engine.impl.bpmn.parser.BpmnParse;
import org.camunda.bpm.engine.impl.bpmn.parser.BpmnParser;
import org.camunda.bpm.engine.impl.core.variable.mapping.InputParameter;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.camunda.bpm.engine.impl.task.TaskDefinition;
import org.camunda.bpm.engine.impl.util.xml.Element;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The class represents an implementation of {@link BpmnParse} that is used for overriding default
 * camunda bpmn parsing for saving properties transient flag.
 */
@Slf4j
public class TransientBpmnParse extends BpmnParse {

  @Nullable
  private final ExternalTaskRabbitPublisher publisher;
  @Nullable
  private final ExternalTaskRabbitProperties properties;

  public TransientBpmnParse(BpmnParser parser) {
    this(parser, null, null);
  }

  public TransientBpmnParse(BpmnParser parser,
                            @Nullable ExternalTaskRabbitPublisher publisher,
                            @Nullable ExternalTaskRabbitProperties properties) {
    super(parser);
    this.publisher = publisher;
    this.properties = properties;
  }

  @Override
  protected void parseActivityInputOutput(Element activityElement, ActivityImpl activity) {
    super.parseActivityInputOutput(activityElement, activity);

    if (ActivityTypes.TASK_SERVICE.equals(activityElement.getTagName())
        && "external".equalsIgnoreCase(activityElement.attributeNS(CAMUNDA_BPMN_EXTENSIONS_NS, "type"))) {
      return;
    }

    var ioMapping = activity.getIoMapping();
    if (ioMapping == null) {
      return;
    }
    List<InputParameter> inputParameters = ioMapping.getInputParameters().stream()
        .map(inputParameter -> new TransientInputParameter(inputParameter.getName(),
            inputParameter.getValueProvider())).collect(Collectors.toList());
    ioMapping.setInputParameters(inputParameters);
  }

  @Override
  protected void parseUserTaskCustomExtensions(Element taskElement,
                                               ActivityImpl activity,
                                               TaskDefinition taskDefinition) {
    super.parseUserTaskCustomExtensions(taskElement, activity, taskDefinition);
    String assignee = taskElement.attributeNS(CAMUNDA_BPMN_EXTENSIONS_NS, ASSIGNEE_EXTENSION);
    if (Objects.nonNull(assignee) && assignee.isBlank()) {
      taskDefinition.setAssigneeExpression(null);
    }
  }

  @Override
  protected void validateAndSetHTTL(Element processElement,
                                    ProcessDefinitionEntity processDefinition, boolean skipEnforceTtl) {
    try {
      String processDefinitionKey = processDefinition.getKey();
      Integer historyTimeToLive = HistoryTimeToLiveParser.create()
          .parse(processElement, processDefinitionKey, skipEnforceTtl);
      processDefinition.setHistoryTimeToLive(historyTimeToLive);
    } catch (Exception e) {
      // set default httl if not set in the bpmn file
      log.warn("HTTL is not defined for process {}, fallback to default value: 180. Exception details: {}",
          processDefinition.getKey(), e);
      processDefinition.setHistoryTimeToLive(180);
    }
  }

  @Override
  protected void parseExternalServiceTask(ActivityImpl activity,
                                          Element serviceTaskElement,
                                          Element camundaPropertiesElement) {
    super.parseExternalServiceTask(activity, serviceTaskElement, camundaPropertiesElement);
    if (Objects.nonNull(publisher) && Objects.nonNull(properties)) {
      var topicNameProvider = parseTopic(serviceTaskElement, PROPERTYNAME_EXTERNAL_TASK_TOPIC);
      var priorityProvider = parsePriority(serviceTaskElement, PROPERTYNAME_TASK_PRIORITY);
      activity.setActivityBehavior(new RabbitMqExternalTaskActivityBehavior(topicNameProvider, priorityProvider,
          publisher, properties));
    }
  }
}
