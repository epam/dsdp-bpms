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

package com.epam.digital.data.platform.dataaccessor.named;

import com.epam.digital.data.platform.dataaccessor.utils.TestVariableScope;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * Test implementation of {@link NamedVariableReadAccessor} over test variable scope.
 *
 * @see TestVariableScope
 */
@RequiredArgsConstructor
class TestNamedVariableReadAccessor<T> implements NamedVariableReadAccessor<T> {

  private final String name;
  private final TestVariableScope testVariableScope;

  @Nullable
  @Override
  @SuppressWarnings("unchecked")
  public T get() {
    if (testVariableScope.transientVariables().containsKey(name)) {
      return (T) testVariableScope.transientVariables().get(name);
    }
    if (testVariableScope.localVariables().containsKey(name)) {
      return (T) testVariableScope.localVariables().get(name);
    }
    return (T) testVariableScope.globalVariables().get(name);
  }

  @Nullable
  @Override
  @SuppressWarnings("unchecked")
  public T getLocal() {
    if (testVariableScope.transientVariables().containsKey(name)) {
      return (T) testVariableScope.transientVariables().get(name);
    }
    return (T) testVariableScope.localVariables().get(name);
  }

  @Override
  public String getName() {
    return name;
  }
}
