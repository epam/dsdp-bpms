/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.storage.listener;

import com.epam.digital.data.platform.bpms.api.dto.FileStorageCleanupDto;
import com.epam.digital.data.platform.starter.kafka.config.properties.KafkaProperties;
import com.google.common.annotations.VisibleForTesting;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.springframework.context.annotation.Lazy;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * The class represents an implementation of {@link ExecutionListener} listener that is used to
 * remove files from storage before the completion of the business process instance.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileCleanerEndEventListener implements ExecutionListener {

  @VisibleForTesting
  static final String TOPIC_KEY = "lowcode-file-storage-cleanup-topic";

  private final KafkaTemplate<String, Object> kafkaTemplate;
  @Lazy
  private final KafkaProperties kafkaProperties;

  @Override
  public void notify(DelegateExecution execution) {
    sendToKafka(execution);
  }

  private void sendToKafka(DelegateExecution execution) {
    var topic = kafkaProperties.getTopics().get(TOPIC_KEY);
    var processInstanceId = execution.getProcessInstanceId();
    var data = new FileStorageCleanupDto(processInstanceId);

    var future = kafkaTemplate.send(topic, data);

    future.whenComplete((result, ex) -> {
      if (Objects.nonNull(ex)) {
        log.error("Failed sending message about file cleanup in process {}. Cause : {}",
            processInstanceId, ex.getMessage(), ex);
      } else {
        log.info("Successful sent message about file cleanup in process {}",
            processInstanceId);
      }
    });
  }
}
