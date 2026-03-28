package com.epam.digital.data.platform.bpms.spi.api.juel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import com.epam.digital.data.platform.dataaccessor.VariableAccessor;
import com.epam.digital.data.platform.dataaccessor.VariableAccessorFactory;
import com.epam.digital.data.platform.starter.security.dto.JwtClaimsDto;
import com.epam.digital.data.platform.starter.security.jwt.TokenParser;
import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

@ExtendWith(MockitoExtension.class)
class AbstractApplicationContextAwareJuelFunctionTest {

  @InjectMocks
  private TestJuelFunction function;

  @Mock
  private ApplicationContext applicationContext;

  @BeforeEach
  void setUp() throws Exception {
    clearStaticApplicationContext();
  }

  @AfterEach
  void tearDown() throws Exception {
    clearStaticApplicationContext();
  }

  @Test
  void setApplicationContext_shouldBeThreadSafe() throws Exception {
    var threadCount = 3;
    var executor = Executors.newFixedThreadPool(threadCount);
    var latch = new CountDownLatch(threadCount);

    for (int i = 0; i < threadCount; i++) {
      executor.submit(() -> {
        try {
          function.setApplicationContext(applicationContext);
        } finally {
          latch.countDown();
        }
      });
    }

    var allCompleted = latch.await(5, TimeUnit.SECONDS);

    assertThat(allCompleted).isTrue();
    assertThat(getStaticApplicationContext()).isNotNull();

    executor.shutdown();
  }

  @Test
  void parseClaims_shouldReturnClaimsWhenValidAccessTokenProvided() {
    var accessToken = "valid.jwt.token";
    var expectedClaims = new JwtClaimsDto();

    var tokenParser = mock(TokenParser.class);
    when(applicationContext.getBean(TokenParser.class)).thenReturn(tokenParser);
    when(tokenParser.parseClaims(accessToken)).thenReturn(expectedClaims);

    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.parseClaims(accessToken);

    assertThat(result).isEqualTo(expectedClaims);
    verify(tokenParser).parseClaims(accessToken);
  }

  @Test
  void parseClaims_shouldReturnNullWhenNullAccessTokenProvided() {
    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.parseClaims(null);

    assertThat(result).isNull();
  }

  @Test
  void deserializeClaims_shouldReturnClaimsDtoWhenValidJsonProvided() {
    var json = "{\"sub\":\"user123\",\"fullname\":\"test user user\"}";
    var expectedClaims = new JwtClaimsDto();

    var tokenParser = mock(TokenParser.class);
    when(applicationContext.getBean(TokenParser.class)).thenReturn(tokenParser);
    when(tokenParser.deserializeClaims(json)).thenReturn(expectedClaims);

    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.deserializeClaims(json);

    assertThat(result).isEqualTo(expectedClaims);
    verify(tokenParser).deserializeClaims(json);
  }

  @Test
  void deserializeClaims_shouldReturnEmptyClaimsDtoWhenNullJsonProvided() {
    var expectedClaims = new JwtClaimsDto();

    var tokenParser = mock(TokenParser.class);
    when(applicationContext.getBean(TokenParser.class)).thenReturn(tokenParser);
    when(tokenParser.deserializeClaims(null)).thenReturn(expectedClaims);

    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.deserializeClaims(null);

    assertThat(result).isEqualTo(expectedClaims);
    verify(tokenParser).deserializeClaims(null);
  }

  @Test
  void deserializeClaims_shouldReturnEmptyClaimsDtoWhenBlankJsonProvided() {
    var expectedClaims = new JwtClaimsDto();

    var tokenParser = mock(TokenParser.class);
    when(applicationContext.getBean(TokenParser.class)).thenReturn(tokenParser);
    when(tokenParser.deserializeClaims("")).thenReturn(expectedClaims);

    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.deserializeClaims("");

    assertThat(result).isEqualTo(expectedClaims);
    verify(tokenParser).deserializeClaims("");
  }

  @Test
  void getVariableAccessor_shouldReturnVariableAccessor() {
    var variableAccessorFactory = mock(VariableAccessorFactory.class);
    var variableAccessor = mock(VariableAccessor.class);
    var execution = mock(ExecutionEntity.class);

    when(applicationContext.getBean(VariableAccessorFactory.class)).thenReturn(variableAccessorFactory);
    when(variableAccessorFactory.from(execution)).thenReturn(variableAccessor);

    function.setApplicationContext(applicationContext);
    var result = TestJuelFunction.getVariableAccessorTest(execution);

    assertThat(result).isEqualTo(variableAccessor);
    verify(variableAccessorFactory).from(execution);
  }

  private ApplicationContext getStaticApplicationContext() throws Exception {
    var field = getStaticField();
    return (ApplicationContext) field.get(null);
  }

  private void clearStaticApplicationContext() throws Exception {
    var field = getStaticField();
    field.set(null, null);
  }

  private Field getStaticField() throws Exception {
    var field = AbstractApplicationContextAwareJuelFunction.class
      .getDeclaredField("applicationContext");
    field.setAccessible(true);
    return field;
  }

  static class TestJuelFunction extends AbstractApplicationContextAwareJuelFunction {

    protected TestJuelFunction() {
      super("testMethod", String.class);
    }

    public static JwtClaimsDto parseClaims(String accessToken) {
      return AbstractApplicationContextAwareJuelFunction.parseClaims(accessToken);
    }

    public static JwtClaimsDto deserializeClaims(String json) {
      return AbstractApplicationContextAwareJuelFunction.deserializeClaims(json);
    }

    public static VariableAccessor getVariableAccessorTest(ExecutionEntity execution) {
      return AbstractApplicationContextAwareJuelFunction.getVariableAccessor(execution);
    }
  }

}
