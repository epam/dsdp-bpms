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

package com.epam.digital.data.platform.bpms.extension.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

import java.util.Map;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AuditLogDelegateIT extends BaseIT {

  @Test
  @Deployment(resources = "bpmn/delegate/testAuditLogDelegate.bpmn")
  void shouldSendAuditEventWithCorrectParameters() {
    var keycloakId = "test-keycloak-id";
    var userName = "testuser";
    var xUserContext = Map.of("keycloakId", keycloakId, "userName", userName);

    doNothing().when(bpmsAuditFacade).sendAuditEvent(
        any(), any(), any(), any(), any(), any(), any(), any(), any());

    var processInstance = runtimeService.startProcessInstanceByKey(
        "testAuditLogDelegate_key",
        Map.of("x_user_context", xUserContext));

    assertThat(processInstance.isEnded()).isTrue();

    var executionCaptor = ArgumentCaptor.forClass(DelegateExecution.class);
    verify(bpmsAuditFacade).sendAuditEvent(
        eq("TEST_EVENT"),
        eq("USER_ACTION"),
        isNull(),
        eq("AFTER"),
        eq("SUCCESS"),
        isNull(),
        isNull(),
        isNull(),
        executionCaptor.capture());

    assertThat(executionCaptor.getValue().getProcessInstanceId())
        .isEqualTo(processInstance.getId());
  }
}
