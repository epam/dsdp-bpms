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

import com.epam.digital.data.platform.bpms.extension.audit.BpmsAuditFacade;
import com.epam.digital.data.platform.bpms.spi.api.delegate.BaseJavaDelegate;
import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * {@link JavaDelegate} that emits an audit event from a BPMN service task by delegating to
 * {@link BpmsAuditFacade}.
 *
 * <p>All audit parameters are read from BPMN process variables via {@link SystemVariable}.
 * {@code eventName} and {@code eventType} are required; all other inputs are optional and default
 * to {@code null} when absent.
 *
 * <p>For HTTP-triggered tasks, user identity is resolved automatically from the security context
 * inside {@link BpmsAuditFacade}. For system-triggered tasks (timers, messages), the caller must
 * set {@code auditUserId} and {@code auditUserName} explicitly (e.g.
 * {@code ${x_user_context.keycloakId}}).
 */
@Component(AuditLogDelegate.DELEGATE_NAME)
@RequiredArgsConstructor
public class AuditLogDelegate extends BaseJavaDelegate {

  public static final String DELEGATE_NAME = "auditLogDelegate";

  @SystemVariable(name = "eventName")
  private NamedVariableAccessor<String> eventName;

  @SystemVariable(name = "eventType")
  private NamedVariableAccessor<String> eventType;

  @SystemVariable(name = "action")
  private NamedVariableAccessor<String> action;

  @SystemVariable(name = "step")
  private NamedVariableAccessor<String> step;

  @SystemVariable(name = "result")
  private NamedVariableAccessor<String> result;

  @SystemVariable(name = "auditMessage")
  private NamedVariableAccessor<String> auditMessage;

  @SystemVariable(name = "auditUserId")
  private NamedVariableAccessor<String> auditUserId;

  @SystemVariable(name = "auditUserName")
  private NamedVariableAccessor<String> auditUserName;

  private final BpmsAuditFacade bpmsAuditFacade;

  @Override
  protected void executeInternal(DelegateExecution execution) {
    bpmsAuditFacade.sendAuditEvent(
        eventName.from(execution).getOrThrow(),
        eventType.from(execution).getOrThrow(),
        action.from(execution).get(),
        step.from(execution).get(),
        result.from(execution).get(),
        auditMessage.from(execution).get(),
        auditUserId.from(execution).get(),
        auditUserName.from(execution).get(),
        execution
    );
  }

  @Override
  public String getDelegateName() {
    return DELEGATE_NAME;
  }
}
