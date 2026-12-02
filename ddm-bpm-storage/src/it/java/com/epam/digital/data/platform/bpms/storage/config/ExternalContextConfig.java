/*
 * Copyright 2026 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.storage.config;

import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Configuration
public class ExternalContextConfig {

  @Bean
  @Primary
  public ApplicationContextService createApplicationContextService() {
    return new MockApplicationContextService();
  }

  public static class MockApplicationContextService extends ApplicationContextService {

    private final MockServiceExternalContext steps;
    private final MockServiceExternalContext vars;

    public MockApplicationContextService() {
      super(Map.of());
      steps = new MockServiceExternalContext();
      vars = new MockServiceExternalContext();
    }

    @Override
    public Service steps() {
      return steps;
    }

    @Override
    public Service vars() {
      return vars;
    }

    public void cleanUp() {
      steps.cleanUp();
      vars.cleanUp();
    }
  }

  public static class MockServiceExternalContext extends ApplicationContextService.Service {
    private final Map<String, Object> storage = new HashMap<>();

    public MockServiceExternalContext() {
      super(null);
    }

    @Override
    public <T> void put(@NonNull String contextId, @NonNull String entryName, @Nullable T value) {
      this.storage.put(contextId + entryName, value);
    }

    @Override
    public <T> Optional<T> get(@NonNull String contextId, @NonNull String entryName) {
      return (Optional<T>) Optional.ofNullable(this.storage.get(contextId + entryName));
    }

    @Override
    public <T> T getOrDefault(@NonNull String contextId, @NonNull String entryName, @Nullable T defaultValue) {
      return (T) get(contextId, entryName).orElse(defaultValue);
    }

    @Override
    public Map<String, Object> getAll(@NonNull String contextId) {
      return this.storage;
    }

    @Override
    public boolean delete(@NonNull String contextId, @NonNull String entryName) {
      return this.storage.remove(contextId + entryName) != null;
    }

    @Override
    public boolean deleteContext(@NonNull String contextId) {
      return storage.keySet().removeIf(key -> key.contains(contextId));
    }

    @Override
    public boolean exists(@NonNull String contextId, @NonNull String entryName) {
      return this.storage.containsKey(contextId + entryName);
    }

    public void cleanUp() {
      storage.clear();
    }
  }
}
