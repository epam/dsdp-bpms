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

import com.epam.digital.data.platform.bpms.api.dto.ExternalTaskMessage;
import com.epam.digital.data.platform.bpms.engine.config.rabbitmq.ExternalTaskRabbitProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ExternalTaskRabbitPublisherTest {

  @InjectMocks
  private ExternalTaskRabbitPublisher publisher;
  @Mock
  private RabbitTemplate externalTaskRabbitTemplate;
  @Mock
  private ExternalTaskRabbitProperties properties;
  @Mock
  private TaskScheduler lockExpiryTaskScheduler;

  private static final String EXCHANGE = "bpm.external-tasks";
  private static final String TOPIC = "my-topic";

  @BeforeEach
  void setUp() {
    org.mockito.Mockito.when(properties.getExchangeName()).thenReturn(EXCHANGE);
  }

  @Test
  void publishExternalTaskAvailable_sendsToExchangeWithTopicRoutingKey() {
    var dto = buildDto();

    publisher.publishExternalTaskAvailable(dto);

    verify(externalTaskRabbitTemplate).convertAndSend(EXCHANGE, TOPIC, dto);
  }

  @Test
  void publishExternalTaskAvailable_propagatesAmqpException() {
    doThrow(new AmqpException("conn lost"))
        .when(externalTaskRabbitTemplate)
        .convertAndSend(any(String.class), any(String.class), any(ExternalTaskMessage.class));

    var dto = buildDto();
    assertThatThrownBy(() -> publisher.publishExternalTaskAvailable(dto))
        .isInstanceOf(AmqpException.class)
        .hasMessage("conn lost");
  }

  @Test
  void publishWithDelay_positiveDelay_schedulesTask() {
    var dto = buildDto();

    publisher.publishWithDelay(dto, 5000L);

    // scheduler called once; nothing sent to RabbitMQ yet
    verify(lockExpiryTaskScheduler).schedule(any(Runnable.class), any(Instant.class));
    verify(externalTaskRabbitTemplate, never())
        .convertAndSend(any(String.class), any(String.class), any(ExternalTaskMessage.class));
  }

  @Test
  void publishWithDelay_scheduledRunnablePublishesImmediately() {
    var dto = buildDto();
    var runnableCaptor = ArgumentCaptor.forClass(Runnable.class);

    publisher.publishWithDelay(dto, 5000L);
    verify(lockExpiryTaskScheduler).schedule(runnableCaptor.capture(), any(Instant.class));

    // simulate the scheduler firing
    runnableCaptor.getValue().run();

    verify(externalTaskRabbitTemplate).convertAndSend(EXCHANGE, TOPIC, dto);
  }

  @Test
  void publishWithDelay_scheduledInstantIsApproximatelyNowPlusDelay() {
    var before = Instant.now();
    var instantCaptor = ArgumentCaptor.forClass(Instant.class);

    publisher.publishWithDelay(buildDto(), 10_000L);

    verify(lockExpiryTaskScheduler).schedule(any(Runnable.class), instantCaptor.capture());
    var scheduled = instantCaptor.getValue();
    var after = Instant.now();
    // scheduled instant should be between [before + 10s] and [after + 10s]
    assertThat(scheduled).isAfterOrEqualTo(before.plusMillis(10_000L))
        .isBeforeOrEqualTo(after.plusMillis(10_000L));
  }

  @Test
  void publishWithDelay_zeroDelay_publishesImmediatelyWithoutScheduling() {
    var dto = buildDto();

    publisher.publishWithDelay(dto, 0L);

    verify(externalTaskRabbitTemplate).convertAndSend(EXCHANGE, TOPIC, dto);
    verify(lockExpiryTaskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
  }

  @Test
  void publishWithDelay_negativeDelay_publishesImmediatelyWithoutScheduling() {
    var dto = buildDto();

    publisher.publishWithDelay(dto, -1L);

    verify(externalTaskRabbitTemplate).convertAndSend(EXCHANGE, TOPIC, dto);
    verify(lockExpiryTaskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
  }

  private ExternalTaskMessage buildDto() {
    return ExternalTaskMessage.builder()
        .taskId("task-1")
        .topicName(TOPIC)
        .processInstanceId("pi-1")
        .build();
  }
}
