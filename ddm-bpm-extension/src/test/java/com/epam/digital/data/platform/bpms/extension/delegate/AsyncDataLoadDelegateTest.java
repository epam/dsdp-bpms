package com.epam.digital.data.platform.bpms.extension.delegate;


import com.epam.digital.data.platform.bpms.extension.service.DigitalSystemSignatureService;
import com.epam.digital.data.platform.bpms.spi.api.connector.header.builder.HeaderBuilderFactory;
import com.epam.digital.data.platform.dataaccessor.named.NamedVariableAccessor;
import com.epam.digital.data.platform.starter.kafka.config.properties.KafkaProperties;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.spin.Spin;
import org.camunda.spin.json.SpinJsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsyncDataLoadDelegateTest {

  private HeaderBuilderFactory headerBuilderFactory;
  private DigitalSystemSignatureService digitalSystemSignatureService;
  private KafkaTemplate<String, Object> kafkaTemplate;
  private KafkaProperties kafkaProperties;
  private AsyncDataLoadDelegate delegate;
  private DelegateExecution execution;

  @BeforeEach
  void setUp() throws Exception {
    headerBuilderFactory = mock(HeaderBuilderFactory.class, RETURNS_DEEP_STUBS);
    digitalSystemSignatureService = mock(DigitalSystemSignatureService.class);
    kafkaTemplate = mock(KafkaTemplate.class);
    kafkaProperties = mock(KafkaProperties.class);
    delegate = new AsyncDataLoadDelegate(headerBuilderFactory, digitalSystemSignatureService,
        kafkaTemplate, kafkaProperties);
    execution = mock(DelegateExecution.class);

    delegate.entityVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.fileVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.derivedFileVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    delegate.responseVariable = mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);

    NamedVariableAccessor<String> xDigitalSignatureCephKeyVariable =
        mock(NamedVariableAccessor.class, RETURNS_DEEP_STUBS);
    Field f = AsyncDataLoadDelegate.class.getDeclaredField("xDigitalSignatureCephKeyVariable");
    f.setAccessible(true);
    f.set(delegate, xDigitalSignatureCephKeyVariable);
  }

  @Test
  void testGetDelegateName() {
    assertEquals("asyncDataLoadDelegate", delegate.getDelegateName());
  }

  @Test
  void testExecuteInternal_FileIsNull() throws Exception {
    when(delegate.fileVariable.from(execution).get()).thenReturn(null);
    delegate.executeInternal(execution);
    verifyNoInteractions(kafkaTemplate);
  }

  @Test
  void testExecuteInternal_FilePresent() throws Exception {
    SpinJsonNode fileNode = Spin.JSON("{\"f\":\"d\"}");
    SpinJsonNode derivedFileNode = Spin.JSON("{\"df\":\"d\"}");
    when(delegate.fileVariable.from(execution).get()).thenReturn(fileNode);
    when(delegate.derivedFileVariable.from(execution).get()).thenReturn(derivedFileNode);
    when(digitalSystemSignatureService.sign(any())).thenReturn("signatureKey");

    Map<String, String> httpHeaders = new HashMap<>();
    when(headerBuilderFactory.builder()
        .processExecutionHttpHeaders()
        .accessTokenHeader()
        .build()
        .toSingleValueMap()).thenReturn(httpHeaders);

    when(delegate.entityVariable.from(execution).get()).thenReturn("entityName");
    when(delegate.responseVariable.from(execution).get()).thenReturn("resultVar");

    Field f = AsyncDataLoadDelegate.class.getDeclaredField("xDigitalSignatureCephKeyVariable");
    f.setAccessible(true);
    @SuppressWarnings("unchecked")
    NamedVariableAccessor<String> xVar = (NamedVariableAccessor<String>) f.get(delegate);
    when(xVar.from(execution).get()).thenReturn("cephKey");

    Map<String, String> topics = new HashMap<>();
    topics.put("data-load-csv-topic-inbound", "test-topic");
    when(kafkaProperties.getTopics()).thenReturn(topics);

    delegate.executeInternal(execution);

    ArgumentCaptor<Message<String>> captor = ArgumentCaptor.forClass(Message.class);
    verify(kafkaTemplate).send(captor.capture());
    Message<String> message = captor.getValue();
    assertNotNull(message);
    assertTrue(message.getPayload().contains("file"));
    assertEquals("test-topic", message.getHeaders().get(KafkaHeaders.TOPIC));
    assertEquals("entityName", message.getHeaders()
        .get(AsyncDataLoadDelegate.ENTITY_NAME_HEADER));
    assertEquals("resultVar",
        message.getHeaders().get(AsyncDataLoadDelegate.RESULT_VARIABLE_HEADER));
    assertEquals("cephKey",
        message.getHeaders().get(com.epam.digital.data.platform.bpms.api.dto.enums
            .PlatformHttpHeader.X_DIGITAL_SIGNATURE.getName()));
    assertEquals("signatureKey",
        message.getHeaders().get(com.epam.digital.data.platform.bpms.api.dto.enums
            .PlatformHttpHeader.X_DIGITAL_SIGNATURE_DERIVED.getName()));
  }
}


