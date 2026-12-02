/*
 * Copyright 2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.engine.service;

import lombok.Builder;
import lombok.Value;

/**
 * Spring application event fired when an external task becomes available for workers — either
 * immediately or after a delay.
 *
 * <p>Covers three cases:
 * <ul>
 *   <li>{@link RetryAwareExternalTaskService#handleFailure handleFailure} with remaining retries —
 *       {@code delayMs} equals the Camunda retry timeout.
 *   <li>{@link RetryAwareExternalTaskService#unlock unlock} REST call — {@code delayMs} is 0.
 *   <li>Lock timeout: lock acquired via {@code lock()} or {@code fetchAndLock()}, lock duration
 *       elapsed — {@code delayMs} equals the original lock duration.
 * </ul>
 *
 * <p>Listeners use {@code delayMs == 0} to publish an immediate notification and
 * {@code delayMs > 0} to publish a delayed one.
 */
@Value
@Builder
public class ExternalTaskAvailableEvent {

  String activityId;
  String taskId;
  String topicName;
  String processInstanceId;
  String processDefinitionKey;

  /** Milliseconds before the task should be re-offered to workers. {@code 0} means immediately. */
  long delayMs;
}
