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

import java.util.Map;

/**
 * Client transport representation adapted from Camunda, preserving its JSON properties.
 *
 * <p>Engine conversion methods are omitted so HTTP consumers do not need the engine runtime.
 */
public class VariableValueDto {

  protected String type;
  protected Object value;
  protected Map<String, Object> valueInfo;

  /**
   * Returns the type.
   * @return transport value
   */
  public String getType() {
    return type;
  }

  /**
   * Sets the type.
   * @param type transport value
   */
  public void setType(String type) {
    this.type = type;
  }

  /**
   * Returns the value.
   * @return transport value
   */
  public Object getValue() {
    return value;
  }

  /**
   * Sets the value.
   * @param value transport value
   */
  public void setValue(Object value) {
    this.value = value;
  }

  /**
   * Returns the value info.
   * @return transport value
   */
  public Map<String, Object> getValueInfo() {
    return valueInfo;
  }

  /**
   * Sets the value info.
   * @param valueInfo transport value
   */
  public void setValueInfo(Map<String, Object> valueInfo) {
    this.valueInfo = valueInfo;
  }

  /**
   * Creates or updates the transport representation.
   * @param name transport value
   * @return transport value
   */
  public static String toRestApiTypeName(String name) {
    return name.substring(0, 1).toUpperCase() + name.substring(1);
  }

  /**
   * Creates or updates the transport representation.
   * @param name transport value
   * @return transport value
   */
  public static String fromRestApiTypeName(String name) {
    return name.substring(0, 1).toLowerCase() + name.substring(1);
  }

}
