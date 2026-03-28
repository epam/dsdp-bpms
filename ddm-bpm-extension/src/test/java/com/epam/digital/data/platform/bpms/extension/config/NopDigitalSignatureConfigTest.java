/*
 * Copyright 2025 EPAM Systems.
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.apache.commons.lang3.StringUtils;
import org.camunda.spin.Spin;
import org.junit.jupiter.api.Test;
import com.epam.digital.data.platform.bpms.extension.digitalsignature.dto.SystemSignatureDto;
import lombok.val;

public class NopDigitalSignatureConfigTest {

  @Test
  public void shouldCreateNopSignatureService() throws Exception {
    // Given
    val dto = SystemSignatureDto.builder().payload(Spin.JSON("{}")).build();
    val testInstance = new NopDigitalSignatureConfig();
    // When
    val actual = testInstance.digitalSystemSignatureService().sign(dto);
    // Then
    assertEquals(StringUtils.EMPTY, actual, "NOP digital signature provider must return blank string");
  }

}

