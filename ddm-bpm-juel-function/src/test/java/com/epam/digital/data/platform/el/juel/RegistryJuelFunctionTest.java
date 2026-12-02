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

package com.epam.digital.data.platform.el.juel;

import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

@ExtendWith(MockitoExtension.class)
class RegistryJuelFunctionTest {

  @Mock
  private ApplicationContext applicationContext;
  @Mock
  private Environment environment;
  @InjectMocks
  private RegistryJuelFunction juelFunction;

  @BeforeEach
  void setApplicationContext() {
    juelFunction.setApplicationContext(applicationContext);
    Mockito.doReturn(environment).when(applicationContext).getEnvironment();
  }

  @Test
  void registryJuelFunctionTest() {
    Mockito.doReturn("uk").when(environment).getProperty("global.language", String.class);
    Mockito.doReturn(Set.of("en", "uk")).when(environment)
        .getProperty("global.supported-languages", Set.class);

    var actualRegistry = RegistryJuelFunction.registry();

    Assertions.assertThat(actualRegistry)
        .hasFieldOrPropertyWithValue("language", "uk")
        .hasFieldOrPropertyWithValue("supportedLanguages", Set.of("uk", "en"));
  }
}
