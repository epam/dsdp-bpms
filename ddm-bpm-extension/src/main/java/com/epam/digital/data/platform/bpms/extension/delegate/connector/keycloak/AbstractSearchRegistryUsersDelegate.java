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

package com.epam.digital.data.platform.bpms.extension.delegate.connector.keycloak;

import com.epam.digital.data.platform.bpms.spi.api.delegate.BaseJavaDelegate;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

public abstract class AbstractSearchRegistryUsersDelegate extends BaseJavaDelegate {

  protected static final String OFFICER_REALM = "officer";
  protected static final String CITIZEN_REALM = "citizen";

  private final IdmService citizenIdmService;

  @Nullable
  private IdmService officerIdmService;

  protected AbstractSearchRegistryUsersDelegate(IdmService citizenIdmService) {
    this.citizenIdmService = citizenIdmService;
  }

  @Autowired(required = false)
  public void setOfficerIdmService(
      @Nullable @Qualifier("officer-keycloak-client-service") IdmService officerIdmService) {
    this.officerIdmService = officerIdmService;
  }

  protected IdmService getIdmService(String realm) {
    return switch (realm) {
      case OFFICER_REALM -> getOfficerIdmService();
      case CITIZEN_REALM -> citizenIdmService;
      default -> throw new IllegalArgumentException("Realm must be one of ['officer', 'citizen']");
    };
  }

  private IdmService getOfficerIdmService() {
    if (officerIdmService == null) {
      throw new IllegalStateException("Officer portal is disabled. Cannot access officer realm.");
    }
    return officerIdmService;
  }

  @SuppressWarnings("unchecked")
  @Nullable
  protected Map<String, List<String>> toMultivaluedMap(@Nullable Map<String, Object> map) {
    if (Objects.isNull(map)) {
      return null;
    }
    var multivaluedMap = new HashMap<String, List<String>>();
    map.forEach((key, value) -> {
      var multipleValue = new ArrayList<String>();
      if (value instanceof Collection) {
        ((Collection<Object>) value).stream().map(Object::toString).forEach(multipleValue::add);
      } else {
        multipleValue.add(value.toString());
      }
      multivaluedMap.put(key, multipleValue);
    });
    return multivaluedMap;
  }
}
