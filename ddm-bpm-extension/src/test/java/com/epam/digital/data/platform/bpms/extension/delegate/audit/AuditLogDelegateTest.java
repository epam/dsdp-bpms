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

package com.epam.digital.data.platform.bpms.extension.delegate.audit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.bpms.extension.audit.BpmsAuditFacade;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuditLogDelegateTest {

  @InjectMocks
  private AuditLogDelegate delegate;

  @Mock
  private BpmsAuditFacade bpmsAuditFacade;
  @Mock
  private DelegateExecution execution;

  @Mock
  private NamedVariableAccessor<String> eventNameVar;
  @Mock
  private NamedVariableAccessor<String> eventTypeVar;
  @Mock
  private NamedVariableAccessor<String> actionVar;
  @Mock
  private NamedVariableAccessor<String> stepVar;
  @Mock
  private NamedVariableAccessor<String> resultVar;
  @Mock
  private NamedVariableAccessor<String> auditMessageVar;
  @Mock
  private NamedVariableAccessor<String> auditUserIdVar;
  @Mock
  private NamedVariableAccessor<String> auditUserNameVar;

  @Mock
  private NamedVariableReadAccessor<String> eventNameRead;
  @Mock
  private NamedVariableReadAccessor<String> eventTypeRead;
  @Mock
  private NamedVariableReadAccessor<String> actionRead;
  @Mock
  private NamedVariableReadAccessor<String> stepRead;
  @Mock
  private NamedVariableReadAccessor<String> resultRead;
  @Mock
  private NamedVariableReadAccessor<String> auditMessageRead;
  @Mock
  private NamedVariableReadAccessor<String> auditUserIdRead;
  @Mock
  private NamedVariableReadAccessor<String> auditUserNameRead;

  @BeforeEach
  void setUp() {
    ReflectionTestUtils.setField(delegate, "eventName", eventNameVar);
    ReflectionTestUtils.setField(delegate, "eventType", eventTypeVar);
    ReflectionTestUtils.setField(delegate, "action", actionVar);
    ReflectionTestUtils.setField(delegate, "step", stepVar);
    ReflectionTestUtils.setField(delegate, "result", resultVar);
    ReflectionTestUtils.setField(delegate, "auditMessage", auditMessageVar);
    ReflectionTestUtils.setField(delegate, "auditUserId", auditUserIdVar);
    ReflectionTestUtils.setField(delegate, "auditUserName", auditUserNameVar);

    doReturn(eventNameRead).when(eventNameVar).from(execution);
    doReturn(eventTypeRead).when(eventTypeVar).from(execution);
    doReturn(actionRead).when(actionVar).from(execution);
    doReturn(stepRead).when(stepVar).from(execution);
    doReturn(resultRead).when(resultVar).from(execution);
    doReturn(auditMessageRead).when(auditMessageVar).from(execution);
    doReturn(auditUserIdRead).when(auditUserIdVar).from(execution);
    doReturn(auditUserNameRead).when(auditUserNameVar).from(execution);
  }

  @Test
  void allParametersPassedToFacade() {
    when(eventNameRead.getOrThrow()).thenReturn("TEST_EVENT");
    when(eventTypeRead.getOrThrow()).thenReturn("USER_ACTION");
    when(actionRead.get()).thenReturn("READ");
    when(stepRead.get()).thenReturn("AFTER");
    when(resultRead.get()).thenReturn("SUCCESS");
    when(auditMessageRead.get()).thenReturn("some message");
    when(auditUserIdRead.get()).thenReturn("user-id");
    when(auditUserNameRead.get()).thenReturn("user-name");

    delegate.executeInternal(execution);

    verify(bpmsAuditFacade).sendAuditEvent(
        "TEST_EVENT", "USER_ACTION", "READ", "AFTER", "SUCCESS",
        "some message", "user-id", "user-name", execution);
  }

  @Test
  void optionalParamsNullDoesNotCauseNpe() {
    when(eventNameRead.getOrThrow()).thenReturn("TEST_EVENT");
    when(eventTypeRead.getOrThrow()).thenReturn("SYSTEM_EVENT");
    when(actionRead.get()).thenReturn(null);
    when(stepRead.get()).thenReturn(null);
    when(resultRead.get()).thenReturn(null);
    when(auditMessageRead.get()).thenReturn(null);
    when(auditUserIdRead.get()).thenReturn(null);
    when(auditUserNameRead.get()).thenReturn(null);

    assertDoesNotThrow(() -> delegate.executeInternal(execution));

    verify(bpmsAuditFacade).sendAuditEvent(
        "TEST_EVENT", "SYSTEM_EVENT", null, null, null, null, null, null, execution);
  }
}
