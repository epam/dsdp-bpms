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

package com.epam.digital.data.platform.bpms.extension.listener.camunda;

import com.epam.digital.data.platform.bpms.extension.dataaccessor.PaymentIntentIdVariableAccessor;
import com.epam.digital.data.platform.bpms.extension.exception.PaymentNotCompletedException;
import com.epam.digital.data.platform.bpms.extension.service.PaymentStripeService;
import com.epam.digital.data.platform.dataaccessor.utils.TestVariableScope;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CheckPaymentStatusListenerTest {

  @Mock
  PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  @Mock
  PaymentStripeService paymentStripeService;

  @Mock
  DelegateTask delegateTask;
  TestVariableScope testVariableScope;

  CheckPaymentStatusListener checkPaymentStatusListener;

  @BeforeEach
  void setUp() {
    var delegateExecution = Mockito.mock(DelegateExecution.class);
    Mockito.lenient().doReturn(delegateExecution).when(delegateTask).getExecution();
    Mockito.lenient().doReturn("activity").when(delegateExecution).getCurrentActivityId();

    testVariableScope = TestVariableScope.create(delegateExecution);
    var variable = testVariableScope.getNamedVariableAccessor("__activity_payment_intent_id", false);
    Mockito.doReturn(variable).when(paymentIntentIdVariableAccessor).create("activity");

    checkPaymentStatusListener = new CheckPaymentStatusListener(paymentIntentIdVariableAccessor,
        paymentStripeService);
  }

  @Test
  void testNoPaymentVariableDefined() {
    Assertions.assertThatThrownBy(() -> checkPaymentStatusListener.notify(delegateTask))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Variable __activity_payment_intent_id not found");
  }

  @Test
  void testPaymentIsNotCompleted() {
    testVariableScope.getLocalVariables().put("__activity_payment_intent_id", "someId");

    Mockito.doReturn(false).when(paymentStripeService).isPaymentComplete("someId");

    Assertions.assertThatThrownBy(() -> checkPaymentStatusListener.notify(delegateTask))
        .isInstanceOf(PaymentNotCompletedException.class)
        .hasMessage("Current task payment is not completed");
  }

  @Test
  void testPaymentIsCompleted() {
    testVariableScope.getLocalVariables().put("__activity_payment_intent_id", "someId");

    Mockito.doReturn(true).when(paymentStripeService).isPaymentComplete("someId");

    Assertions.assertThatCode(() -> checkPaymentStatusListener.notify(delegateTask))
        .doesNotThrowAnyException();
  }
}
