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

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.rest.impl.FetchAndLockContextListener;
import org.camunda.bpm.engine.rest.impl.FetchAndLockHandlerImpl;
import org.springframework.lang.NonNull;

@RequiredArgsConstructor
public class FetchAndLockHandlerMeterBinder implements MeterBinder {

  @Override
  public void bindTo(@NonNull MeterRegistry registry) {
    var handler = (FetchAndLockHandlerImpl) FetchAndLockContextListener.getFetchAndLockHandler();

    Gauge.builder("camunda.external.task.fetch.and.lock.pending.requests", () -> handler.getPendingRequests().size())
        .description(
            "Number of requests on fetch and lock external task endpoint, that are currently in long polling state")
        .register(registry);
  }
}
