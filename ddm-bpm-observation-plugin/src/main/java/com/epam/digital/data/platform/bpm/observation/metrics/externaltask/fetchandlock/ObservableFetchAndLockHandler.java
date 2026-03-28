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
package com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Metrics;
import io.micrometer.observation.ObservationRegistry;
import jakarta.ws.rs.container.AsyncResponse;
import lombok.Setter;
import org.camunda.bpm.engine.ProcessEngine;
import org.camunda.bpm.engine.rest.dto.externaltask.FetchExternalTasksExtendedDto;
import org.camunda.bpm.engine.rest.impl.FetchAndLockHandlerImpl;
import org.camunda.bpm.engine.rest.impl.FetchAndLockRequest;

public class ObservableFetchAndLockHandler extends FetchAndLockHandlerImpl {

  @Setter
  private ObservationRegistry observationRegistry;

  private final Counter expiredRequestsCounter;

  public ObservableFetchAndLockHandler() {
    super();
    this.expiredRequestsCounter = Counter.builder("camunda.external.task.fetch.and.lock.expired.requests")
        .description(
            "Number of requests on fetch and lock external task endpoint, that were expired after long polling timeout")
        .register(Metrics.globalRegistry);
  }

  @Override
  public void addPendingRequest(FetchExternalTasksExtendedDto dto, AsyncResponse asyncResponse,
                                ProcessEngine processEngine) {
    var observableResponse = ObservableAsyncResponseDecorator.createObservableAsyncResponseDecorator(
        asyncResponse, observationRegistry);

    super.addPendingRequest(dto, observableResponse, processEngine);
  }

  /**
   * This method is called when the request is checked for expiration. Implementation of {@link FetchAndLockHandlerImpl#acquire()}
   * in Camunda 7.20 version allows to count each successful invocation of {@link FetchAndLockHandlerImpl#isExpired(FetchAndLockRequest)}
   * as a new expired request, but it can be changed in future releases.
   */
  @Override
  protected boolean isExpired(FetchAndLockRequest request) {
    var expired = super.isExpired(request);
    if (expired) {
      expiredRequestsCounter.increment();
    }
    return expired;
  }

}