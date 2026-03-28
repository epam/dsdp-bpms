/*
 * Copyright 2025 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.client;

import com.epam.digital.data.platform.bpms.api.dto.CamundaMessageCorrelationDto;
import feign.error.ErrorHandling;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "camunda-message-client", url = "${bpms.url}/api")
public interface MessageRestClient extends BaseFeignClient {

  /**
   * Sends message to the process-instance. Returns nothing because default response for /message is 204 - NO_CONTENT
   *
   * @param accessToken the access token of a user that have rights to update process-instances
   * @param request     the request body
   * @see CamundaMessageCorrelationDto
   */
  @PostMapping("/message")
  @ErrorHandling
  void deliverMessage(
      @RequestHeader("X-Access-Token") String accessToken,
      @RequestBody CamundaMessageCorrelationDto request
  );
}
