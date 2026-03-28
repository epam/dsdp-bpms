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

class DataFactoryConnectorBatchCreateDelegateTest {

  private DigitalSystemSignatureService digitalSystemSignatureService;
  private DataFactoryFeignClient dataFactoryFeignClient;
  private HeaderBuilderFactory headerBuilderFactory;
  private DataFactoryConnectorBatchCreateDelegate delegate;
  private DelegateExecution execution;

  @BeforeEach
  void setUp() throws Exception {
    digitalSystemSignatureService = mock(DigitalSystemSignatureService.class);
    dataFactoryFeignClient = mock(DataFactoryFeignClient.class);
    headerBuilderFactory = mock(HeaderBuilderFactory.class, RETURNS_DEEP_STUBS);
    delegate = new DataFactoryConnectorBatchCreateDelegate(digitalSystemSignatureService,
        dataFactoryFeignClient, headerBuilderFactory);
    execution = mock(DelegateExecution.class);

    delegate.resourceVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.payloadVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.responseVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    NamedVariableAccessor<String> xDigitalSignatureDerivedCephKeyVariable
        = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    Field f = DataFactoryConnectorBatchCreateDelegate.class
        .getDeclaredField("xDigitalSignatureDerivedCephKeyVariable");
    f.setAccessible(true);
    f.set(delegate, xDigitalSignatureDerivedCephKeyVariable);
  }

  @Test
  void testGetDelegateName() {
    assertEquals("dataFactoryConnectorBatchCreateDelegate", delegate.getDelegateName());
  }

  @Test
  void testExecuteInternalWithPayload() throws Exception {
    when(delegate.resourceVariable.from(execution).get()).thenReturn("testResource");
    SpinJsonNode payload = Spin.JSON(List.of(Map.of("key", "value"),
        Map.of("key2", "value2")));
    when(delegate.payloadVariable.from(execution).getOrDefault(any())).thenReturn(payload);
    when(digitalSystemSignatureService.sign(any())).thenReturn("signatureKey");
    when(headerBuilderFactory.builder()
        .contentTypeJson()
        .processExecutionHttpHeaders()
        .digitalSignatureHttpHeaders()
        .accessTokenHeader()
        .build()).thenReturn(new HttpHeaders());

    delegate.executeInternal(execution);

    ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
    verify(dataFactoryFeignClient, times(2))
        .performPost(eq("testResource"), captor.capture(),
            any());
    assertTrue(captor.getAllValues().get(0).contains("key"));
    assertTrue(captor.getAllValues().get(1).contains("key2"));
    verify(digitalSystemSignatureService, times(2)).sign(any());
    verify(delegate.responseVariable.on(execution))
        .set(argThat(resp -> resp.getStatusCode() == 201));
  }
}


