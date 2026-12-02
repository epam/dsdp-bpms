/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.extension.delegate;

import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Locale;

public final class LanguageUtils {

  private LanguageUtils() {
  }

  public static void validateLanguage(String localeLanguage) {
    if (StringUtils.isNotBlank(localeLanguage)) {
      var isValidLanguage = Arrays.asList(Locale.getISOLanguages()).contains(localeLanguage);
      if (!isValidLanguage) {
        throw new IllegalArgumentException(
            "Language is not in a list of ISO languages: " + localeLanguage);
      }
    }
  }
}
