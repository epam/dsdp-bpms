/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.security.listener;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.dataaccessor.initiator.InitiatorVariablesAccessor;
import com.epam.digital.data.platform.dataaccessor.initiator.InitiatorVariablesWriteAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableWriteAccessor;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import java.util.List;
import java.util.Map;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class InitiatorTokenStartEventListenerTest {

  @InjectMocks
  private InitiatorTokenStartEventListener initiatorTokenStartEventListener;
  @Mock
  private ExecutionEntity execution;
  @Mock
  private InitiatorVariablesAccessor initiatorVariablesAccessor;
  @Mock
  private InitiatorVariablesWriteAccessor initiatorVariablesWriteAccessor;
  @Mock
  private NamedVariableAccessor<String> previousActivityIdVariableAccessor;
  @Mock
  private NamedVariableAccessor<String> rootProcessInstanceId;
  @Mock
  @SuppressWarnings("unchecked")
  private NamedVariableAccessor<Map<String, String>> xUserContextVariable;
  @Mock
  private NamedVariableWriteAccessor<String> previousActivityIdVariableWriteAccessor;
  @Mock
  private NamedVariableWriteAccessor<String> rootProcessInstanceIdWriteAccessor;
  @Mock
  @SuppressWarnings("unchecked")
  private NamedVariableWriteAccessor<Map<String, String>> xUserContextWriteAccessor;

  @BeforeEach
  void setUp() {
    ReflectionTestUtils.setField(initiatorTokenStartEventListener,
        "previousActivityIdVariableAccessor", previousActivityIdVariableAccessor);

    ReflectionTestUtils.setField(initiatorTokenStartEventListener,
        "rootProcessInstanceId", rootProcessInstanceId);
    ReflectionTestUtils.setField(initiatorTokenStartEventListener,
        "xUserContextVariable", xUserContextVariable);

    when(initiatorVariablesAccessor.on(execution)).thenReturn(initiatorVariablesWriteAccessor);
    when(previousActivityIdVariableAccessor.on(execution)).thenReturn(previousActivityIdVariableWriteAccessor);
    when(rootProcessInstanceId.on(execution)).thenReturn(rootProcessInstanceIdWriteAccessor);
  }

  @Test
  void testNotAuthenticated() {
    SecurityContextHolder.getContext().setAuthentication(null);

    initiatorTokenStartEventListener.notify(execution);

    verify(initiatorVariablesWriteAccessor).setInitiatorAccessToken(null);
  }

  @Test
  void testAuthenticatedNotByStringToken() {
    var notStringCredentials = new Object();
    var auth = new UsernamePasswordAuthenticationToken("user", notStringCredentials);
    SecurityContextHolder.getContext().setAuthentication(auth);

    initiatorTokenStartEventListener.notify(execution);

    verify(initiatorVariablesWriteAccessor).setInitiatorAccessToken(null);
  }

  @Test
  void testAuthenticated() {
    var claims = new JwtClaimsDto();
    claims.setSubject("keycloak-id-123");
    claims.setPreferredUsername("john.doe");

    var stringCredentials = "token";
    var auth = new UsernamePasswordAuthenticationToken("user", stringCredentials, List.of());
    auth.setDetails(claims);
    SecurityContextHolder.getContext().setAuthentication(auth);

    when(xUserContextVariable.on(execution)).thenReturn(xUserContextWriteAccessor);

    initiatorTokenStartEventListener.notify(execution);

    verify(initiatorVariablesWriteAccessor).setInitiatorAccessToken(stringCredentials);
    verify(xUserContextWriteAccessor).set(Map.of("keycloakId", "keycloak-id-123", "userName", "john.doe"));
  }

  @Test
  void testNotAuthenticatedDoesNotSetUserContext() {
    SecurityContextHolder.getContext().setAuthentication(null);

    initiatorTokenStartEventListener.notify(execution);

    verify(xUserContextVariable, never()).on(execution);
  }
}
