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

package com.epam.digital.data.platform.bpms.extension.delegate.connector;

import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.spin.json.SpinJsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.epam.digital.data.platform.bpms.extension.digitalsignature.dto.SystemSignatureDto;
import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.delegate.BaseJavaDelegate;
import com.epam.digital.data.platform.dataaccessor.annotation.SystemVariable;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.Getter;
import lombok.Setter;
import lombok.val;
import lombok.extern.slf4j.Slf4j;

/**
 * The class represents an implementation of {@link BaseJavaDelegate} that is used for digital
 * signature of data
 */
@Slf4j
@Component(DigitalSystemSignatureDelegate.DELEGATE_NAME)
public class DigitalSystemSignatureDelegate extends BaseJavaDelegate {

  public static final String DELEGATE_NAME = "digitalSystemSignatureDelegate";

  @SystemVariable(name = "system_signature_storage_key")
  @Getter
  @Setter
  private NamedVariableAccessor<String> systemSignatureStorageKey;
  @SystemVariable(name = "payload", isTransient = true)
  @Getter
  @Setter
  private NamedVariableAccessor<SpinJsonNode> payloadVariable;
  @Autowired
  @Getter
  @Setter
  private DigitalSystemSignatureService digitalSignatureService;

  @Override
  public void executeInternal(DelegateExecution execution) throws JsonProcessingException {
    getSystemSignatureStorageKey().on(execution).set(StringUtils.EMPTY);
    val payload = getPayloadVariable().from(execution).get();
    if (Objects.nonNull(payload)) {
      var systemSignatureDto = SystemSignatureDto.builder().payload(payload).build();
      var storageKey = getDigitalSignatureService().sign(systemSignatureDto);
      getSystemSignatureStorageKey().on(execution).set(storageKey);
    } else {
      log.debug("Payload is null");
    }
  }

  @Override
  public String getDelegateName() {
    return DELEGATE_NAME;
  }
}
