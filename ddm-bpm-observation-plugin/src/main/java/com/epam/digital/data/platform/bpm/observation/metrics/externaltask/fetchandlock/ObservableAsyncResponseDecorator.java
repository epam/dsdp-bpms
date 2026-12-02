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

import io.micrometer.observation.ObservationRegistry;
import jakarta.ws.rs.container.AsyncResponse;
import jakarta.ws.rs.container.TimeoutHandler;
import lombok.RequiredArgsConstructor;

import java.util.Collection;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
public class ObservableAsyncResponseDecorator implements AsyncResponse {

  private final AsyncResponse asyncResponse;
  private final ObservationRegistry observationRegistry;

  public static AsyncResponse createObservableAsyncResponseDecorator(
      AsyncResponse asyncResponse, ObservationRegistry observationRegistry) {
    return new ObservableAsyncResponseDecorator(asyncResponse, observationRegistry);
  }

  @Override
  public boolean resume(Object response) {
    try {
      return asyncResponse.resume(response);
    } finally {
      stopObservation();
    }
  }

  @Override
  public boolean resume(Throwable response) {
    try {
      return asyncResponse.resume(response);
    } finally {
      stopObservationAndLogError(response);
    }
  }

  private void stopObservationAndLogError(Throwable response) {
    if (observationRegistry != null) {
      var currentObservation = observationRegistry.getCurrentObservation();
      if (currentObservation != null) {
        currentObservation.error(response).stop();
      }
    }
  }


  @Override
  public boolean cancel() {
    try {
      return asyncResponse.cancel();
    } finally {
      stopObservation();
    }
  }

  @Override
  public boolean cancel(int retryAfter) {
    try {
      return asyncResponse.cancel(retryAfter);
    } finally {
      stopObservation();
    }
  }

  @Override
  public boolean cancel(Date retryAfter) {
    try {
      return asyncResponse.cancel(retryAfter);
    } finally {
      stopObservation();
    }
  }

  @Override
  public boolean isSuspended() {
    return asyncResponse.isSuspended();
  }

  @Override
  public boolean isCancelled() {
    return asyncResponse.isCancelled();
  }

  @Override
  public boolean isDone() {
    return asyncResponse.isDone();
  }

  @Override
  public boolean setTimeout(long time, TimeUnit unit) {
    return asyncResponse.setTimeout(time, unit);
  }

  @Override
  public void setTimeoutHandler(TimeoutHandler handler) {
    asyncResponse.setTimeoutHandler(handler);
  }

  @Override
  public Collection<Class<?>> register(Class<?> callback) {
    return asyncResponse.register(callback);
  }

  @Override
  public Map<Class<?>, Collection<Class<?>>> register(Class<?> callback, Class<?>... callbacks) {
    return asyncResponse.register(callback, callbacks);
  }

  @Override
  public Collection<Class<?>> register(Object callback) {
    return asyncResponse.register(callback);
  }

  @Override
  public Map<Class<?>, Collection<Class<?>>> register(Object callback, Object... callbacks) {
    return asyncResponse.register(callback, callbacks);
  }

  private void stopObservation() {
    if (observationRegistry != null) {
      var currentObservation = observationRegistry.getCurrentObservation();
      if (currentObservation != null) {
        currentObservation.stop();
      }
    }
  }
}
