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
import com.epam.digital.data.platform.bpms.extension.delegate.dto.PaymentIntentCreationResponse;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.enums.SupportedCurrencies;
import com.epam.digital.data.platform.bpms.extension.service.PaymentStripeService;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.utils.TestVariableScope;
import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import lombok.SneakyThrows;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class CreatePaymentIntentListenerTest {

  @Mock
  PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  @Mock
  ApplicationContextService applicationContextService;
  @Mock
  ApplicationContextService.Service service;
  @Mock
  PaymentStripeService paymentStripeService;

  @Mock
  DelegateTask delegateTask;
  TestVariableScope testVariableScope;

  CreatePaymentIntentListener createPaymentIntentListener;

  @Captor
  ArgumentCaptor<ApplicationStepInfo> formDataDtoCaptor;

  @BeforeEach
  void setUp() {
    var delegateExecution = Mockito.mock(ExecutionEntity.class);
    Mockito.lenient().doReturn(delegateExecution).when(delegateTask).getExecution();
    Mockito.lenient().doReturn("activity").when(delegateExecution).getCurrentActivityId();
    Mockito.lenient().doReturn("someProcessInstanceId").when(delegateExecution).getRootProcessInstanceId();

    testVariableScope = TestVariableScope.create(delegateExecution);
    var variable = testVariableScope.getNamedVariableAccessor("__activity_payment_intent_id",
        false);
    Mockito.lenient().doReturn(variable).when(paymentIntentIdVariableAccessor).create("activity");
    Mockito.lenient().doReturn(service).when(applicationContextService).steps();
    createPaymentIntentListener = new CreatePaymentIntentListener(paymentIntentIdVariableAccessor,
        paymentStripeService, applicationContextService);

    NamedVariableAccessor<String> publishableKeyVariable =
        testVariableScope.getNamedVariableAccessor(
        "stripePublishableKey", false);
    ReflectionTestUtils.setField(createPaymentIntentListener, "publishableKeyVariable",
        publishableKeyVariable);
    NamedVariableAccessor<String> currencyVariable = testVariableScope.getNamedVariableAccessor(
        "stripePaymentCurrency", false);
    ReflectionTestUtils.setField(createPaymentIntentListener, "currencyVariable",
        currencyVariable);
    NamedVariableAccessor<String> chargeAmountVariable = testVariableScope.getNamedVariableAccessor(
        "stripePaymentChargeAmount", false);
    ReflectionTestUtils.setField(createPaymentIntentListener, "chargeAmountVariable",
        chargeAmountVariable);
    NamedVariableAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateVariable =
        testVariableScope.getNamedVariableAccessor(
        "userTaskInputFormDataPrepopulate", true);
    ReflectionTestUtils.setField(createPaymentIntentListener,
        "userTaskInputFormDataPrepopulateVariable",
        userTaskInputFormDataPrepopulateVariable);
  }

  @Test
  void testNoCurrencyVariableDefined() {
    Assertions.assertThatThrownBy(() -> createPaymentIntentListener.notify(delegateTask))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Variable stripePaymentCurrency not found");
  }

  @Test
  void testNoChargeAmountVariableDefined() {
    testVariableScope.getLocalVariables().put("stripePaymentCurrency", "usd");
    Assertions.assertThatThrownBy(() -> createPaymentIntentListener.notify(delegateTask))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Variable stripePaymentChargeAmount not found");
  }

  @Test
  void testInvalidChargeAmountVariableDefined() {
    testVariableScope.getLocalVariables().put("stripePaymentCurrency", "usd");
    testVariableScope.getLocalVariables().put("stripePaymentChargeAmount", "1.2.3");
    Assertions.assertThatThrownBy(() -> createPaymentIntentListener.notify(delegateTask))
        .isInstanceOf(NumberFormatException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1"})
  void testNegativeOrZeroChargeAmountVariableDefined(String paymentChargeAmount) {
    testVariableScope.getLocalVariables().put("stripePaymentCurrency", "usd");
    testVariableScope.getLocalVariables().put("stripePaymentChargeAmount", paymentChargeAmount);
    Assertions.assertThatThrownBy(() -> createPaymentIntentListener.notify(delegateTask))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Charge amount cannot be negative or zero");
  }

  @ParameterizedTest
  @CsvSource({"'100,01',10001,usd,USD", "42.42,4242,eur,EUR", "42,4200,uah,UAH"})
  void testNoPrepopulateDefined(String paymentChargeAmount, Long paymentChargeAmountInLong,
                                String currency, SupportedCurrencies supportedCurrencies) {
    testVariableScope.getLocalVariables().put("stripePublishableKey", "somePublishableKey");
    testVariableScope.getLocalVariables().put("stripePaymentCurrency", currency);
    testVariableScope.getLocalVariables().put("stripePaymentChargeAmount", paymentChargeAmount);

    Mockito.doReturn("someTaskId").when(delegateTask).getTaskDefinitionKey();
    Mockito.doReturn(Optional.empty()).when(service)
        .get("someProcessInstanceId", "someTaskId");
    var paymentResponse = PaymentIntentCreationResponse.builder()
        .id("paymentIntentId")
        .currency(supportedCurrencies)
        .amount(paymentChargeAmountInLong)
        .clientSecret("paymentIntentSecret")
        .build();
    Mockito.doReturn(paymentResponse).when(paymentStripeService)
        .startPaymentIntent(paymentChargeAmountInLong, supportedCurrencies);

    createPaymentIntentListener.notify(delegateTask);

    Assertions.assertThat(testVariableScope.getGlobalVariables())
        .containsEntry("__activity_payment_intent_id", "paymentIntentId");

    Mockito.verify(service)
        .put(Mockito.eq("someProcessInstanceId"), Mockito.eq("someTaskId"),
            formDataDtoCaptor.capture());

    var actualFormData = formDataDtoCaptor.getValue();
    Assertions.assertThat(actualFormData.details())
        .containsOnly(Map.entry("__paymentIntent", Map.of(
            "id", paymentResponse.getId(),
            "amount", paymentResponse.getAmount(),
            "clientSecret", paymentResponse.getClientSecret(),
            "currency", paymentResponse.getCurrency().name(),
            "publishableKey", "somePublishableKey"
        )));
  }

  @ParameterizedTest
  @CsvSource({"'100,01',10001,usd,USD", "42.42,4242,eur,EUR", "42,4200,uah,UAH"})
  @SneakyThrows
  void testPrepopulateDefined(String paymentChargeAmount, Long paymentChargeAmountInLong,
      String currency, SupportedCurrencies supportedCurrencies) {
    testVariableScope.getLocalVariables().put("stripePublishableKey", "somePublishableKey");
    testVariableScope.getLocalVariables().put("stripePaymentCurrency", currency);
    testVariableScope.getLocalVariables().put("stripePaymentChargeAmount", paymentChargeAmount);
    testVariableScope.getTransientVariables()
        .put("userTaskInputFormDataPrepopulate", Spin.JSON("{\"property\":\"value\"}"));

    Mockito.doReturn("someTaskId").when(delegateTask).getTaskDefinitionKey();
    var data = new LinkedHashMap<String, Object>();
    data.put("property", "value");
    Mockito.doReturn(Optional.of(new ApplicationStepInfo("1",null, null, null, data)))
        .when(service)
        .get("someProcessInstanceId", "someTaskId");

    var paymentResponse = PaymentIntentCreationResponse.builder()
        .id("paymentIntentId")
        .currency(supportedCurrencies)
        .amount(paymentChargeAmountInLong)
        .clientSecret("paymentIntentSecret")
        .build();
    Mockito.doReturn(paymentResponse).when(paymentStripeService)
        .startPaymentIntent(paymentChargeAmountInLong, supportedCurrencies);
    createPaymentIntentListener.notify(delegateTask);

    Assertions.assertThat(testVariableScope.getGlobalVariables())
        .containsEntry("__activity_payment_intent_id", "paymentIntentId");
    JSONAssert.assertEquals(
        testVariableScope.getTransientVariables().get("userTaskInputFormDataPrepopulate")
            .toString(),
        "{\"property\":\"value\", \"__paymentIntent\":{\"id\":\"paymentIntentId\","
            + "\"clientSecret\":\"paymentIntentSecret\",\"amount\":" + paymentChargeAmountInLong
            + ", \"currency\":\"" + supportedCurrencies
            + "\",\"publishableKey\":\"somePublishableKey\"}}",
        true);

    Mockito.verify(service)
        .put(Mockito.eq("someProcessInstanceId"), Mockito.eq("someTaskId"),
            formDataDtoCaptor.capture());

    var actualFormData = formDataDtoCaptor.getValue();
    Assertions.assertThat(actualFormData.details())
        .containsOnly(Map.entry("__paymentIntent", Map.of(
                "id", paymentResponse.getId(),
                "amount", paymentResponse.getAmount(),
                "clientSecret", paymentResponse.getClientSecret(),
                "currency", paymentResponse.getCurrency().name(),
                "publishableKey", "somePublishableKey"
            )),
            Map.entry("property", "value"));
  }

}
