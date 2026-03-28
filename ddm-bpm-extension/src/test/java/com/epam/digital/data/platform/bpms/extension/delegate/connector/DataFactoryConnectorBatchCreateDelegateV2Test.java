package com.epam.digital.data.platform.bpms.extension.delegate.connector;


import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.datafactory.factory.client.DataFactoryFeignClient;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataFactoryConnectorBatchCreateDelegateV2Test {

  private DigitalSystemSignatureService digitalSystemSignatureService;
  private DataFactoryFeignClient dataFactoryFeignClient;
  private HeaderBuilderFactory headerBuilderFactory;
  private DataFactoryConnectorBatchCreateDelegateV2 delegate;
  private DelegateExecution execution;

  @BeforeEach
  void setUp() throws Exception {
    digitalSystemSignatureService = mock(DigitalSystemSignatureService.class);
    dataFactoryFeignClient = mock(DataFactoryFeignClient.class);
    headerBuilderFactory = mock(HeaderBuilderFactory.class, RETURNS_DEEP_STUBS);
    delegate = new DataFactoryConnectorBatchCreateDelegateV2(digitalSystemSignatureService,
        dataFactoryFeignClient, headerBuilderFactory);
    execution = mock(DelegateExecution.class);

    delegate.resourceVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.payloadVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.responseVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    NamedVariableAccessor<String> uploadTypeAccessor = mock(NamedVariableAccessor.class,
        RETURNS_DEEP_STUBS);
    NamedVariableAccessor<String> xDigitalSignatureDerivedStorageKeyVariable =
        mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    Field uploadTypeField = DataFactoryConnectorBatchCreateDelegateV2.class.getDeclaredField(
        "uploadType");
    uploadTypeField.setAccessible(true);
    uploadTypeField.set(delegate, uploadTypeAccessor);

    Field signatureField = DataFactoryConnectorBatchCreateDelegateV2.class.getDeclaredField(
        "xDigitalSignatureDerivedStorageKeyVariable");
    signatureField.setAccessible(true);
    signatureField.set(delegate, xDigitalSignatureDerivedStorageKeyVariable);
  }

  @Test
  void testGetDelegateName() {
    assertEquals("dataFactoryConnectorBatchCreateDelegateV2", delegate.getDelegateName());
  }

  @Test
  void testExecuteInternalWithListUploadType() throws Exception {
    when(delegate.resourceVariable.from(execution).get()).thenReturn("testResource");
    SpinJsonNode payload = Spin.JSON(List.of(Map.of("key", "value")));
    when(delegate.payloadVariable.from(execution).getOrDefault(any())).thenReturn(payload);

    Field uploadTypeField = DataFactoryConnectorBatchCreateDelegateV2.class.getDeclaredField(
        "uploadType");
    uploadTypeField.setAccessible(true);
    NamedVariableAccessor<String> uploadTypeAccessor =
        (NamedVariableAccessor<String>) uploadTypeField.get(delegate);
    when(uploadTypeAccessor.from(execution).getOrThrow()).thenReturn("LIST");

    when(digitalSystemSignatureService.sign(any())).thenReturn("signatureKey");
    when(headerBuilderFactory.builder()
        .contentTypeJson()
        .processExecutionHttpHeaders()
        .digitalSignatureHttpHeaders()
        .accessTokenHeader()
        .build()).thenReturn(new HttpHeaders());

    delegate.executeInternal(execution);

    ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
    verify(dataFactoryFeignClient).performPostBatch(eq("testResource"), eq("list"),
        captor.capture(), any());
    assertTrue(captor.getValue().contains("entities"));
    verify(digitalSystemSignatureService).sign(any());
    verify(delegate.responseVariable.on(execution)).set(argThat(resp -> resp.getStatusCode() == 201));
  }

  @Test
  void testExecuteInternalWithCsvUploadType() throws Exception {
    when(delegate.resourceVariable.from(execution).get()).thenReturn("testResource");
    SpinJsonNode payload = Spin.JSON(Map.of("csv", "data"));
    when(delegate.payloadVariable.from(execution).getOrDefault(any())).thenReturn(payload);

    Field uploadTypeField = DataFactoryConnectorBatchCreateDelegateV2.class.getDeclaredField(
        "uploadType");
    uploadTypeField.setAccessible(true);
    NamedVariableAccessor<String> uploadTypeAccessor =
        (NamedVariableAccessor<String>) uploadTypeField.get(delegate);
    when(uploadTypeAccessor.from(execution).getOrThrow()).thenReturn("CSV");

    when(digitalSystemSignatureService.sign(any())).thenReturn("signatureKey");
    when(headerBuilderFactory.builder()
        .contentTypeJson()
        .processExecutionHttpHeaders()
        .digitalSignatureHttpHeaders()
        .accessTokenHeader()
        .build()).thenReturn(new HttpHeaders());

    delegate.executeInternal(execution);

    ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
    verify(dataFactoryFeignClient).performPostBatch(eq("testResource"), eq("csv"),
        captor.capture(), any());
    assertTrue(captor.getValue().contains("csv"));
    verify(digitalSystemSignatureService).sign(any());
    verify(delegate.responseVariable.on(execution)).set(argThat(resp -> resp.getStatusCode() == 201));
  }
}


