/*
 * Copyright 2023-2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.config;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.core.util.Yaml;
import io.swagger.v3.oas.models.OpenAPI;

import java.io.IOException;

import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI openAPI() {
    try {
      var extendedOpenapiStream = this.getClass().getClassLoader()
          .getResourceAsStream("openapi/swagger.yml");
      var openapiStream = this.getClass().getClassLoader().getResourceAsStream("openapi.json");

      var jsonMapper = Json.mapper();
      var yamlMapper = Yaml.mapper();

      var openapiJsonNode = jsonMapper.readValue(openapiStream, JsonNode.class);
      openapiJsonNode = yamlMapper.readerForUpdating(openapiJsonNode)
          .readValue(extendedOpenapiStream);

      var openApi = jsonMapper.convertValue(openapiJsonNode, OpenAPI.class);
      openApi.servers(openApi.getServers()
          .subList(openApi.getServers().size() - 2, openApi.getServers().size()));
      return openApi;
    } catch (IOException e) {
      throw new BeanCreationException("Couldn't parse the OpenApi object", e);
    }
  }
}
