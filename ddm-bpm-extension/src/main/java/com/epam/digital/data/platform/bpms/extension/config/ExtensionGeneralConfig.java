/*
 * Copyright 2021-2025 EPAM Systems.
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

import com.epam.digital.data.platform.bpms.extension.config.properties.ExternalSystemConfigurationProperties;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.datafactory.excerpt.client.ExcerptFeignClient;
import com.epam.digital.data.platform.datafactory.factory.client.DataFactoryFeignClient;
import com.epam.digital.data.platform.datafactory.factory.client.PlatformGatewayFeignClient;
import com.epam.digital.data.platform.datafactory.settings.client.UserSettingsFeignClient;
import com.epam.digital.data.platform.dso.client.config.DigitalOpsFeignConfig;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProviderImpl;
import lombok.val;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.BasicHttpClientConnectionManager;
import org.apache.hc.client5.http.socket.ConnectionSocketFactory;
import org.apache.hc.client5.http.socket.PlainConnectionSocketFactory;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactory;
import org.apache.hc.client5.http.ssl.TrustAllStrategy;
import org.apache.hc.core5.http.URIScheme;
import org.apache.hc.core5.http.config.Registry;
import org.apache.hc.core5.http.config.RegistryBuilder;
import org.apache.hc.core5.ssl.SSLContexts;
import org.camunda.connect.httpclient.soap.SoapHttpConnector;
import org.camunda.connect.httpclient.soap.impl.SoapHttpConnectorImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.zalando.logbook.spring.LogbookClientHttpRequestInterceptor;

import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.Map;

/**
 * The class represents a holder for beans of the general configuration. Each method produces a bean
 * and must be annotated with @Bean annotation to be managed by the Spring container. The method
 * should create, set up and return an instance of a bean.
 */
@Configuration
@EnableFeignClients(clients = {
    ExcerptFeignClient.class, 
    UserSettingsFeignClient.class,
    PlatformGatewayFeignClient.class
    }
)
public class ExtensionGeneralConfig {

  // Registers Feign client depended beans before client 
  @Bean
  @ConditionalOnProperty(value = "data-factory.enabled", havingValue = "true",
      matchIfMissing = true)
  public DataFactoryFeignClient dataFactoryFeignClient() {
    return null;
  }

  // Registers Feign clients depended beans before clients
  @Bean
  @ConditionalOnProperty(value = "digital-signature.provider", havingValue = "dso",
      matchIfMissing = true)
  public DigitalOpsFeignConfig digitalOpsFeignConfig() {
    return null;
  }

  @Bean
  @ConditionalOnMissingBean(RestTemplate.class)
  public RestTemplate restTemplate(RestTemplateBuilder builder,
      @Value("${spring.rest-template.ssl-checking-enabled:true}") String sslCheckingEnabled,
      LogbookClientHttpRequestInterceptor interceptor) throws GeneralSecurityException {
    RestTemplate result;
    if (BooleanUtils.toBoolean(sslCheckingEnabled)) {
      result = builder.additionalInterceptors(interceptor).build();
    } else {
      val sslContext = SSLContexts.custom().loadTrustMaterial(TrustAllStrategy.INSTANCE).build();
      val csf = new SSLConnectionSocketFactory(sslContext, NoopHostnameVerifier.INSTANCE);

      val connectionManager =
          new BasicHttpClientConnectionManager(createSocketFactoryRegistry(csf));

      val httpClient = HttpClients.custom().setConnectionManager(connectionManager).build();

      val requestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);

      result =
          builder.requestFactory(() -> requestFactory).additionalInterceptors(interceptor).build();
    }
    return result;
  }

  private static Registry<ConnectionSocketFactory> createSocketFactoryRegistry(
      SSLConnectionSocketFactory csf) {
    return RegistryBuilder.<ConnectionSocketFactory>create()
                             .register(URIScheme.HTTPS.id, csf)
                             .register(URIScheme.HTTP.id, PlainConnectionSocketFactory.getSocketFactory())
                             .build();
  }

  @Bean
  @ConfigurationProperties(prefix = "external-systems")
  public Map<String, ExternalSystemConfigurationProperties> externalSystemsConfiguration() {
    return new HashMap<>();
  }

  @Bean
  public FormDataKeyProvider formDataKeyProvider() {
    return new FormDataKeyProviderImpl();
  }

  @Bean
  public SoapHttpConnector soapHttpConnector() {
    return new SoapHttpConnectorImpl();
  }

  @Bean
  public HeaderBuilderFactory headerBuilderFactory() {
    return new HeaderBuilderFactory();
  }
}
