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

import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.BP_TRACE_ID_TAG;
import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.PROCESS_DEFINITION_ID_TAG;
import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.PROCESS_INSTANCE_ID_TAG;

import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import io.micrometer.tracing.Tracer;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.jspecify.annotations.NonNull;

/**
 * Base execution listener that add static baggage to current observation (process-instance id,
 * process-definition-id etc.) and defines methods for
 * {@link TracingExecutionListener#handleStartEvent(DelegateExecution) handling start event} and
 * {@link TracingExecutionListener#handleEndEvent(DelegateExecution) end event} of an execution
 * (process-instance or any activity).
 */
@RequiredArgsConstructor
public abstract class TracingExecutionListener implements ExecutionListener {

  protected final TracingVariablesAccessor tracingVariables;
  protected final Tracer tracer;

  @Override
  public void notify(@NonNull DelegateExecution execution) {
    baggageCurrentObservation(execution);

    switch (execution.getEventName()) {
      case EVENTNAME_START -> handleStartEvent(execution);
      case EVENTNAME_END -> handleEndEvent(execution);
      default -> {
        // No action for unsupported event names
      }
    }
  }

  protected Long getCurrentTimeNanos() {
    var instant = Instant.now();
    return TimeUnit.SECONDS.toNanos(instant.getEpochSecond()) + instant.getNano();
  }

  protected void baggageCurrentObservation(DelegateExecution execution) {
    var currentSpan = tracer.currentSpan();
    if (Objects.nonNull(currentSpan)) {
      currentSpan
          .tag(PROCESS_INSTANCE_ID_TAG, execution.getProcessInstanceId())
          .tag(PROCESS_DEFINITION_ID_TAG, execution.getProcessDefinitionId());
      tracingVariables.traceId().from(execution).getOptional().ifPresent(
          bpmTraceId -> currentSpan.tag(BP_TRACE_ID_TAG, bpmTraceId));
    }
  }

  /**
   * Method for handling start of an execution (process-instance or any activity). Is called by
   * {@link ExecutionListener#notify(DelegateExecution)} if {@link DelegateExecution#getEventName()}
   * is equal to {@link ExecutionListener#EVENTNAME_START}
   *
   * @param execution current execution to handle. Non-null.
   */
  protected abstract void handleStartEvent(@NonNull DelegateExecution execution);

  /**
   * Method for handling end of an execution (process-instance or any activity). Is called by
   * {@link ExecutionListener#notify(DelegateExecution)} if {@link DelegateExecution#getEventName()}
   * is equal to {@link ExecutionListener#EVENTNAME_END}
   *
   * @param execution current execution to handle. Non-null.
   */
  protected abstract void handleEndEvent(@NonNull DelegateExecution execution);
}
