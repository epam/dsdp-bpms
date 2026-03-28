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

package com.epam.digital.data.platform.bpms.extension.dataaccessor;

import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.named.BaseNamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Component that is used for accessing activity based payment intent id variable
 */
@Component
@RequiredArgsConstructor
public class PaymentIntentIdVariableAccessor {
  private static final String PAYMENT_INTENT_ID_VARIABLE_FORMAT = "__%s_payment_intent_id";

  private final VariableAccessorFactory variableAccessorFactory;

  public NamedVariableAccessor<String> create(String activityId) {
    var variableName = String.format(PAYMENT_INTENT_ID_VARIABLE_FORMAT, activityId);
    return new BaseNamedVariableAccessor<>(variableName, false, variableAccessorFactory);
  }
}
