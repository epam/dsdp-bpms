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

import com.epam.digital.data.platform.bpms.spi.api.juel.AbstractApplicationContextAwareJuelFunction;
import com.epam.digital.data.platform.el.juel.dto.RegistryDto;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Class with JUEL function that resolves a registry object
 *
 * @see RegistryJuelFunction#registry() The function itself
 */
@Component
public class RegistryJuelFunction extends AbstractApplicationContextAwareJuelFunction {

  private static final String REGISTRY_FUNCTION_NAME = "registry";

  private static final String LANGUAGE_PROPERTY = "global.language";
  private static final String SUPPORTED_LANGUAGES_PROPERTY = "global.supported-languages";

  protected RegistryJuelFunction() {
    super(REGISTRY_FUNCTION_NAME);
  }

  /**
   * Retrieves the registry information:
   * <li>{@code language} is got from config property {@code global.language}</li>
   * <li>{@code supportedLanguages} is got from config property
   * {@code global.supported-languages}</li>
   *
   * @return A {@link RegistryDto} object containing the language and supported languages of the
   * registry.
   */
  @SuppressWarnings("unchecked")
  public static RegistryDto registry() {
    var language = getPropertyValue(LANGUAGE_PROPERTY, String.class);
    var supportedLanguages = getPropertyValue(SUPPORTED_LANGUAGES_PROPERTY, Set.class);

    return RegistryDto.builder()
        .language(language)
        .supportedLanguages(supportedLanguages)
        .build();
  }
}
