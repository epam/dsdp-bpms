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

package com.epam.digital.data.platform.dataaccessor;

import com.epam.digital.data.platform.dataaccessor.utils.TestVariableScope;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.delegate.DelegateExecution;

/**
 * Test implementation of {@link VariableAccessorFactory} over test variable scope.
 *
 * @see TestVariableScope
 */
@RequiredArgsConstructor
public class TestVariableAccessorFactory implements VariableAccessorFactory {

  private final TestVariableScope testVariableScope;

  @Override
  @NonNull
  public VariableAccessor from(@NonNull DelegateExecution delegateExecution) {
    Assertions.assertThat(delegateExecution).withFailMessage(
            "Passed different delegateExecution to variableAccessor then test variable scope were created with.")
        .isSameAs(testVariableScope.getDelegateExecution());
    return new TestVariableAccessor(testVariableScope);
  }
}
