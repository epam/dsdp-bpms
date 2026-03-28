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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.springframework.stereotype.Component;

/**
 * Camunda {@link TaskListener} that will check if payment completed on the task completion. If not
 * then {@link PaymentNotCompletedException} will be thrown
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CheckPaymentStatusListener implements TaskListener {

  private final PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  private final PaymentStripeService paymentStripeService;

  @Override
  public void notify(DelegateTask delegateTask) {
    var paymentIntentId = getPaymentIntentId(delegateTask);
    var isPaymentComplete = paymentStripeService.isPaymentComplete(paymentIntentId);
    if (!isPaymentComplete) {
      throw new PaymentNotCompletedException("Current task payment is not completed");
    }
  }

  private String getPaymentIntentId(DelegateTask delegateTask) {
    log.trace("Getting payment intent id from execution");
    var execution = delegateTask.getExecution();
    var activityId = execution.getCurrentActivityId();
    var variable = paymentIntentIdVariableAccessor.create(activityId);
    return variable.from(execution).getOrThrow();
  }
}
