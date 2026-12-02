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

package com.epam.digital.data.platform.bpms.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Data-transfer object representing an external task notification message published
 * to RabbitMQ by the BPMS engine and consumed by external task worker services.
 *
 * <p>The message contract is:
 * <pre>{@code
 * {
 *   "taskId":               "string (UUID)",
 *   "topicName":            "string",
 *   "processInstanceId":    "string",
 *   "processDefinitionKey": "string",
 *   "businessKey":          "string (nullable)",
 *   "priority":             0,
 *   "variables": {
 *     "X-TRACING-TRACE-ID": "abc",
 *     "X-TRACING-SPAN-ID":  "def",
 *     "myVar":              "hello"
 *   }
 * }
 * }</pre>
 *
 * <p>{@code variables} contains the map of all process variables attached to the task at the time of creation,
 * enabling the worker's handler to resolve variables without an additional HTTP round-trip to the engine.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExternalTaskMessage {

  /**
   * Unique identifier of the external task in the Camunda engine.
   */
  private String taskId;

  /**
   * Topic name the task was created for; used as the AMQP routing key on the publisher side.
   */
  private String topicName;

  /**
   * Identifier of the activity that the task is associated with.
   */
  private String activityId;

  /**
   * Identifier of the process instance that created this external task.
   */
  private String processInstanceId;

  /**
   * Key of the process definition that created this external task.
   */
  private String processDefinitionKey;

  /**
   * Priority of the external task.
   */
  private long priority;

  /**
   * Map of all process variables attached to the task.
   *
   * <p>Distributed tracing identifiers ({@code X-TRACING-TRACE-ID}, {@code X-TRACING-SPAN-ID})
   * are included here as regular entries.
   */
  private Map<String, Object> variables;
}
