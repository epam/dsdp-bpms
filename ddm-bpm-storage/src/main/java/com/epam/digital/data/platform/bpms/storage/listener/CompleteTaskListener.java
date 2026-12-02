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

package com.epam.digital.data.platform.bpms.storage.listener;

import com.epam.digital.data.platform.model.ApplicationStepInfo;
import java.util.Optional;

import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.camunda.bpm.engine.impl.cfg.TransactionState;
import org.camunda.bpm.engine.impl.context.Context;
import org.camunda.bpm.engine.impl.persistence.entity.ExecutionEntity;
import org.springframework.stereotype.Component;

/**
 * Camunda {@link TaskListener} that marks the corresponding {@link ApplicationStepInfo} as
 * {@link ApplicationStepInfo.Status#SUCCESS} when a user task is completed.
 * <p>
 * The listener is invoked on the {@code complete} event of every user task. It looks up the step
 * info stored under the root process instance ID and the task definition key, then registers a
 * post-commit transaction listener that persists an updated copy with the {@code SUCCESS} status.
 * Writing after commit ensures that the Camunda transaction is fully committed before the external
 * storage is updated, preventing stale or inconsistent step state in case of a rollback.
 * <p>
 * If no step info is found (which is not expected under normal flow), a warning is logged and the
 * listener exits without making any changes.
 *
 * @see TaskListener
 * @see ApplicationContextService
 * @see ApplicationStepInfo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CompleteTaskListener implements TaskListener {

  private final ApplicationContextService applicationContextService;

  /**
   * Handles the task completion event by scheduling a post-commit update of the step status
   * to {@code SUCCESS}.
   *
   * @param delegateTask the completed task delegate provided by the Camunda engine
   */
  @Override
  public void notify(DelegateTask delegateTask) {
    var execution = (ExecutionEntity) delegateTask.getExecution();
    var taskDefinitionKey = delegateTask.getTaskDefinitionKey();
    var processInstanceId = execution.getRootProcessInstanceId();

    log.debug("Completing task '{}' in process instance '{}'.", taskDefinitionKey, processInstanceId);

    var stepsService = applicationContextService.steps();
    Optional<ApplicationStepInfo> stepOpt = stepsService.get(processInstanceId, taskDefinitionKey);
    if (stepOpt.isEmpty()) {
      log.warn("Step info not found for process instance '{}' and task '{}'. Skipping status update.",
          processInstanceId, taskDefinitionKey);
      return;
    }

    var step = stepOpt.get();
    var updatedStep = new ApplicationStepInfo(
        step.id(),
        step.type(),
        ApplicationStepInfo.Status.SUCCESS,
        step.form(),
        step.details()
    );

    Context.getCommandContext()
        .getTransactionContext()
        .addTransactionListener(TransactionState.COMMITTED, commandContext -> {
          stepsService.put(processInstanceId, taskDefinitionKey, updatedStep);
          log.debug("Step info for task '{}' in process instance '{}' marked as SUCCESS.",
              taskDefinitionKey, processInstanceId);
        });
  }
}
