/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.rest.exception.mapper;

import com.epam.digital.data.platform.bpms.extension.exception.PaymentNotCompletedException;
import com.epam.digital.data.platform.starter.errorhandling.BaseRestExceptionHandler;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.exception.ValidationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.http.HttpStatus;
import org.camunda.bpm.engine.rest.exception.ExceptionHandlerHelper;
import org.camunda.bpm.engine.rest.exception.RestException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * The class represents an implementation of {@link ExceptionMapper<RestException>} that is used to
 * map camunda {@link RestException} to response
 */
@Slf4j
@Provider
@Component
public class CamundaRestExceptionMapper implements ExceptionMapper<RestException> {

  @Override
  public Response toResponse(RestException throwable) {
    var errorDto = ExceptionHandlerHelper.getInstance().fromException(throwable);

    var systemErrorDto = SystemErrorDto.builder()
        .traceId(MDC.get(BaseRestExceptionHandler.TRACE_ID_KEY))
        .code(errorDto.getType())
        .message(errorDto.getMessage())
        .messageKey(errorDto.getMessage())
        .build();
    log.error("Camunda rest communication error", throwable);
    if (ExceptionUtils.getRootCause(throwable) instanceof PaymentNotCompletedException) {
      return Response.status(HttpStatus.SC_PAYMENT_REQUIRED)
          .entity(systemErrorDto).type(MediaType.APPLICATION_JSON).build();
    }
    if (ExceptionUtils.getRootCause(throwable) instanceof ValidationException) {
      return Response.status(HttpStatus.SC_UNPROCESSABLE_ENTITY)
          .entity(systemErrorDto).type(MediaType.APPLICATION_JSON).build();
    }
    return Response.status(ExceptionHandlerHelper.getInstance().getStatus(throwable))
        .entity(systemErrorDto).type(MediaType.APPLICATION_JSON).build();
  }
}
