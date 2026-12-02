/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.client;

import com.epam.digital.data.platform.bpms.api.dto.CountResultDto;
import com.epam.digital.data.platform.bpms.api.dto.DdmProcessInstanceCountQueryDto;
import com.epam.digital.data.platform.bpms.api.dto.DdmProcessInstanceQueryDto;
import com.epam.digital.data.platform.bpms.api.dto.PaginationQueryDto;
import com.epam.digital.data.platform.bpms.api.dto.ProcessInstanceDto;
import com.epam.digital.data.platform.bpms.api.dto.VariableValueDto;
import com.epam.digital.data.platform.bpms.api.dto.enums.DdmProcessInstanceStatus;
import com.epam.digital.data.platform.bpms.client.exception.AuthorizationException;
import com.epam.digital.data.platform.bpms.client.exception.NotFoundException;
import com.epam.digital.data.platform.bpms.client.exception.ProcessInstanceVariableNotFoundException;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.matching.EqualToPattern;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.matching.RequestPatternBuilder.newRequestPattern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProcessInstanceRestClientIT extends BaseIT {

  @Autowired
  private ProcessInstanceRestClient processInstanceRestClient;

  @Test
  void shouldReturnProcessInstancesCount() {
    restClientWireMock.stubFor(get(urlEqualTo("/api/process-instance/count?rootProcessInstances=true"))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(200)
            .withBody(objectMapper.writeValueAsString(new CountResultDto(1L))))
    );

    CountResultDto processInstancesCount = processInstanceRestClient.getProcessInstancesCount(
        DdmProcessInstanceCountQueryDto.builder()
            .rootProcessInstances(true)
            .build()
    );

    assertThat(processInstancesCount.getCount()).isOne();
  }

  @Test
  void shouldReturnProcessInstanceVariable() {
    var processInstanceId = "processInstanceId";
    var variableName = "variableName";
    var variableValue = "variableValue";

    var url = String
        .format("/api/process-instance/%s/variables/%s", processInstanceId, variableName);
    var varValueDto = new VariableValueDto();
    varValueDto.setValue(variableValue);
    restClientWireMock.stubFor(get(urlEqualTo(url))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(200)
            .withBody(objectMapper.writeValueAsString(varValueDto)))
    );

    var result = processInstanceRestClient
        .getProcessInstanceVariable(processInstanceId, variableName);

    assertThat(result.getValue()).isEqualTo(variableValue);
  }

  @Test
  void shouldThrowProcessInstanceVariableNotFound() {
    var processInstanceId = "processInstanceId";
    var variableName = "variableName404";

    var url = String
        .format("/api/process-instance/%s/variables/%s", processInstanceId, variableName);
    restClientWireMock.stubFor(get(urlEqualTo(url)).willReturn(aResponse().withStatus(404)));

    assertThrows(ProcessInstanceVariableNotFoundException.class,
        () -> processInstanceRestClient
            .getProcessInstanceVariable(processInstanceId, variableName));
  }

  @Test
  void shouldSaveProcessInstanceVariable() {
    var processInstanceId = "processInstanceId";
    var variableName = "variableName";
    var variableValue = "variableValue";

    var url = String
        .format("/api/process-instance/%s/variables/%s", processInstanceId, variableName);
    var varValueDto = new VariableValueDto();
    varValueDto.setValue(variableValue);
    restClientWireMock.stubFor(put(urlEqualTo(url))
        .withRequestBody(equalTo(objectMapper.writeValueAsString(varValueDto)))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(200)
            .withBody(objectMapper.writeValueAsString(varValueDto)))
    );

    processInstanceRestClient
        .putProcessInstanceVariable(processInstanceId, variableName, varValueDto);

    UrlPattern lowcodeKeyUrlPattern = new UrlPattern(new EqualToPattern(url), false);
    restClientWireMock.verify(1, newRequestPattern(RequestMethod.PUT, lowcodeKeyUrlPattern));
  }

  @Test
  void getProcessInstances() {
    var processInstanceQuery = DdmProcessInstanceQueryDto.builder()
        .rootProcessInstances(true)
        .build();
    var paginationQueryDto = PaginationQueryDto.builder()
        .firstResult(1).maxResults(2).build();

    restClientWireMock.stubFor(post(urlPathEqualTo("/api/extended/process-instance"))
        .withQueryParam("firstResult", equalTo("1"))
        .withQueryParam("maxResults", equalTo("2"))
        .withRequestBody(
            equalToJson("{\"rootProcessInstances\":true,\"sortBy\":null,\"sortOrder\":null}"))
        .willReturn(aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("[{\"id\":\"id\",\"processDefinitionId\":\"processDefinitionId\","
                + "\"processDefinitionName\":\"processDefinitionName\","
                + "\"startTime\":\"2021-12-07T13:51:31.000Z\","
                + "\"state\":\"PENDING\"}]")));

    var result = processInstanceRestClient.getProcessInstances(processInstanceQuery,
        paginationQueryDto);

    assertThat(result).hasSize(1)
        .element(0).hasFieldOrPropertyWithValue("id", "id")
        .hasFieldOrPropertyWithValue("processDefinitionId", "processDefinitionId")
        .hasFieldOrPropertyWithValue("processDefinitionName", "processDefinitionName")
        .hasFieldOrPropertyWithValue("startTime", LocalDateTime.of(2021, 12, 7, 13, 51, 31))
        .hasFieldOrPropertyWithValue("state", DdmProcessInstanceStatus.PENDING);
  }

  @Test
  void shouldReturnProcessInstanceById() {
    var id = "processId";
    var token = "test-token";
    var dto = new ProcessInstanceDto();
    dto.setId(id);
    dto.setDefinitionId("defId");

    restClientWireMock.stubFor(get(urlPathEqualTo("/api/process-instance/" + id))
        .withHeader("X-Access-Token", equalTo(token))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(200)
            .withBody(objectMapper.writeValueAsString(dto))));

    var result = processInstanceRestClient.getProcessInstanceById(token, id);

    assertThat(result.getId()).isEqualTo(id);
    assertThat(result.getDefinitionId()).isEqualTo("defId");
  }

  @Test
  void shouldThrow403WhenNotAuthorizedToAccessProcessInstance() {
    var id = "processId403";
    var token = "test-token";
    var errorDto = new SystemErrorDto("traceId403", "type", "Forbidden", "Forbidden", Map.of());

    restClientWireMock.stubFor(get(urlPathEqualTo("/api/process-instance/" + id))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(403)
            .withBody(objectMapper.writeValueAsString(errorDto))));

    var exception = assertThrows(AuthorizationException.class,
        () -> processInstanceRestClient.getProcessInstanceById(token, id));
    assertThat(exception.getTraceId()).isEqualTo("traceId403");
  }

  @Test
  void shouldThrow404WhenProcessInstanceNotFound() {
    var id = "processId404";
    var token = "test-token";
    var errorDto = new SystemErrorDto("traceId404", "type", "Not Found", "Not Found", Map.of());

    restClientWireMock.stubFor(get(urlPathEqualTo("/api/process-instance/" + id))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(404)
            .withBody(objectMapper.writeValueAsString(errorDto))));

    var exception = assertThrows(NotFoundException.class,
        () -> processInstanceRestClient.getProcessInstanceById(token, id));
    assertThat(exception.getTraceId()).isEqualTo("traceId404");
  }
}
