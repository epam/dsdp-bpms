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

package com.epam.digital.data.platform.bpms.extension.delegate.connector.keycloak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.epam.digital.data.platform.integration.idm.service.IdmService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdmServiceProviderTest {

  private IdmServiceProvider provider;

  @Mock
  private IdmService officerIdmService;
  @Mock
  private IdmService citizenIdmService;

  @BeforeEach
  void setUp() {
    provider = new IdmServiceProvider(citizenIdmService);
    provider.setOfficerIdmService(officerIdmService);
  }

  @Test
  void testGetIdmService_OfficerRealm_Success() {
    var result = provider.getIdmService("OFFICER");

    assertThat(result).isEqualTo(officerIdmService);
  }

  @Test
  void testGetIdmService_CitizenRealm_Success() {
    var result = provider.getIdmService("CITIZEN");

    assertThat(result).isEqualTo(citizenIdmService);
  }

  @Test
  void testGetIdmService_OfficerRealm_NullOfficerIdmService_ThrowsIllegalStateException() {
    provider.setOfficerIdmService(null);

    assertThatThrownBy(() -> provider.getIdmService("OFFICER"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Officer portal is disabled. Cannot access officer realm.");
  }

  @Test
  void testGetIdmService_InvalidRealm_ThrowsIllegalArgumentException() {
    assertThatThrownBy(() -> provider.getIdmService("INVALID"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Realm must be one of ['OFFICER', 'CITIZEN']");
  }
}
