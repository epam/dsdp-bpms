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
package com.epam.digital.data.platform.bpm.observation.tracing.engine.listener;


import static io.opentelemetry.api.common.AttributeKey.stringKey;
import java.security.SecureRandom;
import java.util.Objects;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.springframework.lang.NonNull;
import com.epam.digital.data.platform.bpm.observation.tracing.Constants;
import com.epam.digital.data.platform.bpm.observation.tracing.DdmSpanData;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.processor.DdmBpmSpanDataPublisher;
import io.micrometer.tracing.Tracer;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.IdGenerator;
import lombok.extern.slf4j.Slf4j;

/**
 * Base class for handling process-instances tracing.
 * <p>
 * Uses a variables scope of a process-instance to store the process-instance tracing data.
 */
@Slf4j
public class TracingProcessInstanceListener extends TracingExecutionListener {

  private final double samplingProbability;
  private final SecureRandom random;

  private final DdmBpmSpanDataPublisher spanPublisher;
  private final String serviceName;

  public TracingProcessInstanceListener(
      DdmBpmSpanDataPublisher spanPublisher, 
      TracingVariablesAccessor tracingVariables,
      Tracer tracer, 
      String serviceName, 
      double samplingProbability) {
    super(tracingVariables, tracer);
    this.spanPublisher = spanPublisher;
    this.random = new SecureRandom();
    this.serviceName = serviceName;
    this.samplingProbability = samplingProbability;
  }

  @Override
  protected void handleStartEvent(@NonNull DelegateExecution execution) {
    if (isProcessInstanceDoNotNeededToBeSampled(execution)) {
      return;
    }

    log.info("Start business process {}", execution.getProcessInstanceId());
    var traceId = tracingVariables.traceId().from(execution)
        .getOrDefault(IdGenerator.random().generateTraceId());
    var spanId = IdGenerator.random().generateSpanId();
    var startTime = getCurrentTimeNanos();
    tracingVariables.traceId().on(execution).set(traceId);
    tracingVariables.spanId().on(execution).set(spanId);
    tracingVariables.processStartTime().on(execution).set(startTime);
    log.trace(
        "Tracing variables for process-instance {} are set: traceId={}, spanId={}, startTime={}",
        execution.getProcessInstanceId(), traceId, spanId, startTime);
  }

  @Override
  protected void handleEndEvent(@NonNull DelegateExecution execution) {
    log.trace("End event for process-instance {} started", execution.getProcessInstanceId());
    var traceId = tracingVariables.traceId().from(execution).getOptional();
    var spanId = tracingVariables.spanId().from(execution).getOptional();
    var startTime = tracingVariables.processStartTime().from(execution).getOptional();
    if (traceId.isEmpty() || spanId.isEmpty() || startTime.isEmpty()) {
      log.trace(
          "At least one of the tracing variables for process-instance {} not found. Skipping reporting span...",
          execution.getProcessInstanceId());
      return;
    }

    var executionEntity = (ExecutionEntity) execution;
    var processDefinitionKey = executionEntity.getProcessDefinition().getKey();
    var processDefinitionId = executionEntity.getProcessDefinition().getId();
    var processInstanceId = execution.getProcessInstanceId();

    var spanTags = Attributes.builder()
        .put(Constants.PROCESS_INSTANCE_ID_TAG, processInstanceId)
        .put(Constants.PROCESS_DEFINITION_KEY_TAG, processDefinitionKey)
        .put(Constants.PROCESS_DEFINITION_ID_TAG, processDefinitionId)
        .build();

    var parentSpanId = tracingVariables.parentSpanId().from(execution).get();
    var spanData = DdmSpanData.builder()
        .name(String.format("bp %s", processDefinitionKey))
        .traceId(traceId.get())
        .spanId(spanId.get())
        .parentSpanId(parentSpanId)
        .attributes(spanTags)
        .startEpochNanos(startTime.get())
        .endEpochNanos(getCurrentTimeNanos())
        .resource(Resource.getDefault()
            .merge(Resource.create(Attributes.of(stringKey("service.name"), serviceName))))
        .build();
    
    this.spanPublisher.publishSpanData(spanData);
    log.info("Finish business process {}", processInstanceId);
  }

  private boolean isProcessInstanceDoNotNeededToBeSampled(DelegateExecution execution) {
    if (tracingVariables.traceId().from(execution).getOptional().isPresent()) {
      return false;
    }
    var currentSpan = tracer.currentSpan();
    if (Objects.nonNull(currentSpan)) {
      return !currentSpan.context().sampled();
    }
    return random.nextDouble() >= samplingProbability;
  }
}
