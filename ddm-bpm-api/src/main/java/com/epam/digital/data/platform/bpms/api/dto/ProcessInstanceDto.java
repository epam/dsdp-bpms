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
public class ProcessInstanceDto extends LinkableDto {

  private String id;
  private String definitionId;
  private String businessKey;
  private String caseInstanceId;
  private boolean ended;
  private boolean suspended;
  private String tenantId;
  private String definitionKey;

  /**
   * Creates or updates the transport representation.
   */
  public ProcessInstanceDto() {
  }

  /**
   * Returns the id.
   * @return transport value
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the definition id.
   * @return transport value
   */
  public String getDefinitionId() {
    return definitionId;
  }

  /**
   * Returns the definition key.
   * @return transport value
   */
  public String getDefinitionKey() {
    return definitionKey;
  }

  /**
   * Returns the business key.
   * @return transport value
   */
  public String getBusinessKey() {
    return businessKey;
  }

  /**
   * Returns the case instance id.
   * @return transport value
   */
  public String getCaseInstanceId() {
    return caseInstanceId;
  }

  /**
   * Returns the ended.
   * @return transport value
   */
  public boolean isEnded() {
    return ended;
  }

  /**
   * Returns the suspended.
   * @return transport value
   */
  public boolean isSuspended() {
    return suspended;
  }

  /**
   * Returns the tenant id.
   * @return transport value
   */
  public String getTenantId() {
    return tenantId;
  }

  /**
   * Sets the id.
   * @param value transport value
   */
  public void setId(String value) {
    this.id = value;
  }

  /**
   * Sets the definition id.
   * @param value transport value
   */
  public void setDefinitionId(String value) {
    this.definitionId = value;
  }

  /**
   * Sets the business key.
   * @param value transport value
   */
  public void setBusinessKey(String value) {
    this.businessKey = value;
  }

  /**
   * Sets the case instance id.
   * @param value transport value
   */
  public void setCaseInstanceId(String value) {
    this.caseInstanceId = value;
  }

  /**
   * Sets the ended.
   * @param value transport value
   */
  public void setEnded(boolean value) {
    this.ended = value;
  }

  /**
   * Sets the suspended.
   * @param value transport value
   */
  public void setSuspended(boolean value) {
    this.suspended = value;
  }

  /**
   * Sets the tenant id.
   * @param value transport value
   */
  public void setTenantId(String value) {
    this.tenantId = value;
  }

  /**
   * Sets the definition key.
   * @param value transport value
   */
  public void setDefinitionKey(String value) {
    this.definitionKey = value;
  }

}
