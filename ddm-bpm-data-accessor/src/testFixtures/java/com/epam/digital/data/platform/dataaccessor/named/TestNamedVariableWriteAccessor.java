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
import org.springframework.lang.Nullable;

/**
 * Test implementation of {@link NamedVariableWriteAccessor} over test variable scope.
 *
 * @see TestVariableScope
 */
@RequiredArgsConstructor
class TestNamedVariableWriteAccessor<T> implements NamedVariableWriteAccessor<T> {

  private final String name;
  private final boolean isTransient;
  private final TestVariableScope testVariableScope;

  @Override
  public void set(@Nullable T value) {
    if (isTransient) {
      testVariableScope.getTransientVariables().put(name, value);
    } else {
      testVariableScope.getGlobalVariables().put(name, value);
    }
  }

  @Override
  public void setLocal(@Nullable T value) {
    if (isTransient) {
      testVariableScope.getTransientVariables().put(name, value);
    } else {
      testVariableScope.getLocalVariables().put(name, value);
    }
  }

  @Override
  public void remove() {
    testVariableScope.getGlobalVariables().remove(name);
    testVariableScope.getLocalVariables().remove(name);
    testVariableScope.getTransientVariables().remove(name);
  }

  @Override
  public void removeLocal() {
    testVariableScope.getLocalVariables().remove(name);
    testVariableScope.getTransientVariables().remove(name);
  }
}
