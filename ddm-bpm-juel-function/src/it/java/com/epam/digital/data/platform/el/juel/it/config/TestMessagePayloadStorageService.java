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

package com.epam.digital.data.platform.el.juel.it.config;

import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageService;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class TestMessagePayloadStorageService implements MessagePayloadStorageService {

  private final Map<String, MessagePayloadDto> storage = new HashMap<>();

  @Override
  public String putStartMessagePayload(String processDefinitionKey, String uuid, MessagePayloadDto content) {
    storage.put(uuid, content);
    return uuid;
  }

  @Override
  public Optional<MessagePayloadDto> getMessagePayload(String processDefinitionKey, String key) {
    return Optional.ofNullable(storage.get(key));
  }

  @Override
  public void deleteMessagePayload(String processDefinitionKey, String key) {
    storage.remove(key);
  }
}
