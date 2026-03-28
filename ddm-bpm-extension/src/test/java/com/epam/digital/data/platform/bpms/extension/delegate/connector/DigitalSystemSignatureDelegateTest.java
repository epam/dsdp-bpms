package com.epam.digital.data.platform.bpms.extension.delegate.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.apache.commons.lang3.StringUtils;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.spin.json.SpinJsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.epam.digital.data.platform.bpms.extension.digitalsignature.dto.SystemSignatureDto;
import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableReadAccessor;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableWriteAccessor;

@ExtendWith(MockitoExtension.class)
class DigitalSystemSignatureDelegateTest {

  private static final String STORAGE_KEY = "test-storage-key-123";

  @Mock
  private DigitalSystemSignatureService digitalSignatureServiceMock;
  @Mock
  private DelegateExecution executionMock;

  @Mock
  private NamedVariableAccessor<String> systemSignatureStorageKeyMock;
  @Mock
  private NamedVariableAccessor<SpinJsonNode> payloadVariableMock;

  @Mock
  private NamedVariableReadAccessor<SpinJsonNode> payloadReadAccessorMock;
  @Mock
  private NamedVariableWriteAccessor<String> systemSignatureWriteAccessorMock;

  private DigitalSystemSignatureDelegate testInstance;

  @BeforeEach
  void setUp() {
    lenient().when(systemSignatureStorageKeyMock.on(any(DelegateExecution.class)))
        .thenReturn(systemSignatureWriteAccessorMock);

    lenient().when(payloadVariableMock.from(any(DelegateExecution.class)))
        .thenReturn(payloadReadAccessorMock);

    this.testInstance = new DigitalSystemSignatureDelegate();
    this.testInstance.setSystemSignatureStorageKey(systemSignatureStorageKeyMock);
    this.testInstance.setPayloadVariable(payloadVariableMock);
    this.testInstance.setDigitalSignatureService(digitalSignatureServiceMock);
  }

  @Test
  void shouldSignPayloadAndSetStorageKeyWhenPayloadIsPresent() throws Exception {
    // Given
    SpinJsonNode mockPayload = mock(SpinJsonNode.class);
    when(payloadReadAccessorMock.get()).thenReturn(mockPayload);
    when(digitalSignatureServiceMock.sign(any(SystemSignatureDto.class))).thenReturn(STORAGE_KEY);

    // When
    ArgumentCaptor<SystemSignatureDto> dtoCaptor =
        ArgumentCaptor.forClass(SystemSignatureDto.class);

    testInstance.executeInternal(executionMock);

    // Then
    verify(systemSignatureWriteAccessorMock).set(StringUtils.EMPTY);
    verify(digitalSignatureServiceMock).sign(dtoCaptor.capture());

    SystemSignatureDto capturedDto = dtoCaptor.getValue();
    assertNotNull(capturedDto);
    assertNotNull(capturedDto.getPayload());

    verify(systemSignatureWriteAccessorMock).set(STORAGE_KEY);
    verify(systemSignatureWriteAccessorMock, times(2)).set(anyString());
  }

  @Test
  void shouldDoNothingWhenPayloadIsNull() throws Exception {
    // Given
    when(payloadReadAccessorMock.get()).thenReturn(null);

    // When
    testInstance.executeInternal(executionMock);

    // Then
    verify(systemSignatureWriteAccessorMock).set(StringUtils.EMPTY);
    verify(digitalSignatureServiceMock, never()).sign(any());
    verify(systemSignatureWriteAccessorMock, times(1)).set(anyString());
    verify(systemSignatureWriteAccessorMock, never()).set(STORAGE_KEY);
  }
  
  @Test
  void shouldReturnCorrectDelegateName() {
    // When-Then
    assertEquals(DigitalSystemSignatureDelegate.DELEGATE_NAME, testInstance.getDelegateName());
  }

}

