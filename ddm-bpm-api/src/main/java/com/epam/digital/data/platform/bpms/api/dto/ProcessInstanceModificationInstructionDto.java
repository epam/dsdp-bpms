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

import com.fasterxml.jackson.annotation.JsonSubTypes;


import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.Map;

/**
 * Client transport representation adapted from Camunda, preserving its JSON properties.
 *
 * <p>Engine conversion methods are omitted so HTTP consumers do not need the engine runtime.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type", visible = true)
@JsonSubTypes(value = {
    @JsonSubTypes.Type(value = CancellationInstructionDto.class),
    @JsonSubTypes.Type(value = StartBeforeInstructionDto.class),
    @JsonSubTypes.Type(value = StartAfterInstructionDto.class),
    @JsonSubTypes.Type(value = StartTransitionInstructionDto.class)})
public abstract class ProcessInstanceModificationInstructionDto {

  public static final String CANCEL_INSTRUCTION_TYPE = "cancel";
  public static final String START_BEFORE_INSTRUCTION_TYPE = "startBeforeActivity";
  public static final String START_TRANSITION_INSTRUCTION_TYPE = "startTransition";
  public static final String START_AFTER_INSTRUCTION_TYPE = "startAfterActivity";

  protected String type;

  protected Map<String, TriggerVariableValueDto> variables;

  protected String activityId;
  protected String transitionId;
  protected String activityInstanceId;
  protected String transitionInstanceId;
  protected String ancestorActivityInstanceId;
  protected boolean cancelCurrentActiveActivityInstances;

  /**
   * Returns the variables.
   * @return transport value
   */
  public Map<String, TriggerVariableValueDto> getVariables() {
    return variables;
  }
  /**
   * Sets the variables.
   * @param variables transport value
   */
  public void setVariables(Map<String, TriggerVariableValueDto> variables) {
    this.variables = variables;
  }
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
   * Returns the activity id.
   * @return transport value
   */
  public String getActivityId() {
    return activityId;
  }
  /**
   * Sets the activity id.
   * @param activityId transport value
   */
  public void setActivityId(String activityId) {
    this.activityId = activityId;
  }
  /**
   * Returns the transition id.
   * @return transport value
   */
  public String getTransitionId() {
    return transitionId;
  }
  /**
   * Sets the transition id.
   * @param transitionId transport value
   */
  public void setTransitionId(String transitionId) {
    this.transitionId = transitionId;
  }
  /**
   * Returns the activity instance id.
   * @return transport value
   */
  public String getActivityInstanceId() {
    return activityInstanceId;
  }
  /**
   * Sets the activity instance id.
   * @param activityInstanceId transport value
   */
  public void setActivityInstanceId(String activityInstanceId) {
    this.activityInstanceId = activityInstanceId;
  }
  /**
   * Returns the transition instance id.
   * @return transport value
   */
  public String getTransitionInstanceId() {
    return transitionInstanceId;
  }
  /**
   * Sets the transition instance id.
   * @param transitionInstanceId transport value
   */
  public void setTransitionInstanceId(String transitionInstanceId) {
    this.transitionInstanceId = transitionInstanceId;
  }
  /**
   * Returns the ancestor activity instance id.
   * @return transport value
   */
  public String getAncestorActivityInstanceId() {
    return ancestorActivityInstanceId;
  }
  /**
   * Sets the ancestor activity instance id.
   * @param ancestorActivityInstanceId transport value
   */
  public void setAncestorActivityInstanceId(String ancestorActivityInstanceId) {
    this.ancestorActivityInstanceId = ancestorActivityInstanceId;
  }
  /**
   * Returns the cancel current active activity instances.
   * @return transport value
   */
  public boolean isCancelCurrentActiveActivityInstances() {
    return cancelCurrentActiveActivityInstances;
  }
  /**
   * Sets the cancel current active activity instances.
   * @param cancelCurrentActiveActivityInstances transport value
   */
  public void setCancelCurrentActiveActivityInstances(boolean cancelCurrentActiveActivityInstances) {
    this.cancelCurrentActiveActivityInstances = cancelCurrentActiveActivityInstances;
  }

}
