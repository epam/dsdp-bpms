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
package com.epam.digital.data.platform.bpm.observation.metrics.externaltask;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;
import org.camunda.bpm.engine.ProcessEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class ExternalTaskMeterBinder implements MeterBinder {

  private static final String TOPIC_TAG = "topic";

  private final ProcessEngine processEngine;

  @Value("${bpm.observation.metrics.external-task.observe-topics}")
  private List<String> topicsToObserve = new ArrayList<>();

  @Override
  public void bindTo(@NonNull MeterRegistry registry) {
    registerLockedTasks(registry);
    registerNotLockedTasks(registry);
    registerCreatedTasks(registry);
    registerCompletedTasks(registry);
    registerFailedTasks(registry);
    registerIncidents(registry);
  }

  private void registerIncidents(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.no.retries.external.tasks", () -> processEngine
            .getExternalTaskService()
            .createExternalTaskQuery()
            .topicName(topic)
            .noRetriesLeft()
            .count())
        .description("Number of external tasks with no retries left. Can be used to detect incidents.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

  private void registerNotLockedTasks(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.available.external.tasks", () -> processEngine
            .getExternalTaskService()
            .createExternalTaskQuery()
            .topicName(topic)
            .notLocked()
            .withRetriesLeft()
            .count())
        .description("Number of external tasks that are not locked and with retries left.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

  private void registerLockedTasks(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.locked.external.tasks", () -> processEngine
            .getExternalTaskService()
            .createExternalTaskQuery()
            .topicName(topic)
            .locked()
            .count())
        .description("Number of external tasks that are locked by workers.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

  private void registerCompletedTasks(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.completed.external.tasks", () -> processEngine
            .getHistoryService()
            .createHistoricExternalTaskLogQuery()
            .topicName(topic)
            .successLog()
            .count())
        .description("Number of external tasks that were completed successfully.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

  private void registerFailedTasks(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.failed.external.tasks", () -> processEngine
            .getHistoryService()
            .createHistoricExternalTaskLogQuery()
            .topicName(topic)
            .failureLog()
            .count())
        .description("Number of failed external tasks. Note that one task can be failed multiple times with retries.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

  private void registerCreatedTasks(MeterRegistry registry) {
    this.topicsToObserve.forEach(topic -> Gauge.builder("camunda.engine.created.external.tasks", () -> processEngine
            .getHistoryService()
            .createHistoricExternalTaskLogQuery()
            .topicName(topic)
            .creationLog()
            .count())
        .description("Number of external tasks that were created.")
        .tag(TOPIC_TAG, topic)
        .register(registry));
  }

}
