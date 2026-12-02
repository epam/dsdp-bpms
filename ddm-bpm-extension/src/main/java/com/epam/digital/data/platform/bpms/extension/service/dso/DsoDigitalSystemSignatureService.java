/*
 * Copyright 2022-2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.extension.service.dso;

import com.epam.digital.data.platform.bpms.extension.digitalsignature.dto.SystemSignatureDto;
import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.dso.api.dto.SignRequestDto;
import com.epam.digital.data.platform.dso.client.DigitalSealClient;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.model.ApplicationStepInfo.Form;
import com.epam.digital.data.platform.model.ApplicationStepInfo.Status;
import com.epam.digital.data.platform.model.ApplicationStepInfo.StepType;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.camunda.bpm.engine.context.DelegateExecutionContext;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class DsoDigitalSystemSignatureService implements DigitalSystemSignatureService {

  private final DigitalSealClient digitalSealRestClient;
  private final HeaderBuilderFactory headerBuilderFactory;
  private final ObjectMapper objectMapper;
  private final ApplicationContextService applicationContextService;
  private final FormDataKeyProvider formDataKeyProvider;

  public String sign(SystemSignatureDto systemSignatureDto) {
    log.debug("Start sending data to sign");

    val data = systemSignatureDto.getPayload().toString();
    val reqBody = SignRequestDto.builder().data(data).build();
    val headers = headerBuilderFactory.builder().contentTypeJson().accessTokenHeader().build().toSingleValueMap();
    val response = digitalSealRestClient.sign(reqBody, headers);
    log.debug("Got digital signature");

    Map<String, Object> dataWithSignature =
        objectMapper.readValue(data, new TypeReference<>() {});
    dataWithSignature.put("signature", response.getSignature());

    var form = Form.builder()
        .data(dataWithSignature)
        .build();

    var step = new ApplicationStepInfo(
        null,
        StepType.SIGNATURE_UPLOAD,
        Status.SUCCESS,
        form,
        null
    );

    var execution = DelegateExecutionContext.getCurrentDelegationExecution();
    var key = generateStorageKey(systemSignatureDto, execution);
    val rootProcessInstanceId = ((ExecutionEntity) execution).getRootProcessInstanceId();

    log.debug("Start putting signature to MongoDB. contextId(root): {}, key: {}",
        rootProcessInstanceId, key);

    applicationContextService.steps().put(rootProcessInstanceId, key, step);

    log.debug("Signature put successfully. key: {}", key);
    return key;
  }

  private String generateStorageKey(SystemSignatureDto systemSignatureDto,
                                    DelegateExecution execution) {
    return Optional.ofNullable(systemSignatureDto.getIndex())
        .map(index -> formDataKeyProvider
            .generateBatchSystemSignatureKey(execution.getProcessInstanceId(), index))
        .orElseGet(() -> formDataKeyProvider.generateSystemSignatureKey(
            ((ExecutionEntity) execution).getRootProcessInstanceId(),
            execution.getProcessInstanceId()));
  }
}