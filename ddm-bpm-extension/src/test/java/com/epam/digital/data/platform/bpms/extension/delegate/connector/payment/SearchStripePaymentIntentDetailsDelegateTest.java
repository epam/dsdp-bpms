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

package com.epam.digital.data.platform.bpms.extension.delegate.connector.payment;

import com.epam.digital.data.platform.bpms.extension.dataaccessor.PaymentIntentIdVariableAccessor;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.PaymentIntentDetailsResponse;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.enums.SupportedCurrencies;
import com.epam.digital.data.platform.bpms.extension.service.PaymentStripeService;
import com.epam.digital.data.platform.dataaccessor.utils.TestVariableScope;
import java.time.LocalDateTime;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SearchStripePaymentIntentDetailsDelegateTest {

  @Mock
  PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  @Mock
  PaymentStripeService paymentStripeService;

  @Mock
  DelegateExecution execution;
  TestVariableScope testVariableScope;

  @InjectMocks
  SearchStripePaymentIntentDetailsDelegate delegate;

  @BeforeEach
  void setUp() {
    testVariableScope = TestVariableScope.create(execution);

    var activityIdVar = testVariableScope.getNamedVariableAccessor("activityId", false);
    ReflectionTestUtils.setField(delegate, "activityIdVariable", activityIdVar);
    var response = testVariableScope.getNamedVariableAccessor("response", true);
    ReflectionTestUtils.setField(delegate, "responseVariable", response);
  }

  @Test
  void getDelegateName() {
    var actualName = delegate.getDelegateName();

    Assertions.assertThat(actualName)
        .isEqualTo("searchStripePaymentIntentDetailsDelegate");
  }

  @Test
  void executeDelegate_noActivityIdDefined() {
    Assertions.assertThatThrownBy(() -> delegate.execute(execution))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Variable activityId not found");
  }

  @Test
  void executeDelegate_noPaymentIdDefined() {
    testVariableScope.getLocalVariables().put("activityId", "someActivityId");
    var paymentIdVariable = testVariableScope.getNamedVariableAccessor("paymentId", false);
    Mockito.doReturn(paymentIdVariable).when(paymentIntentIdVariableAccessor)
        .create("someActivityId");

    Assertions.assertThatThrownBy(() -> delegate.execute(execution))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Variable paymentId not found");
  }

  @Test
  void executeDelegate_paymentIdDefined() {
    testVariableScope.getLocalVariables().put("activityId", "someActivityId");
    testVariableScope.getGlobalVariables().put("paymentId", "somePaymentId");
    var paymentIdVariable = testVariableScope.getNamedVariableAccessor("paymentId", false);
    Mockito.doReturn(paymentIdVariable).when(paymentIntentIdVariableAccessor)
        .create("someActivityId");
    var expectedPaymentIntentDetailsResponse = PaymentIntentDetailsResponse.builder()
        .id("somePaymentId")
        .status("someStatus")
        .amount(42L)
        .currency(SupportedCurrencies.EUR)
        .created(LocalDateTime.of(2024, 2, 23, 19, 50))
        .build();
    Mockito.doReturn(expectedPaymentIntentDetailsResponse).when(paymentStripeService)
        .getPaymentIntentDetails("somePaymentId");

    Assertions.assertThatCode(() -> delegate.execute(execution)).doesNotThrowAnyException();

    var actualPaymentIntentDetailsResponse = testVariableScope.getTransientVariables().get("response");

    Assertions.assertThat(actualPaymentIntentDetailsResponse)
        .isSameAs(expectedPaymentIntentDetailsResponse);
  }
}
