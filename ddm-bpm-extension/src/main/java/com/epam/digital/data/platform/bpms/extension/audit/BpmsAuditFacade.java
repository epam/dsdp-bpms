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

import com.epam.digital.data.platform.starter.audit.model.AuditSourceInfo;
import com.epam.digital.data.platform.starter.audit.model.AuditUserInfo;
import com.epam.digital.data.platform.starter.audit.model.EventType;
import com.epam.digital.data.platform.starter.audit.service.AbstractAuditFacade;
import com.epam.digital.data.platform.starter.audit.service.AuditService;
import java.time.Clock;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BpmsAuditFacade extends AbstractAuditFacade {

  private static final String X_USER_CONTEXT_VAR = "x_user_context";
  private static final String KEYCLOAK_ID_KEY = "keycloakId";
  private static final String USER_NAME_KEY = "userName";
  private static final String REQUEST_ID_MDC_KEY = "x-request-id";
  private static final String AUDIT_MESSAGE_KEY = "auditMessage";

  public BpmsAuditFacade(
      AuditService auditService,
      @Value("${spring.application.name}") String appName,
      Clock clock) {
    super(auditService, appName, clock);
  }

  public void sendAuditEvent(
      String eventName,
      String eventType,
      String action,
      String step,
      String result,
      String auditMessage,
      String auditUserId,
      String auditUserName,
      DelegateExecution execution) {

    var event = createBaseAuditEvent(
        EventType.valueOf(eventType), eventName, MDC.get(REQUEST_ID_MDC_KEY));

    event.setSourceInfo(buildSourceInfo(execution));
    event.setUserInfo(buildUserInfo(auditUserId, auditUserName, execution));

    var context = auditService.createContext(action, step, null, null, null, result);
    if (auditMessage != null) {
      context.put(AUDIT_MESSAGE_KEY, auditMessage);
    }
    event.setContext(context);

    auditService.sendAudit(event.build());
  }

  private AuditSourceInfo buildSourceInfo(DelegateExecution execution) {
    var processDefinition = ((ExecutionEntity) execution).getProcessDefinition();
    return AuditSourceInfo.AuditSourceInfoBuilder.anAuditSourceInfo()
        .businessProcess(processDefinition != null ? processDefinition.getKey() : null)
        .businessProcessDefinitionId(execution.getProcessDefinitionId())
        .businessProcessInstanceId(execution.getProcessInstanceId())
        .businessActivity(execution.getCurrentActivityId())
        .businessActivityInstanceId(execution.getActivityInstanceId())
        .build();
  }

  @SuppressWarnings("unchecked")
  private AuditUserInfo buildUserInfo(
      String auditUserId, String auditUserName, DelegateExecution execution) {
    var userId = auditUserId;
    var userName = auditUserName;

    if (userId == null && userName == null) {
      var xUserContext = (Map<String, Object>) execution.getVariable(X_USER_CONTEXT_VAR);
      if (xUserContext != null) {
        userId = (String) xUserContext.get(KEYCLOAK_ID_KEY);
        userName = (String) xUserContext.get(USER_NAME_KEY);
      }
    }

    if (userId == null && userName == null) {
      return null;
    }

    return AuditUserInfo.AuditUserInfoBuilder.anAuditUserInfo()
        .userKeycloakId(userId)
        .userName(userName)
        .build();
  }
}
