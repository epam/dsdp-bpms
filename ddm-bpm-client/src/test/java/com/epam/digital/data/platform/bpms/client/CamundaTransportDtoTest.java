package com.epam.digital.data.platform.bpms.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CamundaTransportDtoTest {

  @Test
  void shouldNotHaveEngineOrRestImplementationOnClasspath() {
    assertThat(getClass().getClassLoader()
        .getResource("org/camunda/bpm/engine/rest/dto/runtime/ProcessInstanceDto.class")).isNull();
    assertThat(getClass().getClassLoader().getResource("org/camunda/bpm/engine/ProcessEngine.class"))
        .isNull();
    assertThat(getClass().getClassLoader()
        .getResource("org/camunda/bpm/engine/rest/impl/ProcessInstanceRestServiceImpl.class")).isNull();
  }
}
