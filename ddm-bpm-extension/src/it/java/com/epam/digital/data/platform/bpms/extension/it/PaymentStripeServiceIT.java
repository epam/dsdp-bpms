package com.epam.digital.data.platform.bpms.extension.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.epam.digital.data.platform.bpms.extension.delegate.dto.enums.SupportedCurrencies;
import com.epam.digital.data.platform.bpms.extension.service.PaymentStripeService;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.stripe.Stripe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

class PaymentStripeServiceIT extends BaseIT {

  @Autowired
  private PaymentStripeService paymentStripeService;

  @Autowired
  @Qualifier("paymentStripeMockServer")
  private WireMockServer paymentStripeMockServer;

  @Test
  void startPaymentIntent() {
    paymentStripeMockServer.stubFor(
        post(urlPathEqualTo("/v1/payment_intents"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(
                    convertJsonToString("/json/stripe/createPaymentIntent.json")
                )));
    Stripe.overrideApiBase(paymentStripeMockServer.baseUrl());
    long amount = 1488L;
    var currency = SupportedCurrencies.EUR;

    var paymentIntent = paymentStripeService.startPaymentIntent(amount, currency);

    assertThat(paymentIntent.getId()).isEqualTo("pi_test42id13");
    assertThat(paymentIntent.getClientSecret()).isEqualTo("client-secret");
    assertThat(paymentIntent.getAmount()).isEqualTo(amount);
    assertThat(paymentIntent.getCurrency()).isEqualTo(currency);
  }

  @Test
  void getSuccessfulPaymentIntentDetails() {
    paymentStripeMockServer.stubFor(
        get(urlPathEqualTo("/v1/payment_intents/pi_success"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(
                    convertJsonToString("/json/stripe/getSuccessfulPaymentIntent.json")
                )));
    Stripe.overrideApiBase(paymentStripeMockServer.baseUrl());

    var paymentIntent = paymentStripeService.getPaymentIntentDetails("pi_success");

    assertThat(paymentIntent.getId()).isEqualTo("pi_success");
    assertThat(paymentIntent.getCurrency()).isEqualTo(SupportedCurrencies.EUR);
    assertThat(paymentIntent.getAmount()).isEqualTo(42);
    assertThat(paymentIntent.getCreated()).isNotNull();
    assertThat(paymentIntent.getStatus()).isEqualTo("succeeded");
  }

  @Test
  void checkIsCompletePaymentIntent() {
    paymentStripeMockServer.stubFor(
        get(urlPathEqualTo("/v1/payment_intents/pi_success"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(
                    convertJsonToString("/json/stripe/getSuccessfulPaymentIntent.json")
                )));
    Stripe.overrideApiBase(paymentStripeMockServer.baseUrl());

    boolean isComplete = paymentStripeService.isPaymentComplete("pi_success");

    assertThat(isComplete).isTrue();
  }

}
