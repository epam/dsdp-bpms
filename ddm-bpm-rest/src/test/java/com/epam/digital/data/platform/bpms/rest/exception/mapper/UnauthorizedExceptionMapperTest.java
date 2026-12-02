package com.epam.digital.data.platform.bpms.rest.exception.mapper;

import com.epam.digital.data.platform.starter.errorhandling.BaseRestExceptionHandler;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class UnauthorizedExceptionMapperTest {

  @Test
  void testUnauthorizedExceptionMapper() {
    var traceId = "traceId";
    var code = String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR);
    var messageKey = "JWT token is expired";

    MDC.put(BaseRestExceptionHandler.TRACE_ID_KEY, traceId);

    var systemError = SystemErrorDto.builder()
        .code(HttpStatus.UNAUTHORIZED.name())
        .messageKey(messageKey)
        .build();

    var response = new UnauthorizedExceptionMapper().toResponse(
        new UnauthorizedException(systemError));

    assertThat(response.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
    assertThat(response.getEntity()).isEqualTo(SystemErrorDto.builder()
        .traceId(traceId)
        .code(code)
        .messageKey(messageKey)
        .build());
  }

}