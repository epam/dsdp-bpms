/*
 * Copyright 2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.engine.rabbitmq;

import com.epam.digital.data.platform.bpms.api.dto.ExternalTaskMessage;
import com.epam.digital.data.platform.bpms.engine.config.rabbitmq.ExternalTaskRabbitProperties;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.impl.bpmn.behavior.ExternalTaskActivityBehavior;
import org.camunda.bpm.engine.impl.cfg.TransactionState;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.core.variable.mapping.value.ParameterValueProvider;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.engine.impl.persistence.entity.ExternalTaskEntity;
import org.camunda.bpm.engine.impl.pvm.delegate.ActivityExecution;

/**
 * Camunda BPMN behavior override for external service tasks that integrates RabbitMQ push
 * notification. After the Camunda DB transaction commits, publishes an {@link ExternalTaskMessage}
 * directly via {@link ExternalTaskRabbitPublisher} (which carries a built-in
 * {@link org.springframework.core.retry.RetryTemplate}).
 *
 * <p>The notification is registered as a {@code TransactionState.COMMITTED} listener so that the
 * task is guaranteed to be visible in the DB before any worker receives and attempts to lock it.
 */
@Slf4j
public class RabbitMqExternalTaskActivityBehavior extends ExternalTaskActivityBehavior {

  private final ExternalTaskRabbitPublisher publisher;
  private final ExternalTaskRabbitProperties properties;

  public RabbitMqExternalTaskActivityBehavior(ParameterValueProvider topicName,
                                              ParameterValueProvider paramValueProvider,
                                              ExternalTaskRabbitPublisher publisher,
                                              ExternalTaskRabbitProperties properties) {
    super(topicName, paramValueProvider);
    this.publisher = publisher;
    this.properties = properties;
  }

  @Override
  public void execute(ActivityExecution execution) throws Exception {
    var executionEntity = (ExecutionEntity) execution;

    String topic = (String) topicNameValueProvider.getValue(executionEntity);

    if (!properties.getObservedTopics().isEmpty()
        && !properties.getObservedTopics().contains(topic)) {
      return;
    }

    var provider = Context.getProcessEngineConfiguration().getExternalTaskPriorityProvider();
    long priority = provider.determinePriority(executionEntity, this, null);
    var externalTask = ExternalTaskEntity.createAndInsert(executionEntity, topic, priority);
    var variables = execution.getVariables();
    var dto = ExternalTaskMessage.builder()
        .taskId(externalTask.getId())
        .activityId(externalTask.getActivityId())
        .topicName(externalTask.getTopicName())
        .processInstanceId(externalTask.getProcessInstanceId())
        .processDefinitionKey(externalTask.getProcessDefinitionKey())
        .priority(externalTask.getPriority())
        .variables(variables)
        .build();

    Context.getCommandContext()
        .getTransactionContext()
        .addTransactionListener(
            TransactionState.COMMITTED, commandContext -> publisher.publishExternalTaskAvailable(dto));

    log.debug("Scheduled RabbitMQ notification for external task: taskId={}, topic={}",
        externalTask.getId(), externalTask.getTopicName());
  }
}
