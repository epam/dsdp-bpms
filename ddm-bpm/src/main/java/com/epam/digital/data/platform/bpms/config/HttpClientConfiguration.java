/*
 * Copyright 2026 EPAM Systems.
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

import io.micrometer.core.instrument.MeterRegistry;
import org.apache.hc.client5.http.observation.MetricConfig;
import org.apache.hc.client5.http.observation.binder.ConnPoolMeters;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.openfeign.clientconfig.HttpClient5FeignConfiguration.HttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * HTTP client configuration for outbound Feign clients.
 *
 * <p>When {@code spring.cloud.openfeign.httpclient.hc5.enabled=true}, Spring Cloud OpenFeign
 * auto-configures a {@link org.apache.hc.client5.http.impl.classic.CloseableHttpClient} backed
 * by a {@link org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager}. Pool size
 * is controlled via {@code spring.cloud.openfeign.httpclient.max-connections} and
 * {@code spring.cloud.openfeign.httpclient.max-connections-per-route}.
 *
 * <p>This class registers an {@link HttpClientBuilderCustomizer} that binds
 * {@link ConnPoolMeters} to the {@link MeterRegistry}, exposing HC5 connection-pool
 * gauges ({@code http.client.pool.leased}, {@code http.client.pool.available},
 * {@code http.client.pool.pending}) via the {@code httpclient5-observation} library.
 */
@Configuration
public class HttpClientConfiguration {

  /**
   * Registers an {@link HttpClientBuilderCustomizer} that attaches HC5 connection-pool
   * metrics to the Feign {@code HttpClientBuilder} during its construction.
   *
   * <p>Activated only when HC5 is the chosen Feign transport
   * ({@code spring.cloud.openfeign.httpclient.hc5.enabled=true}).
   *
   * @param meterRegistry registry to bind pool gauges to
   * @return customizer that calls {@link ConnPoolMeters#bindTo} on the builder
   */
  @Bean
  @ConditionalOnProperty(prefix = "spring.cloud.openfeign.httpclient.hc5", name = "enabled",
      havingValue = "true")
  public HttpClientBuilderCustomizer hc5ConnectionPoolMetrics(MeterRegistry meterRegistry) {
    var metricConfig = MetricConfig.builder().prefix("http.client").build();
    return builder -> ConnPoolMeters.bindTo(builder, meterRegistry, metricConfig);
  }
}
