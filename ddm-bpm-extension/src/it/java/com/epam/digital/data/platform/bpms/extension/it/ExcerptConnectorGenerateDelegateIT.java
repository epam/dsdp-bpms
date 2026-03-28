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

package com.epam.digital.data.platform.bpms.extension.it;

import com.epam.digital.data.platform.excerpt.model.ExcerptEntityId;
import com.epam.digital.data.platform.excerpt.model.ExcerptEventDto;
import org.assertj.core.api.Assertions;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.Test;
import org.springframework.util.CollectionUtils;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExcerptConnectorGenerateDelegateIT extends BaseIT {

  @Test
  @Deployment(resources = "/bpmn/connector/testGenerateExcerpt.bpmn")
  void shouldGenerateExcerptWithoutLanguage() throws Exception {
    var requestDto = new ExcerptEventDto();
    requestDto.setExcerptType("subject-laboratories-accreditation-excerpt");
    requestDto.setExcerptInputData(Map.of("subjectId", "1234"));
    requestDto.setRequiresSystemSignature(true);

    var requestBody = objectMapper.writeValueAsString(requestDto);

    excerptServiceWireMock.addStubMapping(
        stubFor(
            post(urlPathEqualTo("/excerpt-mock-service/excerpts"))
                .withRequestBody(equalTo(requestBody))
                .willReturn(
                    aResponse()
                        .withBody(
                            objectMapper.writeValueAsString(
                                new ExcerptEntityId(
                                    UUID.fromString("d564f2ab-eec6-11eb-9efa-0a580a820439"))))
                        .withStatus(200))));

    var processInstance = runtimeService
        .startProcessInstanceByKey("test_generate_excerpt_without_language");

    var processInstanceList = runtimeService.createProcessInstanceQuery()
        .processInstanceId(processInstance.getId()).list();
    Assertions.assertThat(CollectionUtils.isEmpty(processInstanceList)).isTrue();
  }

  @Test
  @Deployment(resources = "/bpmn/connector/testGenerateExcerpt.bpmn")
  void shouldGenerateExcerpt() throws Exception {
    var requestDto = new ExcerptEventDto();
    requestDto.setExcerptType("subject-laboratories-accreditation-excerpt");
    requestDto.setExcerptInputData(Map.of("subjectId", "1234"));
    requestDto.setRequiresSystemSignature(true);
    requestDto.setExcerptLanguage(Locale.ENGLISH.getLanguage());

    var requestBody = objectMapper.writeValueAsString(requestDto);

    excerptServiceWireMock.addStubMapping(
            stubFor(
                    post(urlPathEqualTo("/excerpt-mock-service/excerpts"))
                            .withRequestBody(equalTo(requestBody))
                            .willReturn(
                                    aResponse()
                                            .withBody(
                                                    objectMapper.writeValueAsString(
                                                            new ExcerptEntityId(
                                                                    UUID.fromString("d564f2ab-eec6-11eb-9efa-0a580a820439"))))
                                            .withStatus(200))));

    var processInstance = runtimeService
            .startProcessInstanceByKey("test_generate_excerpt");

    var processInstanceList = runtimeService.createProcessInstanceQuery()
            .processInstanceId(processInstance.getId()).list();
    Assertions.assertThat(CollectionUtils.isEmpty(processInstanceList)).isTrue();
  }

  @Test
  @Deployment(resources = "/bpmn/connector/testGenerateExcerpt.bpmn")
  void shouldThrowExceptionOnInvalidLanguage() {
    var ex = assertThrows(IllegalArgumentException.class, () -> runtimeService
            .startProcessInstanceByKey("test_generate_excerpt_invalid_language"));
    assertThat(ex.getMessage()).isEqualTo("Language is not in a list of ISO languages: non_iso_language");
  }
}
