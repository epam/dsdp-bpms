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

package com.epam.digital.data.platform.bpm.observation.tracing.dataaccessor;

import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.BaseNamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;

/**
 * Base implementation of {@link TracingVariablesAccessor}. Defines business-process tracing
 * variable names.
 */
@RequiredArgsConstructor
public class BaseTracingVariablesAccessor implements TracingVariablesAccessor {

  private static final String TRACE_VARIABLES_PREFIX = "X-TRACING-";

  private static final String TRACE_ID_VARIABLE = TRACE_VARIABLES_PREFIX + "TRACE-ID";
  private static final String SPAN_ID_VARIABLE = TRACE_VARIABLES_PREFIX + "SPAN-ID";
  private static final String PARENT_SPAN_ID_VARIABLE = TRACE_VARIABLES_PREFIX + "PARENT-SPAN-ID";
  private static final String PROCESS_START_TIME_VARIABLE = TRACE_VARIABLES_PREFIX + "START-TIME";
  private static final String ACTIVITY_START_TIME_VARIABLE_FORMAT =
      TRACE_VARIABLES_PREFIX + "ACTIVITY-%s-START-TIME";

  @SystemVariable(name = TRACE_ID_VARIABLE)
  private NamedVariableAccessor<String> traceId;
  @SystemVariable(name = SPAN_ID_VARIABLE)
  private NamedVariableAccessor<String> spanId;
  @SystemVariable(name = PARENT_SPAN_ID_VARIABLE)
  private NamedVariableAccessor<String> parentSpanId;
  @SystemVariable(name = PROCESS_START_TIME_VARIABLE)
  private NamedVariableAccessor<Long> processStartTime;

  private final VariableAccessorFactory variableAccessorFactory;

  @Override
  @NonNull
  public NamedVariableAccessor<String> traceId() {
    return traceId;
  }

  @Override
  @NonNull
  public NamedVariableAccessor<String> spanId() {
    return spanId;
  }

  @Override
  @NonNull
  public NamedVariableAccessor<String> parentSpanId() {
    return parentSpanId;
  }

  @Override
  @NonNull
  public NamedVariableAccessor<Long> processStartTime() {
    return processStartTime;
  }

  @Override
  @NonNull
  public NamedVariableAccessor<Long> activityStartTime(@NonNull String activityId) {
    var variableName = String.format(ACTIVITY_START_TIME_VARIABLE_FORMAT, activityId);
    return new BaseNamedVariableAccessor<>(variableName, false, variableAccessorFactory);
  }
}
