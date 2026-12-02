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

import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("test")
@ConditionalOnProperty(prefix = "storage.message-payload", name = "type", havingValue = "external")
public class MessagePayloadStorageConfig {

  @Bean("mockMessagePayloadStorageService")
  @Primary
  public MessagePayloadStorageService messagePayloadStorageService() {
    return new MockMessagePayloadStorageService();
  }

  public static class MockMessagePayloadStorageService implements MessagePayloadStorageService {

    private final Map<String, MessagePayloadDto> storage = new HashMap<>();

    @Override
    public String putStartMessagePayload(String processDefinitionKey, String uuid,
                                         MessagePayloadDto content) {
      String key = generateKey(processDefinitionKey, uuid);
      storage.put(key, content);
      return key;
    }

    @Override
    public Optional<MessagePayloadDto> getMessagePayload(String processDefinitionKey, String key) {
      MessagePayloadDto payload = storage.get(key);
      return Optional.ofNullable(payload);
    }

    @Override
    public void deleteMessagePayload(String processDefinitionKey, String key) {
      storage.remove(key);
    }

    private String generateKey(String processDefinitionKey, String uuid) {
      return "process-definition/" + processDefinitionKey + "/start-message/" + uuid;
    }

  }
}