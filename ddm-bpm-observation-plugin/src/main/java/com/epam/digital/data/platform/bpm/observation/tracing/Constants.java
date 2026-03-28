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
package com.epam.digital.data.platform.bpm.observation.tracing;

/**
 * Class with names of tracing baggage tags that are added to span data before export.
 */
public final class Constants {

  public static final String PROCESS_INSTANCE_ID_TAG = "camunda.bpm.process-instance-id";
  public static final String PROCESS_DEFINITION_ID_TAG = "camunda.bpm.process-definition-id";
  public static final String PROCESS_DEFINITION_KEY_TAG = "camunda.bpm.process-definition-key";
  public static final String ACTIVITY_ID_TAG = "camunda.bpm.activity-id";
  public static final String ACTIVITY_INSTANCE_ID_TAG = "camunda.bpm.activity-instance-id";
  public static final String BP_TRACE_ID_TAG = "camunda.bpm.trace-id";

  private Constants() {
  }
}
