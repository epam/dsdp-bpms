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

package com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock.init;

import com.epam.digital.data.platform.bpm.observation.metrics.externaltask.fetchandlock.ObservableFetchAndLockHandler;
import io.micrometer.observation.ObservationRegistry;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.rest.impl.FetchAndLockContextListener;
import org.camunda.bpm.engine.rest.spi.FetchAndLockHandler;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.util.ServiceLoader;
import java.util.ServiceLoader.Provider;


/**
 * This class is needed to provide custom observable implementation of {@link FetchAndLockHandler} to ProcessEngine.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class ObservableFetchAndLockContextListener extends FetchAndLockContextListener {

  private final ObservationRegistry observationRegistry;

  @Override
  protected FetchAndLockHandler lookupFetchAndLockHandler() {
    var serviceLoader = ServiceLoader.load(FetchAndLockHandler.class);
    var handler = (ObservableFetchAndLockHandler) serviceLoader.stream()
        .filter(provider -> provider.type()
            .isNestmateOf(ObservableFetchAndLockHandler.class))
        .map(Provider::get)
        .findFirst().orElseThrow(() -> new IllegalStateException("needed META-INF/services not in class-path"));
    handler.setObservationRegistry(observationRegistry);
    return handler;
  }
}
