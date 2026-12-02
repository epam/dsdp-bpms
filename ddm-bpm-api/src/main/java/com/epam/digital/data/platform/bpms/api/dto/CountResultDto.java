/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH
 * under one or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information regarding copyright
 * ownership. Camunda licenses this file to you under the Apache License,
 * Version 2.0; you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.epam.digital.data.platform.bpms.api.dto;

/**
 * Client transport representation adapted from Camunda, preserving its JSON properties.
 *
 * <p>Engine conversion methods are omitted so HTTP consumers do not need the engine runtime.
 */
public class CountResultDto {

  long count;

  /**
   * Creates or updates the transport representation.
   */
  public CountResultDto() {
  }

  /**
   * Creates or updates the transport representation.
   * @param count transport value
   */
  public CountResultDto(long count) {
    this.count = count;
  }

  /**
   * Returns the count.
   * @return transport value
   */
  public long getCount() {
    return count;
  }

  /**
   * Sets the count.
   * @param count transport value
   */
  public void setCount(long count) {
    this.count = count;
  }
}
