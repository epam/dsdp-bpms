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
package com.epam.digital.data.platform.bpms.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.sql.Connection;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.autoconfigure.orm.jpa.JpaBaseConfiguration;
import lombok.val;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class GeneralConfigTest {

  @Mock
  private DataSource dataSourceMock;

  private GeneralConfig testInstance;

  @BeforeEach
  void setUp() throws Exception {
    var connectionMock = mock(Connection.class);
    when(connectionMock.isValid(anyInt())).thenReturn(true);
    when(dataSourceMock.getConnection()).thenReturn(connectionMock);
    this.testInstance = new GeneralConfig();
  }

  @Test
  void shoulConfigureDatabaseStartupValidator() throws Exception {
    // Given
    int expectedInterval = 10;
    int expectedTimeout = 100;
    // When
    val actual =
        testInstance.databaseStartupValidator(dataSourceMock, expectedInterval, expectedTimeout);
    actual.afterPropertiesSet();
    // Then
    verify(dataSourceMock).getConnection();
  }

  @Test
  void shouldConfigureBeanFactoryPostProcessor() {
    // Given
    val postProcessor = GeneralConfig.dependsOnPostProcessor();
    var mockBeanFactory = mock(ConfigurableListableBeanFactory.class);

    String[] jpaBeanNames = {"UnoJpaBaseConfiguration", "DuoJpaBaseConfiguration"};

    val mockJpaBeanDef = mock(RootBeanDefinition.class);

    when(mockBeanFactory.getBeanNamesForType(JpaBaseConfiguration.class)).thenReturn(jpaBeanNames);
    when(mockBeanFactory.getBeanDefinition(anyString())).thenReturn(mockJpaBeanDef);

    // When
    postProcessor.postProcessBeanFactory(mockBeanFactory);

    // Then
    assertNotNull(postProcessor, "dependsOnPostProcessor should be created");
    verify(mockJpaBeanDef, times(jpaBeanNames.length)).setDependsOn("databaseStartupValidator");
  }

}
