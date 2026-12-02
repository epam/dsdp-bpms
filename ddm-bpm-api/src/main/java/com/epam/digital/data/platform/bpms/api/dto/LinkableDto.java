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

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Client transport representation adapted from Camunda, preserving its JSON properties.
 *
 * <p>Engine conversion methods are omitted so HTTP consumers do not need the engine runtime.
 */
public abstract class LinkableDto {

  protected List<AtomLink> links = new ArrayList<>();

  /**
   * Returns the links.
   * @return transport value
   */
  public List<AtomLink> getLinks() {
    return links;
  }

  /**
   * Creates or updates the transport representation.
   * @param link transport value
   */
  public void addLink(AtomLink link) {
    links.add(link);
  }

  /**
   * Creates or updates the transport representation.
   * @param linkUri transport value
   * @param method transport value
   * @param relation transport value
   */
  public void addReflexiveLink(URI linkUri, String method, String relation) {
    var link = generateLink(linkUri, method, relation);
    links.add(link);
  }

  /**
   * Creates or updates the transport representation.
   * @param linkUri transport value
   * @param method transport value
   * @param relation transport value
   * @return transport value
   */
  public AtomLink generateLink(URI linkUri, String method, String relation) {
    var link = new AtomLink(relation, linkUri.toString(), method);
    return link;
  }

}
