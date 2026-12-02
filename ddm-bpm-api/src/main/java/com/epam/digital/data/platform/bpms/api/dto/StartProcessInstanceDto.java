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

import java.util.List;
import java.util.Map;


/**
 * Client transport representation adapted from Camunda, preserving its JSON properties.
 *
 * <p>Engine conversion methods are omitted so HTTP consumers do not need the engine runtime.
 */
public class StartProcessInstanceDto {

  protected Map<String, VariableValueDto> variables;
  protected String businessKey;
  protected String caseInstanceId;
  protected List<ProcessInstanceModificationInstructionDto> startInstructions;
  protected boolean skipCustomListeners;
  protected boolean skipIoMappings;
  protected boolean withVariablesInReturn = false;

  /**
   * Returns the variables.
   * @return transport value
   */
  public Map<String, VariableValueDto> getVariables() {
    return variables;
  }

  /**
   * Sets the variables.
   * @param variables transport value
   */
  public void setVariables(Map<String, VariableValueDto> variables) {
    this.variables = variables;
  }

  /**
   * Returns the business key.
   * @return transport value
   */
  public String getBusinessKey() {
    return businessKey;
  }

  /**
   * Sets the business key.
   * @param businessKey transport value
   */
  public void setBusinessKey(String businessKey) {
    this.businessKey = businessKey;
  }

  /**
   * Returns the case instance id.
   * @return transport value
   */
  public String getCaseInstanceId() {
    return caseInstanceId;
  }

  /**
   * Sets the case instance id.
   * @param caseInstanceId transport value
   */
  public void setCaseInstanceId(String caseInstanceId) {
    this.caseInstanceId = caseInstanceId;
  }

  /**
   * Returns the start instructions.
   * @return transport value
   */
  public List<ProcessInstanceModificationInstructionDto> getStartInstructions() {
    return startInstructions;
  }

  /**
   * Sets the start instructions.
   * @param startInstructions transport value
   */
  public void setStartInstructions(List<ProcessInstanceModificationInstructionDto> startInstructions) {
    this.startInstructions = startInstructions;
  }

  /**
   * Returns the skip custom listeners.
   * @return transport value
   */
  public boolean isSkipCustomListeners() {
    return skipCustomListeners;
  }

  /**
   * Sets the skip custom listeners.
   * @param skipCustomListeners transport value
   */
  public void setSkipCustomListeners(boolean skipCustomListeners) {
    this.skipCustomListeners = skipCustomListeners;
  }

  /**
   * Returns the skip io mappings.
   * @return transport value
   */
  public boolean isSkipIoMappings() {
    return skipIoMappings;
  }

  /**
   * Sets the skip io mappings.
   * @param skipIoMappings transport value
   */
  public void setSkipIoMappings(boolean skipIoMappings) {
    this.skipIoMappings = skipIoMappings;
  }

  /**
   * Returns the with variables in return.
   * @return transport value
   */
  public boolean isWithVariablesInReturn() {
    return withVariablesInReturn;
  }

  /**
   * Sets the with variables in return.
   * @param withVariablesInReturn transport value
   */
  public void setWithVariablesInReturn(boolean withVariablesInReturn) {
    this.withVariablesInReturn = withVariablesInReturn;
  }
}
