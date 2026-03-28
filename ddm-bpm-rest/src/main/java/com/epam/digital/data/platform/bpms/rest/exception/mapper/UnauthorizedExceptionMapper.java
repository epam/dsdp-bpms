package com.epam.digital.data.platform.bpms.rest.exception.mapper;

import com.epam.digital.data.platform.integration.idm.exception.KeycloakException;
import com.epam.digital.data.platform.starter.errorhandling.BaseRestExceptionHandler;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.exception.SystemException;
import com.epam.digital.data.platform.starter.errorhandling.exception.UnauthorizedException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpStatus;
import org.slf4j.MDC;

/**
 * The class represents an implementation of {@link ExceptionMapper< UnauthorizedException >} that is used to
 * map camunda {@link UnauthorizedException} to response
 */
@Slf4j
@Provider
public class UnauthorizedExceptionMapper implements
    ExceptionMapper<UnauthorizedException> {

  @Override
  public Response toResponse(UnauthorizedException ex) {
    log.error("Camunda communication unauthorized exception error, {}", ex.getMessageKey(), ex);
    var systemErrorDto = SystemErrorDto.builder()
        .traceId(MDC.get(BaseRestExceptionHandler.TRACE_ID_KEY))
        .code(String.valueOf(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR))
        .message(ex.getMessage())
        .messageKey(ex.getMessageKey())
        .build();
    return Response.status(Status.INTERNAL_SERVER_ERROR).entity(systemErrorDto)
        .type(MediaType.APPLICATION_JSON).build();
  }
}
