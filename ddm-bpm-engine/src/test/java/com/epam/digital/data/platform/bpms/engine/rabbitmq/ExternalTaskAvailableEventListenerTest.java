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

package com.epam.digital.data.platform.bpms.engine.rabbitmq;

import com.epam.digital.data.platform.bpms.engine.service.ExternalTaskAvailableEvent;
import org.camunda.bpm.engine.RuntimeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExternalTaskAvailableEventListenerTest {

  @InjectMocks
  private ExternalTaskAvailableEventListener listener;
  @Mock
  private ExternalTaskRabbitPublisher publisher;
  @Mock
  private RuntimeService runtimeService;

  @Test
  void onExternalTaskAvailable_zeroDelay_publishesImmediately() {
    var event = ExternalTaskAvailableEvent.builder()
        .taskId("task-1")
        .topicName("my-topic")
        .processInstanceId("pi-1")
        .delayMs(0L)
        .build();

    listener.onExternalTaskAvailable(event);

    verify(publisher).publishExternalTaskAvailable(
        argThat(dto -> "task-1".equals(dto.getTaskId())
            && "my-topic".equals(dto.getTopicName())
            && "pi-1".equals(dto.getProcessInstanceId())));
    verify(publisher, never()).publishWithDelay(any(), any(Long.class));
  }

  @Test
  void onExternalTaskAvailable_nonZeroDelay_publishesWithDelay() {
    var event = ExternalTaskAvailableEvent.builder()
        .taskId("task-1")
        .topicName("my-topic")
        .processInstanceId("pi-1")
        .delayMs(5000L)
        .build();

    listener.onExternalTaskAvailable(event);

    verify(publisher).publishWithDelay(
        argThat(dto -> "task-1".equals(dto.getTaskId())
            && "my-topic".equals(dto.getTopicName())
            && "pi-1".equals(dto.getProcessInstanceId())),
        eq(5000L));
    verify(publisher, never()).publishExternalTaskAvailable(any());
  }

  @Test
  void onExternalTaskAvailable_nullTopicName_skipsPublish() {
    var event = ExternalTaskAvailableEvent.builder()
        .taskId("task-1")
        .topicName(null)
        .delayMs(0L)
        .build();

    listener.onExternalTaskAvailable(event);

    verify(publisher, never()).publishExternalTaskAvailable(any());
    verify(publisher, never()).publishWithDelay(any(), any(Long.class));
  }
}
