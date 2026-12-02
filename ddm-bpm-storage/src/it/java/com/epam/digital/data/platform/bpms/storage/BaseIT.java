/*
 * Copyright 2021-2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.storage;

import com.epam.digital.data.platform.bpms.storage.config.ExternalContextConfig;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.form.impl.FormDataKeyProviderImpl;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(ExternalContextConfig.class)
@EmbeddedKafka
public abstract class BaseIT {

  @Autowired
  protected RuntimeService runtimeService;
  @Autowired
  protected TaskService taskService;
  @Autowired
  protected ApplicationContextService applicationContextService;
  @Autowired
  protected MessagePayloadStorageService messagePayloadStorageService;
  protected FormDataKeyProvider formDataKeyProvider = new FormDataKeyProviderImpl();

  @Autowired
  protected WireMockServer digitalDocumentService;
  @Autowired
  protected WireMockServer keycloakMockServer;

  @BeforeEach
  public void setUp() {
    // Reset WireMock stubs before each test to avoid duplicate stub mapping IDs in wiremock-standalone
    digitalDocumentService.resetAll();
    keycloakMockServer.resetAll();
  }
  
  @AfterEach
  public void cleanUp() {
    if (applicationContextService instanceof ExternalContextConfig.MockApplicationContextService mockService) {
      mockService.cleanUp();
    }
  }
}
