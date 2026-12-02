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

package com.epam.digital.data.platform.bpms.extension.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.starter.audit.model.AuditEvent;
import com.epam.digital.data.platform.starter.audit.model.EventType;
import com.epam.digital.data.platform.starter.audit.service.AuditService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BpmsAuditFacadeTest {

  @Mock
  private AuditService auditService;
  @Mock
  private ExecutionEntity execution;
  @Mock
  private ProcessDefinitionEntity processDefinition;

  private BpmsAuditFacade facade;

  @BeforeEach
  void setUp() {
    facade = new BpmsAuditFacade(auditService, "test-app", Clock.fixed(Instant.EPOCH, ZoneId.of("UTC")));

    when(execution.getProcessDefinition()).thenReturn(processDefinition);
    when(processDefinition.getKey()).thenReturn("test-process");
    when(execution.getProcessDefinitionId()).thenReturn("test-process:1:id");
    when(execution.getProcessInstanceId()).thenReturn("proc-instance-id");
    when(execution.getCurrentActivityId()).thenReturn("activity-id");
    when(execution.getActivityInstanceId()).thenReturn("activity-instance-id");
    when(auditService.createContext(any(), any(), any(), any(), any(), any()))
        .thenReturn(new java.util.HashMap<>());
  }

  @Test
  void whenXUserContextPresent_thenUserInfoReadFromIt() {
    when(execution.getVariable("x_user_context")).thenReturn(
        Map.of("keycloakId", "user-keycloak-id", "userName", "john.doe"));

    facade.sendAuditEvent(
        "TEST_EVENT", "USER_ACTION", "READ", "AFTER", "SUCCESS",
        null, null, null, execution);

    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());

    var userInfo = captor.getValue().getUserInfo();
    assertThat(userInfo).isNotNull();
    assertThat(userInfo.getUserKeycloakId()).isEqualTo("user-keycloak-id");
    assertThat(userInfo.getUserName()).isEqualTo("john.doe");
  }

  @Test
  void whenOverrideParamsProvided_thenTheyTakePrecedence() {
    facade.sendAuditEvent(
        "TEST_EVENT", "USER_ACTION", "READ", "AFTER", "SUCCESS",
        null, "override-id", "override-name", execution);

    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());

    var userInfo = captor.getValue().getUserInfo();
    assertThat(userInfo).isNotNull();
    assertThat(userInfo.getUserKeycloakId()).isEqualTo("override-id");
    assertThat(userInfo.getUserName()).isEqualTo("override-name");
  }

  @Test
  void whenNoUserContext_thenUserInfoIsNull() {
    when(execution.getVariable("x_user_context")).thenReturn(null);

    facade.sendAuditEvent(
        "TEST_EVENT", "SYSTEM_EVENT", null, null, null,
        null, null, null, execution);

    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());

    assertThat(captor.getValue().getUserInfo()).isNull();
  }

  @Test
  void sourceInfoPopulatedFromExecution() {
    when(execution.getVariable("x_user_context")).thenReturn(null);

    facade.sendAuditEvent(
        "TEST_EVENT", "USER_ACTION", null, null, null,
        null, null, null, execution);

    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());

    var sourceInfo = captor.getValue().getSourceInfo();
    assertThat(sourceInfo).isNotNull();
    assertThat(sourceInfo.getBusinessProcess()).isEqualTo("test-process");
    assertThat(sourceInfo.getBusinessProcessDefinitionId()).isEqualTo("test-process:1:id");
    assertThat(sourceInfo.getBusinessProcessInstanceId()).isEqualTo("proc-instance-id");
    assertThat(sourceInfo.getBusinessActivity()).isEqualTo("activity-id");
    assertThat(sourceInfo.getBusinessActivityInstanceId()).isEqualTo("activity-instance-id");
  }

  @Test
  void auditMessageAddedToContext() {
    when(execution.getVariable("x_user_context")).thenReturn(null);
    var contextMap = new java.util.HashMap<String, Object>();
    when(auditService.createContext(any(), any(), any(), any(), any(), any()))
        .thenReturn(contextMap);

    facade.sendAuditEvent(
        "TEST_EVENT", "USER_ACTION", null, null, null,
        "some message", null, null, execution);

    assertThat(contextMap).containsEntry("auditMessage", "some message");
  }

  @Test
  void eventTypeAndNamePassedCorrectly() {
    when(execution.getVariable("x_user_context")).thenReturn(null);

    facade.sendAuditEvent(
        "MY_BUSINESS_EVENT", "SECURITY_EVENT", null, null, null,
        null, null, null, execution);

    var captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditService).sendAudit(captor.capture());

    assertThat(captor.getValue().getName()).isEqualTo("MY_BUSINESS_EVENT");
    assertThat(captor.getValue().getEventType()).isEqualTo(EventType.SECURITY_EVENT);
  }
}
