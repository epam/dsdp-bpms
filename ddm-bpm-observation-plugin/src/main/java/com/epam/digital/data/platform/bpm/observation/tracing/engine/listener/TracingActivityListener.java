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

import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.ACTIVITY_ID_TAG;
import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.ACTIVITY_INSTANCE_ID_TAG;
import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.PROCESS_DEFINITION_ID_TAG;
import static com.epam.digital.data.platform.bpm.observation.tracing.Constants.PROCESS_INSTANCE_ID_TAG;
import static io.opentelemetry.api.common.AttributeKey.stringKey;

import com.epam.digital.data.platform.bpm.observation.tracing.DdmSpanData;
import com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor.TracingVariablesAccessor;
import com.epam.digital.data.platform.bpm.observation.tracing.engine.parsing.TracingBpmnParseListener;
import com.epam.digital.data.platform.bpm.observation.tracing.processor.DdmBpmSpanDataPublisher;
import io.micrometer.tracing.Tracer;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.IdGenerator;
import io.opentelemetry.sdk.trace.data.LinkData;
import io.opentelemetry.sdk.trace.data.SpanData;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.DelegateListener;
import org.camunda.bpm.model.bpmn.instance.UserTask;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Base class for handling tracing of business-process activities that have own variable scope. As
 * not all activities have own variable scope it's required to set
 * {@link org.camunda.bpm.engine.impl.pvm.process.ActivityImpl#setScope(boolean) the scope} to an
 * activity when adding listener to it.
 * <p>
 * Uses a variables scope of an activity to store tracing data of the activity.
 *
 * @see TracingBpmnParseListener
 * @see org.camunda.bpm.engine.impl.pvm.process.ActivityImpl#setScope(boolean)
 * @see org.camunda.bpm.engine.impl.pvm.process.ActivityImpl#addBuiltInListener(String,
 * DelegateListener)
 */
@Slf4j
public class TracingActivityListener extends TracingExecutionListener {

  private static final Pattern EXTERNAL_TASK_REGEX = Pattern.compile(
      ".+/external-task/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/(complete|failure|bpmnError)");

  private final String serviceName;
  private final DdmBpmSpanDataPublisher spanPublisher;

  public TracingActivityListener(DdmBpmSpanDataPublisher spanPublisher, TracingVariablesAccessor tracingVariables,
      Tracer tracer, String serviceName) {
    super(tracingVariables, tracer);
    this.spanPublisher = spanPublisher;
    this.serviceName = serviceName;
  }

  @Override
  protected void handleStartEvent(@NonNull DelegateExecution execution) {
    if (isScopeTracingAlreadyStarted(execution)) {
      log.trace("Current scope already is traced.");
      return;
    }
    var activityId = execution.getCurrentActivityId();
    var activityStartTime = getCurrentTimeNanos();
    log.info("Start activity {} for bp {}", activityId, execution.getProcessInstanceId());
    // get current spanId that is parent to current activity
    var parentSpanId = tracingVariables.spanId().from(execution).getOptional();
    if (parentSpanId.isEmpty()) {
      log.trace("No parent span found. Skipping setting local tracing variables...");
      return;
    }

    var spanId = IdGenerator.random().generateSpanId();
    tracingVariables.spanId().on(execution).setLocal(spanId);
    tracingVariables.parentSpanId().on(execution).setLocal(parentSpanId.get());
    tracingVariables.activityStartTime(activityId).on(execution).setLocal(activityStartTime);
    log.trace(
        "Activity {} local tracing variables are set: spanId={}, parentSpanId={}, startTime={}",
        activityId, spanId, parentSpanId, activityStartTime);
  }

  @Override
  protected void handleEndEvent(@NonNull DelegateExecution execution) {
    log.trace("End event for activity {} in process-instance {} started",
        execution.getCurrentActivityId(), execution.getProcessInstanceId());
    var bpmnSpanData = createBpmnSpanData(execution);
    if (Objects.isNull(bpmnSpanData)) {
      return;
    }

    var spans = new ArrayList<SpanData>();
    spans.add(bpmnSpanData);
    if (isHttpRequest() && isNotExternalTaskRequest() && isNotUserTask(execution)) {
      log.trace("Detected user http request. Creating duplicate span data for request trace.");
      spans.add(createHttpSpanData(bpmnSpanData));
    }

    resetTracingVariables(execution);
    spans.forEach(spanPublisher::publishSpanData);
  }

