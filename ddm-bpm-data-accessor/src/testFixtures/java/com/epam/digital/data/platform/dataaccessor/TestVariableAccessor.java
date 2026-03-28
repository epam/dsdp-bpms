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
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

/**
 * Test implementation of {@link VariableAccessor} over test variable scope.
 *
 * @see TestVariableScope
 */
@RequiredArgsConstructor
class TestVariableAccessor implements VariableAccessor {

  private final TestVariableScope testVariableScope;

  @Nullable
  @Override
  @SuppressWarnings("unchecked")
  public <T> T getVariable(@NonNull String name) {
    if (testVariableScope.getTransientVariables().containsKey(name)) {
      return (T) testVariableScope.getTransientVariables().get(name);
    }
    if (testVariableScope.getLocalVariables().containsKey(name)) {
      return (T) testVariableScope.getLocalVariables().get(name);
    }
    return (T) testVariableScope.getGlobalVariables().get(name);
  }

  @Nullable
  @Override
  @SuppressWarnings("unchecked")
  public <T> T getVariableLocal(String name) {
    if (testVariableScope.getTransientVariables().containsKey(name)) {
      return (T) testVariableScope.getTransientVariables().get(name);
    }
    return (T) testVariableScope.getLocalVariables().get(name);
  }

  @Override
  public <T> void setVariable(@NonNull String name, @Nullable T value) {
    testVariableScope.getGlobalVariables().put(name, value);
  }

  @Override
  public <T> void setVariableLocal(@NonNull String name, @Nullable T value) {
    testVariableScope.getLocalVariables().get(name);
  }

  @Override
  public <T> void setVariableTransient(@NonNull String name, @Nullable T value) {
    testVariableScope.getTransientVariables().put(name, value);
  }

  @Override
  public void removeVariable(@NonNull String name) {
    testVariableScope.getTransientVariables().remove(name);
    testVariableScope.getLocalVariables().remove(name);
    testVariableScope.getGlobalVariables().remove(name);
  }

  @Override
  public void removeVariableLocal(String name) {
    testVariableScope.getTransientVariables().remove(name);
    testVariableScope.getLocalVariables().remove(name);
  }
}