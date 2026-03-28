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

package com.epam.digital.data.platform.bpms.extension.delegate.connector.payment;

import com.epam.digital.data.platform.bpms.extension.dataaccessor.PaymentIntentIdVariableAccessor;
import com.epam.digital.data.platform.bpms.spi.api.delegate.BaseJavaDelegate;
import com.epam.digital.data.platform.bpms.extension.delegate.dto.PaymentIntentDetailsResponse;
import com.epam.digital.data.platform.bpms.extension.service.PaymentStripeService;
import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component(SearchStripePaymentIntentDetailsDelegate.DELEGATE_NAME)
public class SearchStripePaymentIntentDetailsDelegate extends BaseJavaDelegate {

  public static final String DELEGATE_NAME = "searchStripePaymentIntentDetailsDelegate";

  private final PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  private final PaymentStripeService paymentStripeService;
  @SystemVariable(name = "activityId")
  private NamedVariableAccessor<String> activityIdVariable;
  @SystemVariable(name = "response", isTransient = true)
  private NamedVariableAccessor<PaymentIntentDetailsResponse> responseVariable;

  @Override
  public String getDelegateName() {
    return DELEGATE_NAME;
  }

  @Override
  protected void executeInternal(DelegateExecution execution) throws Exception {
    responseVariable.on(execution).set(PaymentIntentDetailsResponse.builder().build());

    var activityId = activityIdVariable.from(execution).getOrThrow();
    var id = paymentIntentIdVariableAccessor.create(activityId).from(execution).getOrThrow();
    log.debug("Try to find payment intent with id = {}", id);
    var paymentIntentDetails = paymentStripeService.getPaymentIntentDetails(id);
    log.debug("Payment intent found");

    responseVariable.on(execution).set(paymentIntentDetails);
  }
}
