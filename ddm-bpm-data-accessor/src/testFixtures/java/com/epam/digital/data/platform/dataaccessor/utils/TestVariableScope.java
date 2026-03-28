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

package com.epam.digital.data.platform.dataaccessor.utils;

import com.epam.digital.data.platform.dataaccessor.named.TestNamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.TestNamedVariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.TestVariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessorFactory;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.delegate.DelegateExecution;

/**
 * Test variable scope that is used for mocking variable accessors over camunda
 * {@link DelegateExecution}. Every variable that is read/written with this scope go to one of the
 * map variables for global, local and transient scopes. Variable reading is performed from
 * transient scope if exists. If not then from local scope if exists and then from global scope
 * (transient -> local -> global). It to variable accessors created by this scope put different
 * exemplar of {@link DelegateExecution} test will fail. Different {@link DelegateExecution}s
 * require different test variable scopes.
 * <p>
 * Usage:
 * <pre>
 * var delegateExecution = Mockito.mock(DelegateExecution.class);
 * var testVariableScope = TestVariableScope.create(delegateExecution);
 *
 * // this will return {@link VariableAccessorFactory} that can be used for injecting
 * var accessorFactory = testVariableScope.getTestVariableAccessorFactory();
 * Mockito.doReturn(accessorFactory).when(foo).bar();
 *
 * // this will return {@link NamedVariableAccessorFactory} that can be used for injecting
 * var namedAccessorFactory = testVariableScope.getTestNameVariableAccessorFactory();
 * Mockito.doReturn(namedAccessorFactory).when(foo).bar();
 *
 * // this will return {@link NamedVariableAccessor} that can be used for injecting
 * var namedVariableAccessor = testVariableScope.getNamedVariableAccessor("varName", false);
 * Mockito.doReturn(namedVariableAccessor).when(foo).bar();
 *
 * // this will return child {@link TestVariableScope} that will change global variables in both scopes
 * var namedVariableAccessor = testVariableScope.getNamedVariableAccessor("varName", false);
 * Mockito.doReturn(namedVariableAccessor).when(foo).bar();
 *
 * // do smth with delegateExecution
 *
 * // get variables after test
 * Map<String, Object> globalVars = testVariableScope.getGlobalVariables();
 * Map<String, Object> localVars = testVariableScope.getLocalVariables();
 * Map<String, Object> transientVars = testVariableScope.getTransientVariables();
 *
 * // clear scope after test
 * testVariableScope.clearScope();
 * </pre>
 */
@RequiredArgsConstructor
@Getter
public class TestVariableScope {

  private final DelegateExecution delegateExecution;
  private final Map<String, Object> globalVariables;
  private final Map<String, Object> localVariables;
  private final Map<String, Object> transientVariables;

  public static TestVariableScope create(DelegateExecution delegateExecution) {
    return new TestVariableScope(delegateExecution);
  }

  public TestVariableScope(DelegateExecution delegateExecution) {
    this(delegateExecution, new HashMap<>(), new HashMap<>(), new HashMap<>());
  }

  public VariableAccessorFactory getTestVariableAccessorFactory() {
    return new TestVariableAccessorFactory(this);
  }

  public NamedVariableAccessorFactory getTestNameVariableAccessorFactory() {
    return new TestNamedVariableAccessorFactory(this);
  }

  public <T> NamedVariableAccessor<T> getNamedVariableAccessor(String name, boolean isTransient) {
    return new TestNamedVariableAccessor<>(name, isTransient, this);
  }

  public TestVariableScope createChildScope(DelegateExecution childDelegateExecution) {
    return new TestVariableScope(childDelegateExecution, globalVariables, new HashMap<>(),
        new HashMap<>());
  }

  public void clearScope() {
    globalVariables.clear();
    localVariables.clear();
    transientVariables.clear();
  }
}
