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
import com.epam.digital.data.platform.bpms.storage.listener.PutFormDataToStorageTaskListener;
import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.storage.form.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
import org.springframework.stereotype.Component;

/**
 * Camunda {@link TaskListener} that will create payment-intent and save its secret in
 * form-submission
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreatePaymentIntentListener implements TaskListener {

  private static final String PAYMENT_INTENT_NAME = "__paymentIntent";
  private static final String PUBLISHABLE_KEY_NAME = "publishableKey";

  private final PaymentIntentIdVariableAccessor paymentIntentIdVariableAccessor;
  private final PaymentStripeService paymentStripeService;
  private final ApplicationContextService applicationContextService;

  @SystemVariable(name = "stripePublishableKey")
  private NamedVariableAccessor<String> publishableKeyVariable;
  @SystemVariable(name = "stripePaymentCurrency")
  private NamedVariableAccessor<String> currencyVariable;
  @SystemVariable(name = "stripePaymentChargeAmount")
  private NamedVariableAccessor<String> chargeAmountVariable;

  @SystemVariable(name = "userTaskInputFormDataPrepopulate", isTransient = true)
  private NamedVariableAccessor<SpinJsonNode> userTaskInputFormDataPrepopulateVariable;

  @Override
  public void notify(DelegateTask delegateTask) {
    log.debug("Started executing CreatePaymentIntentListener for task {} in process {}",
        delegateTask.getTaskDefinitionKey(), delegateTask.getProcessInstanceId());
    var execution = delegateTask.getExecution();
    var currency = getCurrency(execution);
    var chargeAmount = getChargeAmount(execution);

    log.trace("Creating payment intent");
    var paymentIntent = paymentStripeService.startPaymentIntent(chargeAmount, currency);

    setPaymentIntentIdToVariable(execution, paymentIntent.getId());
    addPaymentIntentToFormData(delegateTask, paymentIntent);
    log.debug("Finished executing CreatePaymentIntentListener for task {} in process {}",
        delegateTask.getTaskDefinitionKey(), delegateTask.getProcessInstanceId());
  }

  private SupportedCurrencies getCurrency(DelegateExecution execution) {
    log.trace("Retrieving currency from execution");
    var currencyString = currencyVariable.from(execution).getOrThrow();
    return SupportedCurrencies.valueOf(currencyString.toUpperCase());
  }

  private Long getChargeAmount(DelegateExecution execution) {
    log.trace("Retrieving charge amount from execution");
    var chargeAmountString = chargeAmountVariable.from(execution).getOrThrow();
    chargeAmountString = chargeAmountString.replace(",", ".").replace(" ", "");
    var chargeAmount = new BigDecimal(chargeAmountString);
    if (chargeAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Charge amount cannot be negative or zero");
    }
    return chargeAmount.multiply(new BigDecimal(100)).longValue();
  }

  private void setPaymentIntentIdToVariable(DelegateExecution execution, String paymentIntentId) {
    log.trace("Saving payment intent id to execution");
    var activityId = execution.getCurrentActivityId();
    var variable = paymentIntentIdVariableAccessor.create(activityId);
    variable.on(execution).set(paymentIntentId);
  }

  /**
   * Add payment intent to form-data storage and form-data-prepopulate object so
   * {@link PutFormDataToStorageTaskListener} won't clear it.
   *
   * @param delegateTask  - current delegate task
   * @param paymentIntent - payment intent data
   */
  private void addPaymentIntentToFormData(DelegateTask delegateTask,
      PaymentIntentCreationResponse paymentIntent) {
    log.trace("Adding payment intent data to form submission");
    var execution = (ExecutionEntity) delegateTask.getExecution();
    var publishableKey = publishableKeyVariable.from(execution).getOrThrow();

    var paymentIntentJsonNode = Spin.JSON(paymentIntent);
    paymentIntentJsonNode.prop(PUBLISHABLE_KEY_NAME, publishableKey);

    var formDataPrepopulateOptional = userTaskInputFormDataPrepopulateVariable.from(execution)
        .getOptional();
    var formDataPrepopulate = formDataPrepopulateOptional.orElseGet(() -> Spin.JSON(Map.of()));
    formDataPrepopulate.prop(PAYMENT_INTENT_NAME, paymentIntentJsonNode);
    userTaskInputFormDataPrepopulateVariable.on(execution).set(formDataPrepopulate);

    var taskDefinitionKey = delegateTask.getTaskDefinitionKey();
    var processInstanceId = execution.getRootProcessInstanceId();

    Optional<ApplicationStepInfo> formDataOptional =
        applicationContextService.steps().get(processInstanceId, taskDefinitionKey);
    var formData = formDataOptional.orElse(
        new ApplicationStepInfo(UUID.randomUUID().toString(),null, ApplicationStepInfo.Status.PENDING
            , null, new LinkedHashMap<>()));
    formData.details().put(PAYMENT_INTENT_NAME, paymentIntentJsonNode.mapTo(Map.class));

    applicationContextService.steps().put(processInstanceId, taskDefinitionKey, formData);
  }
}
