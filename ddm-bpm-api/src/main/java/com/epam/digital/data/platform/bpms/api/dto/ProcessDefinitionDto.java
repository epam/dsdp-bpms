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
public class ProcessDefinitionDto {

  protected String id;
  protected String key;
  protected String category;
  protected String description;
  protected String name;
  protected int version;
  protected String resource;
  protected String deploymentId;
  protected String diagram;
  protected boolean suspended;
  protected String tenantId;
  protected String versionTag;
  protected Integer historyTimeToLive;
  protected boolean isStartableInTasklist;

  /**
   * Returns the id.
   * @return transport value
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the key.
   * @return transport value
   */
  public String getKey() {
    return key;
  }

  /**
   * Returns the category.
   * @return transport value
   */
  public String getCategory() {
    return category;
  }

  /**
   * Returns the description.
   * @return transport value
   */
  public String getDescription() {
    return description;
  }

  /**
   * Returns the name.
   * @return transport value
   */
  public String getName() {
    return name;
  }

  /**
   * Returns the version.
   * @return transport value
   */
  public int getVersion() {
    return version;
  }

  /**
   * Returns the resource.
   * @return transport value
   */
  public String getResource() {
    return resource;
  }

  /**
   * Returns the deployment id.
   * @return transport value
   */
  public String getDeploymentId() {
    return deploymentId;
  }

  /**
   * Returns the diagram.
   * @return transport value
   */
  public String getDiagram() {
    return diagram;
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
   * Returns the version tag.
   * @return transport value
   */
  public String getVersionTag() {
    return versionTag;
  }

  /**
   * Returns the history time to live.
   * @return transport value
   */
  public Integer getHistoryTimeToLive() {
    return historyTimeToLive;
  }

  /**
   * Returns the startable in tasklist.
   * @return transport value
   */
  public boolean isStartableInTasklist() {
    return isStartableInTasklist;
  }

  /**
   * Sets the id.
   * @param value transport value
   */
  public void setId(String value) {
    this.id = value;
  }

  /**
   * Sets the key.
   * @param value transport value
   */
  public void setKey(String value) {
    this.key = value;
  }

  /**
   * Sets the category.
   * @param value transport value
   */
  public void setCategory(String value) {
    this.category = value;
  }

  /**
   * Sets the description.
   * @param value transport value
   */
  public void setDescription(String value) {
    this.description = value;
  }

  /**
   * Sets the name.
   * @param value transport value
   */
  public void setName(String value) {
    this.name = value;
  }

  /**
   * Sets the version.
   * @param value transport value
   */
  public void setVersion(int value) {
    this.version = value;
  }

  /**
   * Sets the resource.
   * @param value transport value
   */
  public void setResource(String value) {
    this.resource = value;
  }

  /**
   * Sets the deployment id.
   * @param value transport value
   */
  public void setDeploymentId(String value) {
    this.deploymentId = value;
  }

  /**
   * Sets the diagram.
   * @param value transport value
   */
  public void setDiagram(String value) {
    this.diagram = value;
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
   * Sets the version tag.
   * @param value transport value
   */
  public void setVersionTag(String value) {
    this.versionTag = value;
  }

  /**
   * Sets the history time to live.
   * @param value transport value
   */
  public void setHistoryTimeToLive(Integer value) {
    this.historyTimeToLive = value;
  }

  /**
   * Sets the startable in tasklist.
   * @param value transport value
   */
  public void setStartableInTasklist(boolean value) {
    this.isStartableInTasklist = value;
  }

}
