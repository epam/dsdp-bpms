/*
 * Copyright 2025-2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.epam.digital.data.platform.bpms.extension.config;

import com.epam.digital.data.platform.dso.client.DigitalSealClient;
import com.epam.digital.data.platform.dso.client.DigitalSignatureClient;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.extension.service.dso.DsoDigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import tools.jackson.databind.ObjectMapper;

/**
 * Configuration for digital signature service bean to be used with digiatal-signature-opt component
 * integration enabled by default, to use another digital signature provider implement
 * DigitalSystemSignatureService and add a strategy
 */
@Configuration
@ConditionalOnProperty(value = "digital-signature.provider", havingValue = "dso")
@EnableFeignClients(clients = {
  DigitalSealClient.class,
  DigitalSignatureClient.class
})
public class DsoDigtalSignatureConfig {

  @Bean
  public DigitalSystemSignatureService digitalSystemSignatureService(
      DigitalSealClient digitalSealClient, HeaderBuilderFactory headerBuilderFactory,
      ObjectMapper objectMapper, ApplicationContextService applicationContextService,
      FormDataKeyProvider formDataKeyProvider) {
    return new DsoDigitalSystemSignatureService(digitalSealClient, headerBuilderFactory,
        objectMapper, applicationContextService, formDataKeyProvider);
  }

}