  private boolean isScopeTracingAlreadyStarted(DelegateExecution execution) {
    return tracingVariables.parentSpanId().from(execution).getLocalOptional().isPresent();
  }

  private static Attributes createSpanTags(DelegateExecution execution) {
    return Attributes.builder()
        .put(PROCESS_INSTANCE_ID_TAG, execution.getProcessInstanceId())
        .put(PROCESS_DEFINITION_ID_TAG, execution.getProcessDefinitionId())
        .put(ACTIVITY_ID_TAG, execution.getCurrentActivityId())
        .put(ACTIVITY_INSTANCE_ID_TAG, execution.getActivityInstanceId())
        .build();
  }

  protected DdmSpanData createBpmnSpanData(DelegateExecution execution) {
    var activityId = execution.getCurrentActivityId();
    log.trace("Creating bpmn span data for activity {} started.", activityId);
    log.trace("Creating bpmn span data for activity {} started.", activityId);

    var traceId = tracingVariables.traceId().from(execution).getOptional();
    var parentSpanId = tracingVariables.parentSpanId().from(execution).getOptional();
    var spanId = tracingVariables.spanId().from(execution).getOptional();
    var startTime = tracingVariables.activityStartTime(activityId).from(execution).getOptional();
    if (traceId.isEmpty() || spanId.isEmpty() || parentSpanId.isEmpty() || startTime.isEmpty()) {
      log.trace(
          "At least one of the tracing variables for activity {} not found. Skipping reporting span...",
          activityId);
      return null;
    }

    var spanData = DdmSpanData.builder()
        .name(String.format("activity %s", activityId))
        .traceId(traceId.get())
        .spanId(spanId.get())
        .parentSpanId(parentSpanId.get())
        .attributes(createSpanTags(execution))
        .startEpochNanos(startTime.get())
        .endEpochNanos(getCurrentTimeNanos())
        .resource(Resource.getDefault()
            .merge(Resource.create(Attributes.of(stringKey("service.name"), serviceName))))
        .build();
    log.trace("Bpmn span data for activity {} created: {}", activityId, spanData);
    return spanData;
  }

  private static boolean isHttpRequest() {
    return getCurrentHttpRequest().isPresent();
  }

  private static Optional<HttpServletRequest> getCurrentHttpRequest() {
    return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
        .filter(ServletRequestAttributes.class::isInstance)
        .map(ServletRequestAttributes.class::cast)
        .map(ServletRequestAttributes::getRequest);
  }

  private static boolean isNotExternalTaskRequest() {
    var requestOptional = getCurrentHttpRequest();
    if (requestOptional.isEmpty()) {
      return true;
    }

    var request = requestOptional.get();
    return !EXTERNAL_TASK_REGEX.matcher(request.getRequestURI()).matches();
  }

  private static boolean isNotUserTask(DelegateExecution execution) {
    return !(execution.getBpmnModelElementInstance() instanceof UserTask);
  }

  private DdmSpanData createHttpSpanData(DdmSpanData ddmSpanData) {
    var links = List.of(LinkData.create(ddmSpanData.getSpanContext()));

    return DdmSpanData.builder()
        .name(ddmSpanData.getName())
        .traceId(MDC.get("traceId"))
        .spanId(ddmSpanData.getSpanId())
        .parentSpanId(MDC.get("spanId"))
        .attributes(ddmSpanData.getAttributes())
        .startEpochNanos(ddmSpanData.getStartEpochNanos())
        .endEpochNanos(getCurrentTimeNanos())
        .links(links)
        .resource(Resource.getDefault()
            .merge(Resource.create(Attributes.of(stringKey("service.name"), serviceName))))
        .build();
  }

  private void resetTracingVariables(DelegateExecution execution) {
    tracingVariables.parentSpanId().on(execution).removeLocal();
    tracingVariables.spanId().on(execution).removeLocal();
    tracingVariables.activityStartTime(execution.getCurrentActivityId()).on(execution)
        .removeLocal();
  }
}
