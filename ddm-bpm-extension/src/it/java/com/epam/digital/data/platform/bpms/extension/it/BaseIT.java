/*
 * Copyright 2023 EPAM Systems.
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

import com.epam.digital.data.platform.bpms.extension.audit.BpmsAuditFacade;
import com.epam.digital.data.platform.bpms.extension.it.builder.StubData;
import com.epam.digital.data.platform.bpms.extension.it.config.ExternalContextConfig;
import com.epam.digital.data.platform.bpms.extension.it.util.TestUtils;
import com.epam.digital.data.platform.storage.form.dto.FormDataDto;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.form.impl.FormDataKeyProviderImpl;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.google.common.io.ByteStreams;
import jakarta.inject.Inject;
import lombok.SneakyThrows;
import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.ProcessEngine;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpMethod;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@EnableFeignClients
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@EmbeddedKafka
@Import(ExternalContextConfig.class)
public abstract class BaseIT {

  protected static final String EXCERPT_SERVICE_MOCK_SERVER = "/excerpt-mock-service";

  @MockitoSpyBean
  protected BpmsAuditFacade bpmsAuditFacade;

  @Inject
  protected RuntimeService runtimeService;
  @Inject
  protected HistoryService historyService;
  @Inject
  protected TaskService taskService;
  @Inject
  protected ProcessEngine engine;
  @Inject
  protected ObjectMapper objectMapper;
  @Autowired
  protected ApplicationContextService applicationContextService;
  @Inject
  protected MessagePayloadStorageService messagePayloadStorageService;
  protected FormDataKeyProvider formDataKeyProvider;

  @Inject
  @Qualifier("keycloakMockServer")
  protected WireMockServer keycloakMockServer;
  @Inject
  @Qualifier("excerptServiceWireMock")
  protected WireMockServer excerptServiceWireMock;
  @Inject
  @Qualifier("digitalSignatureMockServer")
  protected WireMockServer digitalSignatureMockServer;
  @Inject
  @Qualifier("userSettingsWireMock")
  protected WireMockServer userSettingsWireMock;
  @Value("${keycloak.citizen.realm}")
  protected String citizenRealm;
  @Value("${keycloak.officer.realm}")
  protected String officerRealm;
  @Value("${keycloak.system-user.realm}")
  protected String systemRealm;

  protected static String validAccessToken;

  @BeforeAll
  public static void setup() throws IOException {
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    validAccessToken = new String(ByteStreams.toByteArray(Objects
        .requireNonNull(BaseIT.class.getResourceAsStream("/json/testuserAccessToken.json"))));
  }

  @BeforeEach
  public void setAuthorization() {
    runtimeService.createProcessInstanceQuery().list().forEach(
        processInstance -> runtimeService
            .deleteProcessInstance(processInstance.getId(), "test clear"));
    formDataKeyProvider = new FormDataKeyProviderImpl();
    LocaleContextHolder.setLocale(Locale.of("uk"));
    mockConnectToKeycloak(systemRealm);
  }

  protected void completeTask(String taskId, String processInstanceId, String formData) {
    var storageKey = formDataKeyProvider.generateKey(taskId, processInstanceId);
    var formDataDto = deserializeFormData(formData);
    var form = ApplicationStepInfo.Form.builder().key(storageKey).token(formDataDto.getAccessToken()).language(formDataDto.getLanguage())
        .data(formDataDto.getData()).build();

    ApplicationStepInfo applicationStepInfo = new ApplicationStepInfo(
        processInstanceId,
        ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.PENDING,
        form,
        null
    );
    applicationContextService.steps().put(processInstanceId, storageKey, applicationStepInfo);
    String id = taskService.createTaskQuery().taskDefinitionKey(taskId).singleResult().getId();
    taskService.complete(id);
  }

  protected FormDataDto deserializeFormData(String formData) {
    try {
      return this.objectMapper.readValue(TestUtils.getContent(formData), FormDataDto.class);
    } catch (JacksonException var4) {
      throw new IllegalStateException("Couldn't deserialize form data", var4);
    }
  }

  protected void stubExcerptServiceRequest(StubData data) {
    var uriBuilder = Objects.nonNull(data.getUri()) ? data.getUri() :
        UriComponentsBuilder.fromPath(EXCERPT_SERVICE_MOCK_SERVER).pathSegment(data.getResource());
    excerptServiceWireMock.stubFor(getMappingBuilder(data, uriBuilder));
  }

  @SneakyThrows
  protected String convertJsonToString(String jsonFilePath) {
    return TestUtils.getContent(jsonFilePath);
  }

  private MappingBuilder getMappingBuilder(StubData data, UriComponentsBuilder uriBuilder) {
    if (Objects.nonNull(data.getResourceId())) {
      uriBuilder.pathSegment(data.getResourceId());
    }

    var mappingBuilder = getMappingBuilderForMethod(data.getHttpMethod(),
        uriBuilder.encode().toUriString());
    data.getHeaders().forEach((key, value) -> mappingBuilder.withHeader(key, equalTo(value)));
    mappingBuilder.withHeader("Content-Type",
        equalTo(org.springframework.http.MediaType.APPLICATION_JSON_VALUE));

    data.getQueryParams()
        .forEach((key, value) -> mappingBuilder.withQueryParam(key, equalTo(value)));

    if (Objects.nonNull(data.getRequestBody())) {
      mappingBuilder.withRequestBody(equalToJson(TestUtils.getContent(data.getRequestBody())));
    }

    mappingBuilder
        .willReturn(aResponse().withStatus(200)
            .withHeader("Content-Type", org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
            .withBody(TestUtils.getContent(data.getResponse())));
    return mappingBuilder;
  }

  private MappingBuilder getMappingBuilderForMethod(HttpMethod method, String uri) {
    return switch (method.name()) {
      case "GET" -> get(urlPathEqualTo(uri));
      case "POST" -> post(urlPathEqualTo(uri));
      case "PUT" -> put(urlPathEqualTo(uri));
      case "DELETE" -> delete(urlPathEqualTo(uri));
      default -> throw new NullPointerException("Stub method isn't defined");
    };
  }

  protected void mockConnectToKeycloak(String realmName) {
    keycloakMockServer.
        stubFor(post(urlPathEqualTo("/realms/" + realmName + "/protocol/openid-connect/token"))
            .withRequestBody(equalTo("grant_type=client_credentials"))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString("/json/keycloak/keycloakConnectResponse.json"))));
  }

  protected void mockKeycloakGetUserByUsername(String username, String realm, String responseBody) {
    keycloakMockServer.
        stubFor(get(urlPathEqualTo(String.format("/admin/realms/%s/users", realm)))
            .withQueryParam("username", equalTo(username))
            .withQueryParam("exact", equalTo(Boolean.TRUE.toString()))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString(responseBody))));
  }

  protected void mockGetKeycloakGetUserById(String userId, String realm, String responseBody) {
    keycloakMockServer.
        stubFor(get(urlPathEqualTo(String.format("/admin/realms/%s/users/%s", realm, userId)))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString(responseBody))));
  }

  protected void mockKeycloakUpdateUser(String userId, String realm, String requestBody) {
    var roleMappingsUrl = String.format("/admin/realms/%s/users/%s", realm, userId);
    keycloakMockServer.
        stubFor(put(urlPathEqualTo(roleMappingsUrl)).withRequestBody(
                equalToJson(convertJsonToString(requestBody)))
            .willReturn(aResponse().withStatus(200)));
  }

  protected void mockKeycloakGetUsersByAttributes(String realm, String requestBody,
      String responseBody) {
    keycloakMockServer.
        stubFor(post(urlPathEqualTo(String.format("/realms/%s/users/v2/search-by-attributes", realm)))
            .withRequestBody(equalToJson(requestBody))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString(responseBody))));
  }

  protected void mockKeycloakSearchUsersByAttributesV2(String realm, String requestBody,
      String responseBody) {
    keycloakMockServer.
        stubFor(post(
            urlPathEqualTo(String.format("/realms/%s/users/v2/search-by-attributes", realm)))
            .withRequestBody(equalToJson(convertJsonToString(requestBody)))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString(responseBody))));
  }

  protected void mockKeycloakSearchUsersByRoleAndAttributes(String realm, String requestBody,
      String responseBody) {
    keycloakMockServer.
        stubFor(post(
            urlPathEqualTo(
                String.format("/realms/%s/users/search-by-role-and-attributes", realm)))
            .withRequestBody(equalToJson(convertJsonToString(requestBody)))
            .willReturn(aResponse().withStatus(200)
                .withHeader("Content-type", "application/json")
                .withBody(convertJsonToString(responseBody))));
  }

}
