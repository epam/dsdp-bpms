package com.epam.digital.data.platform.bpms.extension.delegate.connector;


import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.datafactory.excerpt.client.ExcerptFeignClient;
import com.epam.digital.data.platform.datafactory.feign.model.response.ConnectorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import java.lang.reflect.Field;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExcerptConnectorGenerateDelegateTest {

  private DigitalSystemSignatureService digitalSignatureService;
  private ExcerptFeignClient excerptFeignClient;
  private ObjectMapper objectMapper;
  private HeaderBuilderFactory headerBuilderFactory;
  private ExcerptConnectorGenerateDelegate delegate;
  private DelegateExecution execution;

  @BeforeEach
  void setUp() throws Exception {
    digitalSignatureService = mock(DigitalSystemSignatureService.class);
    excerptFeignClient = mock(ExcerptFeignClient.class);
    objectMapper = mock(ObjectMapper.class);
    headerBuilderFactory = mock(HeaderBuilderFactory.class, RETURNS_DEEP_STUBS);
    delegate = new ExcerptConnectorGenerateDelegate(digitalSignatureService, excerptFeignClient,
        objectMapper, headerBuilderFactory);
    execution = mock(DelegateExecution.class);

    delegate.responseVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    NamedVariableAccessor<String> excerptTypeVariable = mock(NamedVariableAccessor.class,
        RETURNS_DEEP_STUBS);
    NamedVariableAccessor<Map<String, Object>> excerptInputDataVariable =
        mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    NamedVariableAccessor<String> requiresSystemSignatureVariable =
        mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    NamedVariableAccessor<String> excerptLanguageVariable = mock(NamedVariableAccessor.class,
        RETURNS_DEEP_STUBS);
    NamedVariableAccessor<String> xDigitalSignatureDerivedCephKeyVariable =
        mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    setPrivateField("excerptTypeVariable", excerptTypeVariable);
    setPrivateField("excerptInputDataVariable", excerptInputDataVariable);
    setPrivateField("requiresSystemSignatureVariable", requiresSystemSignatureVariable);
    setPrivateField("excerptLanguageVariable", excerptLanguageVariable);
    setPrivateField("xDigitalSignatureDerivedCephKeyVariable",
        xDigitalSignatureDerivedCephKeyVariable);
  }

  private void setPrivateField(String fieldName, Object value) throws Exception {
    Field field = ExcerptConnectorGenerateDelegate.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    field.set(delegate, value);
  }

  @Test
  void testGetDelegateName() {
    assertEquals("excerptConnectorGenerateDelegate", delegate.getDelegateName());
  }

  @Test
  void testExecuteInternalWithSignatureGeneration() throws Exception {
    NamedVariableAccessor<String> excerptTypeVariable = getPrivateField("excerptTypeVariable");
    NamedVariableAccessor<Map<String, Object>> excerptInputDataVariable = getPrivateField(
        "excerptInputDataVariable");
    NamedVariableAccessor<String> requiresSystemSignatureVariable = getPrivateField(
        "requiresSystemSignatureVariable");
    NamedVariableAccessor<String> excerptLanguageVariable = getPrivateField(
        "excerptLanguageVariable");
    NamedVariableAccessor<String> xDigitalSignatureDerivedCephKeyVariable = getPrivateField(
        "xDigitalSignatureDerivedCephKeyVariable");

    when(excerptTypeVariable.from(execution).get()).thenReturn("testType");
    when(excerptInputDataVariable.from(execution).getOrDefault(any())).thenReturn(Map.of("key",
        "value"));
    when(requiresSystemSignatureVariable.from(execution).get()).thenReturn("true");
    when(excerptLanguageVariable.from(execution).get()).thenReturn("en");
    when(xDigitalSignatureDerivedCephKeyVariable.from(execution).get()).thenReturn(null);

    when(digitalSignatureService.sign(any())).thenReturn("signatureKey");
    when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":\"data\"}");
    when(headerBuilderFactory.builder()
        .contentTypeJson()
        .processExecutionHttpHeaders()
        .digitalSignatureHttpHeaders()
        .accessTokenHeader()
        .build()).thenReturn(new HttpHeaders());

    ConnectorResponse mockResponse = ConnectorResponse.builder().statusCode(200).build();
    when(excerptFeignClient.performPost(any(), any())).thenReturn(mockResponse);

    delegate.executeInternal(execution);

    verify(digitalSignatureService).sign(any());
    verify(xDigitalSignatureDerivedCephKeyVariable.on(execution)).set("signatureKey");
    verify(excerptFeignClient).performPost(eq("{\"json\":\"data\"}"), any());
    verify(delegate.responseVariable.on(execution)).set(mockResponse);
  }

  @Test
  void testExecuteInternalWithoutSignatureGeneration() throws Exception {
    NamedVariableAccessor<String> excerptTypeVariable = getPrivateField("excerptTypeVariable");
    NamedVariableAccessor<Map<String, Object>> excerptInputDataVariable = getPrivateField(
        "excerptInputDataVariable");
    NamedVariableAccessor<String> requiresSystemSignatureVariable = getPrivateField(
        "requiresSystemSignatureVariable");
    NamedVariableAccessor<String> excerptLanguageVariable = getPrivateField(
        "excerptLanguageVariable");
    NamedVariableAccessor<String> xDigitalSignatureDerivedCephKeyVariable = getPrivateField(
        "xDigitalSignatureDerivedCephKeyVariable");

    when(excerptTypeVariable.from(execution).get()).thenReturn("testType");
    when(excerptInputDataVariable.from(execution).getOrDefault(any())).thenReturn(Map.of());
    when(requiresSystemSignatureVariable.from(execution).get()).thenReturn("false");
    when(excerptLanguageVariable.from(execution).get()).thenReturn("en");
    when(xDigitalSignatureDerivedCephKeyVariable.from(execution).get()).thenReturn(
        "existingSignature");

    when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":\"data\"}");
    when(headerBuilderFactory.builder()
        .contentTypeJson()
        .processExecutionHttpHeaders()
        .digitalSignatureHttpHeaders()
        .accessTokenHeader()
        .build()).thenReturn(new HttpHeaders());

    ConnectorResponse mockResponse = ConnectorResponse.builder().statusCode(200).build();
    when(excerptFeignClient.performPost(any(), any())).thenReturn(mockResponse);

    delegate.executeInternal(execution);

    verify(digitalSignatureService, never()).sign(any());
    verify(excerptFeignClient).performPost(eq("{\"json\":\"data\"}"), any());
    verify(delegate.responseVariable.on(execution)).set(mockResponse);
  }

  @SuppressWarnings("unchecked")
  private <T> NamedVariableAccessor<T> getPrivateField(String fieldName) throws Exception {
    Field field = ExcerptConnectorGenerateDelegate.class.getDeclaredField(fieldName);
    field.setAccessible(true);
    return (NamedVariableAccessor<T>) field.get(delegate);
  }
}

