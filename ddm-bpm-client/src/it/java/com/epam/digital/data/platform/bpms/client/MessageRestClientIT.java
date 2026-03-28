/*
 * Copyright 2025 EPAM Systems.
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

import com.epam.digital.data.platform.bpms.api.dto.CamundaMessageCorrelationDto;
import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.matching.EqualToPattern;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.matching.RequestPatternBuilder.newRequestPattern;

class MessageRestClientIT extends BaseIT {

  @Autowired
  private MessageRestClient messageRestClient;

  @Test
  void shouldSendMessageToProcess() {
    var token = "some-token";

    var requestDto = new CamundaMessageCorrelationDto();
    requestDto.setMessageName("test");
    requestDto.setProcessInstanceId("processInstanceId");
    requestDto.setBusinessKey("businessKey");
    requestDto.setProcessVariables(Map.of("variable1", "value1"));

    restClientWireMock.stubFor(post(urlPathEqualTo("/api/message"))
        .withHeader("X-Access-Token", equalTo(token))
        .withRequestBody(equalToJson("{\"messageName\":\"test\",\"processInstanceId\":\"processInstanceId\","
            + "\"businessKey\":\"businessKey\",\"processVariables\":{\"variable1\": \"value1\"}}"))
        .willReturn(aResponse()
            .withHeader("Content-Type", "application/json")
            .withStatus(204)));

    messageRestClient.deliverMessage(token, requestDto);

    UrlPattern urlPattern = new UrlPattern(new EqualToPattern("/api/message"), false);
    restClientWireMock.verify(1, newRequestPattern(RequestMethod.POST, urlPattern));
  }
}
