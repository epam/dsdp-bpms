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

package com.epam.digital.data.platform.bpms.client.decoder;

import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.exception.ExceptionMessage;
import feign.Response;
import feign.Util;
import feign.codec.Decoder;
import java.io.IOException;
import java.lang.reflect.Type;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.openfeign.support.FeignHttpMessageConverters;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;

/**
 * The class represents an implementation of {@link Decoder} decoder that is used to decode {@link
 * Response} response by {@link Type} type.
 * Handles non-JSON error responses (e.g. {@code text/plain} 401/403 from Istio/Envoy) so that
 * Feign can correctly decode them into {@link SystemErrorDto}.
 */
public class BpmsResponseDecoder extends SpringDecoder {

  public BpmsResponseDecoder(
      ObjectProvider<FeignHttpMessageConverters> messageConverters) {
    super(messageConverters);
  }

  @Override
  public Object decode(Response response, Type type) throws IOException {
    if (response.body() == null || HttpStatus.NO_CONTENT.value() == response.status()) {
      return null;
    }
    if (isErrorDtoTargetType(type) && !isJsonContentType(response)) {
      return buildFallbackSystemErrorDto(response);
    }
    return super.decode(response, type);
  }

  private boolean isErrorDtoTargetType(Type type) {
    return type instanceof Class<?> clazz && SystemErrorDto.class.isAssignableFrom(clazz);
  }

  private boolean isJsonContentType(Response response) {
    return response.headers().entrySet().stream()
            .filter(entry -> entry.getKey().equalsIgnoreCase(HttpHeaders.CONTENT_TYPE))
            .flatMap(entry -> entry.getValue().stream())
            .findFirst()
            .map(this::isJson)
            .orElse(false);
  }

  private boolean isJson(String contentTypeValue) {
    try {
      return MediaType.parseMediaType(contentTypeValue).isCompatibleWith(MediaType.APPLICATION_JSON);
    } catch (InvalidMediaTypeException ex) {
      return false;
    }
  }

  private SystemErrorDto buildFallbackSystemErrorDto(Response response) throws IOException {
    var exceptionMessage = ExceptionMessage.fromHttpStatus(HttpStatus.valueOf(response.status()));
    var rawBody = readBodySafely(response);
    return SystemErrorDto.builder()
            .code(exceptionMessage.getCode())
            .message(exceptionMessage.getMessage())
            .messageKey(rawBody.isBlank() ? exceptionMessage.getMessageKey() : rawBody)
            .build();
  }

  private String readBodySafely(Response response) throws IOException {
    if (response.body() == null) {
      return "";
    }
    return Util.toString(response.body().asReader(Util.UTF_8)).trim();
  }
}