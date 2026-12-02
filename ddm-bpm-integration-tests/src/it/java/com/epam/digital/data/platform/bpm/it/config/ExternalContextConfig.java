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

package com.epam.digital.data.platform.bpm.it.config;

import com.epam.digital.data.platform.storage.context.model.ApplicationContextType;
import com.epam.digital.data.platform.storage.context.repository.ApplicationContextRepository;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Configuration
public class ExternalContextConfig {

  @Bean
  public MockserviceExternalContext vars() {
    return new MockserviceExternalContext();
  }

  @Bean
  public MockserviceExternalContext steps() {
    return new MockserviceExternalContext();
  }

  @Bean
  @Primary
  public ApplicationContextService createApplicationContextService(
      MockserviceExternalContext vars, MockserviceExternalContext steps) {

    var repositories = new EnumMap<ApplicationContextType, ApplicationContextRepository>
        (ApplicationContextType.class);
    repositories.put(ApplicationContextType.VARS, vars);
    repositories.put(ApplicationContextType.STEPS, steps);
    return new ApplicationContextService(repositories);
  }

  @Bean
  @Primary
  public MessagePayloadStorageService createMessagePayloadStorageService() {
    return new MockserviceMessagePayloadStorageService();
  }

  public static class MockserviceExternalContext implements ApplicationContextRepository {
    private final Map<String, Object> storage = new HashMap<>();

    @Override
    public <T> void put(@NonNull String contextId, @NonNull String entryName, T value) {
      storage.put(contextId + entryName, value);
    }

    @Override
    public <T> Optional<T> get(@NonNull String contextId, @NonNull String entryName) {
      if (!storage.containsKey(contextId + entryName)) {
        return Optional.empty();
      }
      return Optional.of((T) storage.get(contextId + entryName));
    }

    @Override
    public Map<String, Object> getAll(@NonNull String contextId) {
      return storage;
    }

    @Override
    public boolean delete(@NonNull String contextId, @NonNull String entryName) {
      storage.remove(contextId + entryName);
      return true;
    }

    @Override
    public boolean deleteAll(@NonNull String contextId) {
      storage.keySet().removeIf(key -> key.contains(contextId));
      return true;
    }

    @Override
    public boolean exists(@NonNull String contextId, @NonNull String entryName) {
      return storage.containsKey(contextId + entryName);
    }

    public void clear() {
      storage.clear();
    }
  }

  public static class MockserviceMessagePayloadStorageService implements MessagePayloadStorageService {

    private final Map<String, Object> storage = new HashMap<>();

    @Override
    public String putStartMessagePayload(String processDefinitionKey, String uuid, MessagePayloadDto content) {
      storage.put(processDefinitionKey + uuid, content);
      return uuid;
    }

    @Override
    public Optional<MessagePayloadDto> getMessagePayload(String processDefinitionKey, String key) {
      return Optional.ofNullable((MessagePayloadDto) storage.get(processDefinitionKey + key));
    }

    @Override
    public void deleteMessagePayload(String processDefinitionKey, String key) {
      storage.remove(processDefinitionKey + key);
    }
  }
}
