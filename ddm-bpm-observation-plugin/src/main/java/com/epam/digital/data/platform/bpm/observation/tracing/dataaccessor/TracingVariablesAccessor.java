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

import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import org.jspecify.annotations.NonNull;

/**
 * Factory class that is used for creating tracing variable accessors
 */
public interface TracingVariablesAccessor {

  /**
   * Returns a business-process traceId variable accessor
   *
   * @return example of {@link NamedVariableAccessor} for traceId variable
   */
  @NonNull
  NamedVariableAccessor<String> traceId();

  /**
   * Returns a business-process or activity spanId variable accessor
   *
   * @return example of {@link NamedVariableAccessor} for spanId variable
   */
  @NonNull
  NamedVariableAccessor<String> spanId();

  /**
   * Returns an activity parentSpanId variable accessor (business-process doesn't have parent span)
   *
   * @return example of {@link NamedVariableAccessor} for parentSpanId variable
   */
  @NonNull
  NamedVariableAccessor<String> parentSpanId();

  /**
   * Returns a business-process processStartTime variable accessor
   *
   * @return example of {@link NamedVariableAccessor} for processStartTime variable
   */
  @NonNull
  NamedVariableAccessor<Long> processStartTime();

  /**
   * Returns an activity processStartTime variable accessor
   *
   * @param activityId id of an activity to access its start-time
   * @return example of {@link NamedVariableAccessor} for activityStartTime variable
   */
  @NonNull
  NamedVariableAccessor<Long> activityStartTime(@NonNull String activityId);
}
