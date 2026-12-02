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

import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.dataaccessor.sysvar.StartFormCephKeyVariable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

/**
 * The class represents an implementation of {@link ExecutionListener} listener that is used to
 * remove start form and user task form data after a configurable delay, allowing the UI
 * time to read the final steps. Pending cleanup is held in memory and is lost on application restart.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FormDataCleanerEndEventListener implements ExecutionListener {

  private final StartFormCephKeyVariable startFormCephKeyVariable;
  private final TaskExecutor endEventListenerExecutor;
  private final ApplicationContextService applicationContextService;

  /** Retention delay in seconds after the end event; defaults to 30 seconds. */
  @Value("${cleanup.bp-end-listeners.form-data-cleaner.delay-seconds:30}")
  private final long cleanupDelaySeconds;

  /**
   * Delays dispatch to the existing executor without occupying a worker during the delay.
   *
   * @param execution the execution reaching the end event
   */
  @Override
  public void notify(DelegateExecution execution) {
    var startFormDataCephKey = startFormCephKeyVariable.from(execution).get();
    var processInstanceId = execution.getProcessInstanceId();
    var processDefinitionId = execution.getProcessDefinitionId();
    CompletableFuture.delayedExecutor(cleanupDelaySeconds, TimeUnit.SECONDS, endEventListenerExecutor).execute(() -> {
      try {
        applicationContextService.vars().deleteContext(processInstanceId);
        applicationContextService.steps().deleteContext(processInstanceId);
        if (startFormDataCephKey != null) {
          applicationContextService.steps().deleteContext(startFormDataCephKey);
        }
      } catch (RuntimeException ex) {
        log.warn(
            "Error while deleting form data from storage, processDefinitionId={}, " +
                "processInstanceId={}, startFormDataCephKey={}",
            processDefinitionId, processInstanceId, startFormDataCephKey, ex);
      }
    });
  }

}
