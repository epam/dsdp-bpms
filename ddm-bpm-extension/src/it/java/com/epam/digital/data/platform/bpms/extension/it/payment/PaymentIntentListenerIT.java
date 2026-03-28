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

package com.epam.digital.data.platform.bpms.extension.it.payment;

import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.camunda.bpm.engine.test.assertions.bpmn.BpmnAwareTests.assertThat;
import static org.camunda.bpm.engine.test.assertions.bpmn.BpmnAwareTests.complete;
import static org.camunda.bpm.engine.test.assertions.bpmn.BpmnAwareTests.task;

import com.epam.digital.data.platform.bpms.extension.exception.PaymentNotCompletedException;
import com.epam.digital.data.platform.bpms.extension.it.BaseIT;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.stripe.Stripe;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

class PaymentIntentListenerIT extends BaseIT {

  @Autowired
  @Qualifier("paymentStripeMockServer")
  private WireMockServer paymentStripeMockServer;

  @BeforeEach
  void setPaymentIntentCreation() {
    paymentStripeMockServer.stubFor(
        post(urlPathEqualTo("/v1/payment_intents"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString("/json/stripe/createPaymentIntent.json"))));
    Stripe.overrideApiBase(paymentStripeMockServer.baseUrl());
  }

  @Test
  @Deployment(resources = {"bpmn/listener/camunda/testPaymentIntent.bpmn"})
  void testPaymentIntentCreation_noPrepopulate() {
    var processInstance = runtimeService
        .startProcessInstanceByKey("testPaymentIntent");

    assertThat(processInstance).isNotEnded()
        .task().hasFormKey("form-without-payment");
    assertThat(processInstance).isNotEnded()
        .variables().doesNotContainKey("__Activity_form-without-payment_payment_intent_id");

    complete(task());

    assertThat(processInstance).isNotEnded()
        .task().hasFormKey("form-with-payment");
    assertThat(processInstance).isNotEnded()
        .variables()
        .containsEntry("__Activity_form-with-payment_payment_intent_id", "pi_test42id13");

    var contextId = processInstance.getRootProcessInstanceId();
    var key = "Activity_form-with-payment";
    var actualFormData = applicationContextService.steps().get(contextId,key);

    Assertions.assertThat(actualFormData).isPresent();
    var form = (ApplicationStepInfo)actualFormData.get();
    Assertions.assertThat(form.form().getData())
        .containsOnly(Map.entry("__paymentIntent",
            Map.of("id", "pi_test42id13",
                "clientSecret", "client-secret",
                "amount", 1488,
                "currency", "EUR",
                "publishableKey", "someKey")));
  }

  @Test
  @Deployment(resources = {"bpmn/listener/camunda/testPaymentIntent.bpmn"})
  void testPaymentIntentCreation_withPrepopulate() {
    var processInstance = runtimeService
        .startProcessInstanceByKey("testPaymentIntentWithFormData");

    assertThat(processInstance).isNotEnded()
        .task().hasFormKey("form-with-payment");
    assertThat(processInstance).isNotEnded()
        .variables()
        .containsEntry("__Activity_form-with-payment-with-prepopulate_payment_intent_id",
            "pi_test42id13");

    var contextId = processInstance.getRootProcessInstanceId();
    var key = "Activity_form-with-payment-with-prepopulate";
    var actualFormData = applicationContextService.steps().get(contextId,key);

    Assertions.assertThat(actualFormData).isPresent();
    var form = (ApplicationStepInfo)actualFormData.get();
    Assertions.assertThat(form.form().getData())
        .containsOnly(Map.entry("__paymentIntent",
                Map.of("id", "pi_test42id13",
                    "clientSecret", "client-secret",
                    "amount", 1488,
                    "currency", "EUR",
                    "publishableKey", "someKey")),
            Map.entry("property", "value"));
  }

  @Test
  @Deployment(resources = {"bpmn/listener/camunda/testPaymentIntent.bpmn"})
  void testPaymentIntentNotCompleted() {
    paymentStripeMockServer.stubFor(
        get(urlPathEqualTo("/v1/payment_intents/pi_test42id13"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString("/json/stripe/createPaymentIntent.json"))));

    var processInstance = runtimeService
        .startProcessInstanceByKey("testPaymentIntentWithFormData");

    assertThat(processInstance).isNotEnded();
    Assertions.assertThatThrownBy(() -> complete(task()))
        .hasRootCauseInstanceOf(PaymentNotCompletedException.class)
        .hasRootCauseMessage("Current task payment is not completed");
    assertThat(processInstance).isNotEnded();
  }

  @Test
  @Deployment(resources = {"bpmn/listener/camunda/testPaymentIntent.bpmn"})
  void testPaymentIntentCompleted() {
    paymentStripeMockServer.stubFor(
        get(urlPathEqualTo("/v1/payment_intents/pi_test42id13"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString("/json/stripe/getSuccessfulPaymentIntent.json"))));

    var processInstance = runtimeService
        .startProcessInstanceByKey("testPaymentIntentWithFormData");

    assertThat(processInstance).isNotEnded();

    Assertions.assertThatCode(() -> complete(task()))
        .doesNotThrowAnyException();
    assertThat(processInstance).isNotEnded();
    assertThat(task()).hasFormKey("view-payment-details");

    var contextId = processInstance.getRootProcessInstanceId();
    var key = "Activity_view-payment-details";
    var actualFormData = applicationContextService.steps().get(contextId,key);

    Assertions.assertThat(actualFormData).isPresent();

    var form = (ApplicationStepInfo)actualFormData.get();
    Assertions.assertThat(form.form().getData())
        .containsOnly(Map.entry("id", "pi_success"),
            Map.entry("amount", 42),
            Map.entry("currency", "EUR"),
            Map.entry("status", "succeeded"),
            Map.entry("created", "2023-04-06T17:01:44.000Z"));
  }
}
