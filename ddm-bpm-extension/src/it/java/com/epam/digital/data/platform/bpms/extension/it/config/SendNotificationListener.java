/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.extension.it.config;

import com.epam.digital.data.platform.notification.dto.UserNotificationMessageDto;
import lombok.AllArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@AllArgsConstructor
@Component
public class SendNotificationListener {

  private Map<String, UserNotificationMessageDto> storage;

  @KafkaListener(
      topics = "#{kafkaProperties.topics.get('user-notifications')}",
      groupId = "#{kafkaProperties.consumer.groupId}",
      containerFactory = "concurrentKafkaListenerContainerFactory",
      autoStartup = "true")
  public void receive(UserNotificationMessageDto input) {
    storage.put(input.getContext().getBusinessProcessInstanceId(), input);
  }

  public Map<String, UserNotificationMessageDto> getStorage() {
    return storage;
  }
}
