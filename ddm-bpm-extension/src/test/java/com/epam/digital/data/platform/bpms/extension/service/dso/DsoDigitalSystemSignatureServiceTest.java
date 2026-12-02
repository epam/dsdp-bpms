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

package com.epam.digital.data.platform.bpms.extension.service.dso;

import com.epam.digital.data.platform.bpms.extension.digitalsignature.dto.SystemSignatureDto;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.dso.api.dto.SignRequestDto;
import com.epam.digital.data.platform.dso.api.dto.SignResponseDto;
import com.epam.digital.data.platform.dso.client.DigitalSealClient;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.model.ApplicationStepInfo.Status;
import com.epam.digital.data.platform.model.ApplicationStepInfo.StepType;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.form.service.FormDataKeyProvider;
import org.camunda.bpm.engine.context.DelegateExecutionContext;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.camunda.spin.Spin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DsoDigitalSystemSignatureServiceTest {

  private static final String PROCESS_INSTANCE_ID = "proc-instance-id";
  private static final String ROOT_PROCESS_INSTANCE_ID = "root-proc-instance-id";
  private static final String SIGNATURE_KEY = "signature-storage-key";
  private static final String BATCH_SIGNATURE_KEY = "batch-signature-storage-key";
  private static final String SIGNATURE_VALUE = "signatureValue";

  @Mock
  private DigitalSealClient digitalSealClient;
  @Mock(answer = org.mockito.Answers.RETURNS_DEEP_STUBS)
  private HeaderBuilderFactory headerBuilderFactory;
  @Mock
  private ObjectMapper objectMapper;
  @Mock
  private ApplicationContextService applicationContextService;
  @Mock
  private ApplicationContextService.Service stepsService;
  @Mock
  private FormDataKeyProvider formDataKeyProvider;
  @Mock
  private ExecutionEntity executionEntity;
  @Mock
  private SignResponseDto signResponseDto;

  @Captor
  private ArgumentCaptor<ApplicationStepInfo> stepCaptor;
  @Captor
  private ArgumentCaptor<SignRequestDto> signRequestCaptor;

  private DsoDigitalSystemSignatureService service;
  private MockedStatic<DelegateExecutionContext> delegateExecutionContextStatic;

  @BeforeEach
  void setUp() {
    service = new DsoDigitalSystemSignatureService(
        digitalSealClient,
        headerBuilderFactory,
        objectMapper,
        applicationContextService,
        formDataKeyProvider
    );

    delegateExecutionContextStatic = Mockito.mockStatic(DelegateExecutionContext.class);
    delegateExecutionContextStatic
        .when(DelegateExecutionContext::getCurrentDelegationExecution)
        .thenReturn(executionEntity);

    when(executionEntity.getProcessInstanceId()).thenReturn(PROCESS_INSTANCE_ID);
    when(executionEntity.getRootProcessInstanceId()).thenReturn(ROOT_PROCESS_INSTANCE_ID);
    when(applicationContextService.steps()).thenReturn(stepsService);
    when(signResponseDto.getSignature()).thenReturn(SIGNATURE_VALUE);
    when(digitalSealClient.sign(any(SignRequestDto.class), anyMap())).thenReturn(signResponseDto);

  }

  @AfterEach
  void tearDown() {
    delegateExecutionContextStatic.close();
  }

  @Test
  void sign_withoutIndex_usesSystemSignatureKey() {
    var payload = Map.of("field1", "value1");
    var spinPayload = Spin.JSON(payload);
    var dto = SystemSignatureDto.builder().payload(spinPayload).build();

    var dataMap = new HashMap<String, Object>(payload);
    when(objectMapper.readValue(eq(spinPayload.toString()), any(TypeReference.class)))
        .thenReturn(dataMap);
    when(formDataKeyProvider.generateSystemSignatureKey(ROOT_PROCESS_INSTANCE_ID, PROCESS_INSTANCE_ID))
        .thenReturn(SIGNATURE_KEY);

    var resultKey = service.sign(dto);

    assertThat(resultKey).isEqualTo(SIGNATURE_KEY);

    verify(digitalSealClient).sign(signRequestCaptor.capture(), any());
    assertThat(signRequestCaptor.getValue().getData()).isEqualTo(spinPayload.toString());

    verify(stepsService).put(eq(ROOT_PROCESS_INSTANCE_ID), eq(SIGNATURE_KEY), stepCaptor.capture());
    var capturedStep = stepCaptor.getValue();
    assertThat(capturedStep.type()).isEqualTo(StepType.SIGNATURE_UPLOAD);
    assertThat(capturedStep.status()).isEqualTo(Status.SUCCESS);
    assertThat(capturedStep.form().getData()).containsEntry("signature", SIGNATURE_VALUE);
  }

  @Test
  void sign_withIndex_usesBatchSystemSignatureKey() {
    var payload = Map.of("field2", "value2");
    var spinPayload = Spin.JSON(payload);
    var dto = SystemSignatureDto.builder().payload(spinPayload).index(3).build();

    var dataMap = new HashMap<String, Object>(payload);
    when(objectMapper.readValue(eq(spinPayload.toString()), any(TypeReference.class)))
        .thenReturn(dataMap);
    when(formDataKeyProvider.generateBatchSystemSignatureKey(PROCESS_INSTANCE_ID, 3))
        .thenReturn(BATCH_SIGNATURE_KEY);

    var resultKey = service.sign(dto);

    assertThat(resultKey).isEqualTo(BATCH_SIGNATURE_KEY);

    verify(digitalSealClient).sign(signRequestCaptor.capture(), any());
    assertThat(signRequestCaptor.getValue().getData()).isEqualTo(spinPayload.toString());

    verify(stepsService).put(eq(ROOT_PROCESS_INSTANCE_ID), eq(BATCH_SIGNATURE_KEY), stepCaptor.capture());
    var capturedStep = stepCaptor.getValue();
    assertThat(capturedStep.type()).isEqualTo(StepType.SIGNATURE_UPLOAD);
    assertThat(capturedStep.status()).isEqualTo(Status.SUCCESS);
    assertThat(capturedStep.form().getData()).containsEntry("signature", SIGNATURE_VALUE);
  }

  @Test
  void sign_signatureIsAddedToPayloadData() {
    var payload = Map.of("existingField", "existingValue");
    var spinPayload = Spin.JSON(payload);
    var dto = SystemSignatureDto.builder().payload(spinPayload).build();

    var dataMap = new HashMap<String, Object>(payload);
    when(objectMapper.readValue(eq(spinPayload.toString()), any(TypeReference.class)))
        .thenReturn(dataMap);
    when(formDataKeyProvider.generateSystemSignatureKey(ROOT_PROCESS_INSTANCE_ID, PROCESS_INSTANCE_ID))
        .thenReturn(SIGNATURE_KEY);

    service.sign(dto);

    verify(stepsService).put(eq(ROOT_PROCESS_INSTANCE_ID), eq(SIGNATURE_KEY), stepCaptor.capture());
    var formData = stepCaptor.getValue().form().getData();
    assertThat(formData)
        .containsEntry("existingField", "existingValue")
        .containsEntry("signature", SIGNATURE_VALUE);
  }

  @Test
  void sign_stepInfoHasNullProcessDefinitionKey() {
    var spinPayload = Spin.JSON(Map.of("k", "v"));
    var dto = SystemSignatureDto.builder().payload(spinPayload).build();

    var dataMap = new HashMap<String, Object>();
    when(objectMapper.readValue(eq(spinPayload.toString()), any(TypeReference.class)))
        .thenReturn(dataMap);
    when(formDataKeyProvider.generateSystemSignatureKey(ROOT_PROCESS_INSTANCE_ID, PROCESS_INSTANCE_ID))
        .thenReturn(SIGNATURE_KEY);

    service.sign(dto);

    verify(stepsService).put(eq(ROOT_PROCESS_INSTANCE_ID), eq(SIGNATURE_KEY), stepCaptor.capture());
    assertThat(stepCaptor.getValue().form().getKey()).isNull();
  }
}