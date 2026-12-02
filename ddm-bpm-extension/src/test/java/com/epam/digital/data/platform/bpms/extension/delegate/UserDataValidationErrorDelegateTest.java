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

package com.epam.digital.data.platform.bpms.extension.delegate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import com.epam.digital.data.platform.starter.errorhandling.exception.ValidationException;
import java.util.List;
import java.util.Optional;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class UserDataValidationErrorDelegateTest {

  @InjectMocks
  private UserDataValidationErrorDelegate delegate;
  @Spy
  private ObjectMapper objectMapper = JsonMapper.builder().build();
  @Spy
  private ExecutionEntity delegateExecution = new ExecutionEntity();
  @Mock
  private NamedVariableAccessor<List<String>> validationErrorsVariableAccessor;
  @Mock
  private NamedVariableReadAccessor<List<String>> validationErrorsVariableReadAccessor;
  @Mock
  private ProcessDefinitionEntity processDefinition;

  @BeforeEach
  void init() {
    doReturn(validationErrorsVariableReadAccessor).when(validationErrorsVariableAccessor)
        .from(delegateExecution);

    ReflectionTestUtils.setField(delegate, "validationErrorsVariable",
        validationErrorsVariableAccessor);
  }

  @Test
  void testNoMessagesFromUser() {
    when(validationErrorsVariableReadAccessor.getOptional()).thenReturn(Optional.empty());
    when(delegateExecution.getProcessDefinition()).thenReturn(processDefinition);
    when(processDefinition.getKey()).thenReturn("testKey");

    var exception = assertThrows(ValidationException.class,
        () -> delegate.execute(delegateExecution));

    assertThat(exception).isNotNull();
    assertThat(exception.getDetails()).isNotNull();
    assertThat(exception.getDetails().getErrors()).isEmpty();
  }
}
