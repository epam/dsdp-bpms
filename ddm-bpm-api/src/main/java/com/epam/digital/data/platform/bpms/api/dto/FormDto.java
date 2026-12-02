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
public class FormDto {

  private String key;
  private CamundaFormRefDto camundaFormRef;
  private String contextPath;

  /**
   * Sets the key.
   * @param form transport value
   */
  public void setKey(String form) {
    this.key = form;
  }

  /**
   * Returns the key.
   * @return transport value
   */
  public String getKey() {
    return key;
  }

  /**
   * Returns the camunda form ref.
   * @return transport value
   */
  public CamundaFormRefDto getCamundaFormRef() {
    return camundaFormRef;
  }

  /**
   * Sets the camunda form ref.
   * @param camundaFormRef transport value
   */
  public void setCamundaFormRef(CamundaFormRefDto camundaFormRef) {
    this.camundaFormRef = camundaFormRef;
  }

  /**
   * Sets the context path.
   * @param contextPath transport value
   */
  public void setContextPath(String contextPath) {
    this.contextPath = contextPath;
  }

  /**
   * Returns the context path.
   * @return transport value
   */
  public String getContextPath() {
    return contextPath;
  }

}
