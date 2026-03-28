/*
 * Copyright 2023 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.extension.it;

import com.epam.digital.data.platform.bpms.extension.it.config.SendNotificationListener;
import com.epam.digital.data.platform.notification.dto.Recipient;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.ContainerTestUtils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SendUserNotificationDelegateIT extends BaseIT {

  @Autowired
  private EmbeddedKafkaBroker embeddedKafkaBroker;
  @Autowired
  private KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
  @Autowired
  private SendNotificationListener listener;

  @BeforeEach
  public void setUp() {
    kafkaListenerEndpointRegistry.getListenerContainers().forEach(container ->
            ContainerTestUtils.waitForAssignment(container,
                    embeddedKafkaBroker.getPartitionsPerTopic()));
  }

  @Test
  @Deployment(resources = "bpmn/delegate/sendUserNotificationDelegate.bpmn")
  public void sendNotification() {
    var processInstance =
        runtimeService.startProcessInstanceByKey("sendUserNotificationDelegate_key");

    await()
        .atMost(10, TimeUnit.SECONDS)
        .pollDelay(100, TimeUnit.MILLISECONDS)
        .untilAsserted(
            () -> {
              var storage = listener.getStorage();
              var actual = storage.get(processInstance.getProcessInstanceId());
              assertThat(actual.getRecipients().get(0).getParameters())
                  .isEqualTo(Map.of("name", "John"));
              assertThat(actual.getRecipients().get(0).getId()).isEqualTo("testuser");
              assertThat(actual.getRecipients().get(0).getRealm())
                  .isEqualTo(Recipient.RecipientRealm.CITIZEN);
              assertThat(actual.getContext().getSystem()).isEqualTo("Low-code Platform");
              assertThat(actual.getContext().getBusinessActivity())
                  .isEqualTo("send_exerpt_notification");
              assertThat(actual.getContext().getBusinessProcessInstanceId())
                  .isEqualTo(processInstance.getId());
              assertThat(actual.getContext().getBusinessProcessDefinitionId())
                  .isEqualTo(processInstance.getProcessDefinitionId());
              assertThat(actual.getContext().getBusinessProcess())
                  .isEqualTo("sendUserNotificationDelegate_key");
              assertThat(actual.getNotification().getTemplateName())
                  .isEqualTo("specific_exerpt_generated");
              assertThat(actual.getNotification().getTitle())
                  .isEqualTo("Excerpt successfully generated");

              assertThat(processInstance.isEnded()).isTrue();
            });
  }

  @Test
  @Deployment(resources = "bpmn/delegate/sendUserNotificationDelegate.bpmn")
  public void sendNotificationWithLanguage() {
    var processInstance =
        runtimeService.startProcessInstanceByKey("sendUserNotificationDelegate_with_lang_key");

    await()
        .atMost(10, TimeUnit.SECONDS)
        .pollDelay(100, TimeUnit.MILLISECONDS)
        .untilAsserted(
            () -> {
              var storage = listener.getStorage();
              var actual = storage.get(processInstance.getProcessInstanceId());
              assertThat(actual.getRecipients().get(0).getParameters())
                  .isEqualTo(Map.of("name", "John"));
              assertThat(actual.getRecipients().get(0).getId()).isEqualTo("testuser");
              assertThat(actual.getRecipients().get(0).getRealm())
                  .isEqualTo(Recipient.RecipientRealm.CITIZEN);
              assertThat(actual.getContext().getSystem()).isEqualTo("Low-code Platform");
              assertThat(actual.getContext().getBusinessActivity())
                  .isEqualTo("send_notification_lang");
              assertThat(actual.getContext().getBusinessProcessInstanceId())
                  .isEqualTo(processInstance.getId());
              assertThat(actual.getContext().getBusinessProcessDefinitionId())
                  .isEqualTo(processInstance.getProcessDefinitionId());
              assertThat(actual.getContext().getBusinessProcess())
                  .isEqualTo("sendUserNotificationDelegate_with_lang_key");
              assertThat(actual.getNotification().getTemplateName())
                  .isEqualTo("specific_exerpt_generated");
              assertThat(actual.getNotification().getTitle())
                  .isEqualTo("Excerpt successfully generated");
              assertThat(actual.getNotification().getLanguage()).isEqualTo("fr");

              assertThat(processInstance.isEnded()).isTrue();
            });
  }

  @Test
  @Deployment(resources = "bpmn/delegate/sendUserNotificationDelegate.bpmn")
  public void expectErrorOnSendNotificationWithInvalidLanguage() {
    var ex = assertThrows(IllegalArgumentException.class, () -> runtimeService
                    .startProcessInstanceByKey("sendUserNotificationDelegate_with_invalid_lang_key"));
    assertThat(ex.getMessage()).isEqualTo("Language is not in a list of ISO languages: non_iso_language");
  }
}
