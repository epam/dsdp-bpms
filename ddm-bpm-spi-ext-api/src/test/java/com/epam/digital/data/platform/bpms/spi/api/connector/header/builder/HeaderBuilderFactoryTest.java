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

package com.epam.digital.data.platform.bpms.spi.api.connector.header.builder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.epam.digital.data.platform.integration.idm.service.IdmService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class HeaderBuilderFactoryTest {

  @Test
  void testBuilderMethodChaining() {
    // Arrange
    var idmService = mock(IdmService.class);
    var headerBuilderFactory = new HeaderBuilderFactory(idmService);

    // Act
    var httpHeaders = headerBuilderFactory.builder()
        .contentTypeJson()
        .accessTokenHeader()
        .build();

    // Assert
    assertThat(httpHeaders).isNotNull();
    assertThat(httpHeaders).isInstanceOf(HttpHeaders.class);
  }
}


