/*
 * Copyright 2023 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.extension.service;

import com.epam.digital.data.platform.bpms.extension.delegate.dto.PaymentIntentCreationResponse;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.PaymentIntentDetailsResponse;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.enums.SupportedCurrencies;
import com.epam.digital.data.platform.bpms.extension.exception.PaymentProviderException;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PaymentStripeService {

  private static final String SUCCEEDED_STATUS = "succeeded";

  public PaymentStripeService(
      @Value("${external-systems.stripe.auth.secret.token:}") String stripeKey) {
    Stripe.apiKey = stripeKey;
  }

  public PaymentIntentCreationResponse startPaymentIntent(Long amount,
      SupportedCurrencies currency) {
    PaymentIntentCreateParams params = PaymentIntentCreateParams.builder().setAmount(amount)
        .setCurrency(currency.name()).setAutomaticPaymentMethods(
            PaymentIntentCreateParams.AutomaticPaymentMethods.builder().setEnabled(true).build())
        .build();
    try {
      PaymentIntent paymentIntent = PaymentIntent.create(params);
      log.info("Payment intent created");
      log.debug("Payment intent created with id = {}", paymentIntent.getId());
      return PaymentIntentCreationResponse.builder().
          id(paymentIntent.getId()).
          amount(paymentIntent.getAmount()).
          currency(SupportedCurrencies.valueOf(paymentIntent.getCurrency().toUpperCase())).
          clientSecret(paymentIntent.getClientSecret())
          .build();
    } catch (StripeException e) {
      log.error("Exception during creation payment intent", e);
      throw new PaymentProviderException("Unable to create payment intent", e);
    }
  }

  public PaymentIntentDetailsResponse getPaymentIntentDetails(String id) {
    try {
      PaymentIntent paymentIntent = PaymentIntent.retrieve(id);
      var builder = PaymentIntentDetailsResponse.builder().status(paymentIntent.getStatus())
          .id(paymentIntent.getId()).amount(paymentIntent.getAmount())
          .currency(SupportedCurrencies.valueOf(paymentIntent.getCurrency().toUpperCase()))
          .created(LocalDateTime.ofInstant(
              Instant.ofEpochSecond(paymentIntent.getCreated()), ZoneId.systemDefault())
          );
      return builder.build();
    } catch (StripeException e) {
      log.error("Exception while retrieving payment intent with id = {}", id, e);
      throw new PaymentProviderException("Unable to retrieve payment intent by id", e);
    }
  }

  public boolean isPaymentComplete(String id) {
    PaymentIntentDetailsResponse paymentIntentDetailsResponse = getPaymentIntentDetails(id);
    return SUCCEEDED_STATUS.equals(paymentIntentDetailsResponse.getStatus());
  }
}