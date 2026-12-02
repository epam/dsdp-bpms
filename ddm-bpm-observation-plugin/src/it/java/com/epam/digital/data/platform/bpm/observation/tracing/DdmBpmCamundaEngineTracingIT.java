/*
 * Copyright 2024-2025 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.epam.digital.data.platform.bpm.observation.tracing;

import static org.awaitility.Awaitility.await;

import com.epam.digital.data.platform.bpm.observation.BaseIT;
import com.epam.digital.data.platform.bpm.observation.tracing.exporter.TestSpanExporter;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.ProcessEngine;
import org.camunda.bpm.engine.rest.dto.runtime.ProcessInstanceDto;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.test.Deployment;
import org.camunda.bpm.engine.test.assertions.bpmn.BpmnAwareTests;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpRequest.BodyPublishers;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

class DdmBpmCamundaEngineTracingIT extends BaseIT {

  private static final String TRACE_HEADER = "X-TRACING-TRACE-ID";
  private static final String SPAN_HEADER = "X-TRACING-SPAN-ID";
  private static final String TIME_HEADER = "X-TRACING-START-TIME";

  private static final String PRP_NAME = "name";
  private static final String PRP_TRACE_ID = "traceId";
  private static final String PRP_PARENT_SPAN_ID = "parentSpanId";
  private static final String PRP_SPAN_ID = "spanId";
  private static final String PRP_START_EPOCH = "startEpochNanos";

  private static final String PREFIX_ACTIVITY = "activity ";
  private static final String PREFIX_BP = "bp ";

  private final ProcessEngine processEngine;
  private final TestSpanExporter testSpanExporter;
  private final ObjectMapper objectMapper;

  @Autowired
  DdmBpmCamundaEngineTracingIT(ProcessEngine processEngine,
                               TestSpanExporter testSpanExporter,
                               ObjectMapper objectMapper) {
    super();
    this.processEngine = processEngine;
    this.testSpanExporter = testSpanExporter;
    this.objectMapper = objectMapper;
  }

  @AfterEach
  void cleanUp() {
    testSpanExporter.clearSpans();
  }

  @ParameterizedTest
  @CsvSource({"bp_with_script_task,Activity_ScriptTask",
      "bp_with_service_task,Activity_ServiceTask", "bp_with_throw_event,Event_ThrowEvent",
      "bp_with_send_task,Activity_SendTask", "bp_with_business_rule_task,Activity_BusinessRuleTask",
      "bp_with_manual_task,Activity_ManualTask", "bp_with_throw_message_event,Event_ThrowMessage",
      "bp_with_throw_link_event,Event_CatchLink", "bp_with_throw_signal_event,Event_ThrowSignal",
      "bp_with_throw_compensation_event,Event_ThrowCompensation",
      "bp_with_throw_escalation_event,Event_ThrowEscalation"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  void testActivityBpTracing(String processDefinitionKey, String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, p -> {
    });

    var allBpSpans = getBpSpans(2);

    Assertions.assertThat(allBpSpans).hasSize(2);
    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId());
    Assertions.assertThat(allBpSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({"bp_with_receive_task,Activity_ReceiveTask",
      "bp_with_catch_message_event,Event_CatchMessage"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  void testMessageReceiveBpTracing(String processDefinitionKey, String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, processInstance ->
        BpmnAwareTests.runtimeService().correlateMessage("receiveMessage"));

    var allBpSpans = getBpSpans(2);

    Assertions.assertThat(allBpSpans).hasSize(2);
    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId());
    Assertions.assertThat(allBpSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({"bp_with_timer_event,Event_TimerEvent",
      "bp_with_async_script_task,Activity_AsyncScriptTask"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  void testJobBpTracing(String processDefinitionKey, String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, processInstance -> {
      BpmnAwareTests.assertThat(processInstance).isNotEnded();
      var job = BpmnAwareTests.job();
      BpmnAwareTests.managementService().executeJob(job.getId());
    });

    var allBpSpans = getBpSpans(2);

    Assertions.assertThat(allBpSpans).hasSize(2);
    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId());
    Assertions.assertThat(allBpSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({"bp_with_user_task,Activity_UserTask",})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  void testUserTaskBpTracing(String processDefinitionKey, String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, processInstance -> {
      BpmnAwareTests.assertThat(processInstance).isNotEnded();
      var task = BpmnAwareTests.task();
      BpmnAwareTests.taskService().complete(task.getId());
    });

    var allBpSpans = getBpSpans(2);

    Assertions.assertThat(allBpSpans).hasSize(2);
    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId());
    Assertions.assertThat(allBpSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({
      "bp_with_sub_process_expanded,activity Activity_SubProcessExpanded,Activity_ScriptTaskInSubProcessExpanded",
      "bp_with_sub_process_collapsed,activity Activity_SubProcessCollapsed,Activity_ScriptTaskInSubProcessCollapsed",
      "bp_with_call_activity,bp bp_with_script_task,Activity_ScriptTask"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  void testSubProcessTracing(String processDefinitionKey, String subProcessActivityId,
                             String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, p -> {
    });

    var actualSpans = getBpSpans(3);
    Assertions.assertThat(actualSpans).hasSize(3);
    var subProcessSpanId = actualSpans.get(1).getSpanId();
    Assertions.assertThat(actualSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, subProcessSpanId);
    Assertions.assertThat(actualSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, subProcessActivityId)
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, subProcessSpanId);
    Assertions.assertThat(actualSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({"bp_with_script_task,Activity_ScriptTask",
      "bp_with_service_task,Activity_ServiceTask", "bp_with_throw_event,Event_ThrowEvent",
      "bp_with_send_task,Activity_SendTask", "bp_with_business_rule_task,Activity_BusinessRuleTask",
      "bp_with_manual_task,Activity_ManualTask", "bp_with_throw_message_event,Event_ThrowMessage",
      "bp_with_throw_link_event,Event_CatchLink", "bp_with_throw_signal_event,Event_ThrowSignal",
      "bp_with_throw_compensation_event,Event_ThrowCompensation",
      "bp_with_throw_escalation_event,Event_ThrowEscalation"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testActivityBpTracingWithHttpRequest(String processDefinitionKey, String activityId) {
    var processInstanceId = startProcessInstanceByHttp(processDefinitionKey);

    var historyService = processEngine.getHistoryService();
    var variables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstanceId).list();
    Assertions.assertThat(variables).hasSize(3);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    var allBpSpans = getBpSpans(3);

    Assertions.assertThat(allBpSpans).hasSize(3);

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, spanId);
    Assertions.assertThat(allBpSpans.get(1)).hasFieldOrPropertyWithValue(PRP_NAME,
        activityProp(activityId));
    Assertions.assertThat(allBpSpans.get(1).getAttributes().asMap())
        .containsEntry(AttributeKey.stringKey("camunda.bpm.activity-id"), activityId).containsEntry(
            AttributeKey.stringKey("camunda.bpm.process-instance-id"), processInstanceId);
    Assertions.assertThat(allBpSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, spanId)
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, startTime);
  }

  @ParameterizedTest
  @CsvSource({"bp_with_receive_task,Activity_ReceiveTask",
      "bp_with_catch_message_event,Event_CatchMessage"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testMessageReceiveBpTracingWithHttpRequest(String processDefinitionKey, String activityId) {
    var processInstanceId = startProcessInstanceByHttp(processDefinitionKey);

    var response = sendPost("/api/message",
        BodyPublishers.ofString("{\"messageName\":\"receiveMessage\"}"), createHeaders());
    Assertions.assertThat(HttpStatus.valueOf(response.statusCode()).is2xxSuccessful()).isTrue();

    var historyService = processEngine.getHistoryService();
    var variables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstanceId).list();
    Assertions.assertThat(variables).hasSize(3);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    var allBpSpans = getBpSpans(3);

    Assertions.assertThat(allBpSpans).hasSize(3);

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, spanId);
    Assertions.assertThat(allBpSpans.get(1)).hasFieldOrPropertyWithValue(PRP_NAME,
        activityProp(activityId));
    Assertions.assertThat(allBpSpans.get(1).getAttributes().asMap())
        .containsEntry(AttributeKey.stringKey("camunda.bpm.activity-id"), activityId).containsEntry(
            AttributeKey.stringKey("camunda.bpm.process-instance-id"), processInstanceId);
    Assertions.assertThat(allBpSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, spanId)
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, startTime);
  }

  @ParameterizedTest
  @CsvSource({"bp_with_timer_event,Event_TimerEvent",
      "bp_with_async_script_task,Activity_AsyncScriptTask"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testJobBpTracingWithHttpRequest(String processDefinitionKey, String activityId) {
    var processInstanceId = startProcessInstanceByHttp(processDefinitionKey);

    var job = processEngine.getManagementService().createJobQuery()
        .processInstanceId(processInstanceId).singleResult();

    var response = sendPost(String.format("/api/job/%s/execute", job.getId()),
        BodyPublishers.noBody(), createHeaders());
    Assertions.assertThat(HttpStatus.valueOf(response.statusCode()).is2xxSuccessful()).isTrue();

    var historyService = processEngine.getHistoryService();
    var variables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstanceId).list();
    Assertions.assertThat(variables).hasSize(3);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    var allBpSpans = getBpSpans(3);

    Assertions.assertThat(allBpSpans).hasSize(3);

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, spanId);
    Assertions.assertThat(allBpSpans.get(1)).hasFieldOrPropertyWithValue(PRP_NAME,
        activityProp(activityId));
    Assertions.assertThat(allBpSpans.get(1).getAttributes().asMap())
        .containsEntry(AttributeKey.stringKey("camunda.bpm.activity-id"), activityId).containsEntry(
            AttributeKey.stringKey("camunda.bpm.process-instance-id"), processInstanceId);
    Assertions.assertThat(allBpSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, spanId)
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, startTime);
  }

  @ParameterizedTest
  @CsvSource({"bp_with_user_task,Activity_UserTask",})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testUserTaskBpTracingWithHttp(String processDefinitionKey, String activityId) {

    var trace = startAndValidateBP(processDefinitionKey, processInstance -> {
      BpmnAwareTests.assertThat(processInstance).isNotEnded();
      var task = BpmnAwareTests.task();
      var response = sendPost(String.format("/api/task/%s/complete", task.getId()),
          BodyPublishers.ofString("{}"), createHeaders());
      Assertions.assertThat(HttpStatus.valueOf(response.statusCode()).is2xxSuccessful());
    });

    var allBpSpans = getBpSpans(2);

    Assertions.assertThat(allBpSpans).hasSize(2);

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, trace.spanId());
    Assertions.assertThat(allBpSpans.get(1))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, trace.traceId())
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, trace.spanId())
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, trace.startTime());
  }

  @ParameterizedTest
  @CsvSource({
      "bp_with_sub_process_expanded,activity Activity_SubProcessExpanded,Activity_ScriptTaskInSubProcessExpanded",
      "bp_with_sub_process_collapsed,activity Activity_SubProcessCollapsed,Activity_ScriptTaskInSubProcessCollapsed"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testSubProcessTracingWithHttp(String processDefinitionKey, String subProcessActivityId,
                                     String activityId) {

    var processInstanceId = startProcessInstanceByHttp(processDefinitionKey);

    var historyService = processEngine.getHistoryService();
    var variables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstanceId).list();
    Assertions.assertThat(variables).hasSize(3);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    var allBpSpans = getBpSpans(5);

    Assertions.assertThat(allBpSpans).hasSize(5);

    var subProcessSpanId = allBpSpans.get(2).getSpanId();

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, subProcessSpanId);
    Assertions.assertThat(allBpSpans.get(1)).hasFieldOrPropertyWithValue(PRP_NAME,
        activityProp(activityId));
    Assertions.assertThat(allBpSpans.get(1).getAttributes().asMap())
        .containsEntry(AttributeKey.stringKey("camunda.bpm.activity-id"), activityId).containsEntry(
            AttributeKey.stringKey("camunda.bpm.process-instance-id"), processInstanceId);
    Assertions.assertThat(allBpSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, subProcessActivityId)
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, spanId);
    Assertions.assertThat(allBpSpans.get(3)).hasFieldOrPropertyWithValue(PRP_NAME,
        subProcessActivityId);
    Assertions.assertThat(allBpSpans.get(4))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, spanId)
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, startTime);
  }

  @ParameterizedTest
  @CsvSource({"bp_with_call_activity,bp bp_with_script_task,Activity_ScriptTask"})
  @Deployment(resources = "bpmn/test-business-processes.bpmn")
  @SneakyThrows
  void testCallActivityTracingWithHttp(String processDefinitionKey, String subProcessActivityId,
                                       String activityId) {
    var processInstanceId = startProcessInstanceByHttp(processDefinitionKey);

    var historyService = processEngine.getHistoryService();
    var variables = historyService.createHistoricVariableInstanceQuery()
        .processInstanceId(processInstanceId).list();
    Assertions.assertThat(variables).hasSize(3);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    var allBpSpans = getBpSpans(4);

    Assertions.assertThat(allBpSpans).hasSize(4);

    var subProcessSpanId = allBpSpans.get(2).getSpanId();

    Assertions.assertThat(allBpSpans.get(0))
        .hasFieldOrPropertyWithValue(PRP_NAME, activityProp(activityId))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, subProcessSpanId);
    Assertions.assertThat(allBpSpans.get(1)).hasFieldOrPropertyWithValue(PRP_NAME,
        activityProp(activityId));
    Assertions.assertThat(allBpSpans.get(1).getAttributes().asMap())
        .containsEntry(AttributeKey.stringKey("camunda.bpm.activity-id"), activityId);
    Assertions.assertThat(allBpSpans.get(2))
        .hasFieldOrPropertyWithValue(PRP_NAME, subProcessActivityId)
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, spanId);
    Assertions.assertThat(allBpSpans.get(3))
        .hasFieldOrPropertyWithValue(PRP_NAME, bpProp(processDefinitionKey))
        .hasFieldOrPropertyWithValue(PRP_TRACE_ID, traceId)
        .hasFieldOrPropertyWithValue(PRP_PARENT_SPAN_ID, null)
        .hasFieldOrPropertyWithValue(PRP_SPAN_ID, spanId)
        .hasFieldOrPropertyWithValue(PRP_START_EPOCH, startTime);
  }

  private <T> T getVariable(String processInstanceId, String variableName, Class<T> clazz) {
    var result = processEngine.getHistoryService().createHistoricVariableInstanceQuery()
        .variableName(variableName).processInstanceId(processInstanceId).singleResult().getValue();
    return clazz.cast(result);
  }

  private String getStrVariable(String processInstanceId, String variableName) {
    return getVariable(processInstanceId, variableName, String.class);
  }

  private Long getLongVariable(String processInstanceId, String variableName) {
    return getVariable(processInstanceId, variableName, Long.class);
  }

  @SneakyThrows
  private String generateJWT(LocalDateTime expirationDateTime) {
    var key = new ECKeyGenerator(Curve.P_256).keyID(UUID.randomUUID().toString()).generate();

    var header = new JWSHeader.Builder(JWSAlgorithm.ES256).type(JOSEObjectType.JWT)
        .keyID(key.getKeyID()).build();
    var payload = new JWTClaimsSet.Builder().issuer("http://keycloak:8080").subject("admin_user")
        .claim("preferred_username", "camunda")
        .claim("realm_access", Map.of("roles", List.of("camunda-admin")))
        .expirationTime(Date.from(expirationDateTime.toInstant(ZoneOffset.UTC))).build();

    var signedJWT = new SignedJWT(header, payload);
    signedJWT.sign(new ECDSASigner(key.toECPrivateKey()));
    return signedJWT.serialize();
  }

  private Iterable<Pair<String, String>> createHeaders() {
    return List.of(Pair.of("X-Access-Token", generateJWT(LocalDateTime.now().plusMinutes(5))),
        Pair.of("Content-Type", "application/json"));
  }

  private Trace startAndValidateBP(String processDefinitionKey,
                                   Consumer<ProcessInstance> validator) {
    var runtimeService = processEngine.getRuntimeService();
    var processInstance = runtimeService.startProcessInstanceByKey(processDefinitionKey);
    var processInstanceId = processInstance.getProcessInstanceId();

    validator.accept(processInstance);

    BpmnAwareTests.assertThat(processInstance).isEnded().variables().containsOnlyKeys(TRACE_HEADER,
        SPAN_HEADER, TIME_HEADER);

    String traceId = getStrVariable(processInstanceId, TRACE_HEADER);
    String spanId = getStrVariable(processInstanceId, SPAN_HEADER);
    Long startTime = getLongVariable(processInstanceId, TIME_HEADER);

    return new Trace(traceId, spanId, startTime);
  }

  private String startProcessInstanceByHttp(String processDefinitionKey) {
    var response =
        sendPost(String.format("/api/process-definition/key/%s/start", processDefinitionKey),
            BodyPublishers.ofString("{}"), createHeaders());
    Assertions.assertThat(HttpStatus.valueOf(response.statusCode()).is2xxSuccessful()).isTrue();
    var processInstanceString = response.body();
    var processInstanceDto =
        objectMapper.readValue(processInstanceString, ProcessInstanceDto.class);
    return processInstanceDto.getId();
  }

  private List<SpanData> getBpSpans(int expectedCount) {
    return await().alias("business-process spans to be exported")
        .atMost(Duration.ofSeconds(10))
        .until(() -> testSpanExporter.getAllSpans().stream()
                .filter(span -> span.getName().startsWith(PREFIX_BP)
                    || span.getName().startsWith(PREFIX_ACTIVITY))
                .toList(),
            spans -> spans.size() == expectedCount);
  }

  private static String activityProp(String activityId) {
    return StringUtils.join(PREFIX_ACTIVITY, activityId);
  }

  private static String bpProp(String processDefinitionKey) {
    return StringUtils.join(PREFIX_BP, processDefinitionKey);
  }

}
