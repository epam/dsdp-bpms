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

package com.epam.digital.data.platform.bpm.it.storage;

import com.epam.digital.data.platform.bpm.it.BaseBpmnIT;
import com.epam.digital.data.platform.bpm.it.dto.AssertWaitingActivityDto;
import com.epam.digital.data.platform.bpm.it.dto.CompleteActivityDto;
import com.epam.digital.data.platform.bpm.it.util.CamundaAssertionUtil;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.camunda.bpm.engine.test.assertions.bpmn.BpmnAwareTests;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CompleteTaskListenerIT extends BaseBpmnIT {

  private static final String PROCESS_DEFINITION_KEY = "user-task-with-timeout";
  private static final String ACTIVITY_DEFINITION_ID = "Activity_UserTask";

  @Autowired
  private ApplicationContextService applicationContextService;

  @Test
  @Deployment(resources = "storage/bpmn/user-task-with-timeout.bpmn")
  void completeTaskListener() {
    var processInstanceId = startProcessInstance(PROCESS_DEFINITION_KEY, testUserToken);

    CamundaAssertionUtil.assertWaitingActivity(AssertWaitingActivityDto.builder()
        .processDefinitionKey(PROCESS_DEFINITION_KEY)
        .processInstanceId(processInstanceId)
        .formKey("not-exists")
        .activityDefinitionId(ACTIVITY_DEFINITION_ID)
        .build());

    completeTask(CompleteActivityDto.builder()
        .processInstanceId(processInstanceId)
        .activityDefinitionId(ACTIVITY_DEFINITION_ID)
        .completerAccessToken(testUserToken)
        .build());

    var resultStep = applicationContextService.steps().get(processInstanceId, ACTIVITY_DEFINITION_ID);
    assertThat(resultStep)
        .isNotEmpty()
        .get()
        .hasFieldOrPropertyWithValue("status", ApplicationStepInfo.Status.SUCCESS);
  }

  @Test
  @Deployment(resources = "storage/bpmn/user-task-with-timeout.bpmn")
  void completeAbandonedTaskListener() {
    var processInstanceId = startProcessInstance(PROCESS_DEFINITION_KEY, testUserToken);
    var processInstance = CamundaAssertionUtil.processInstance(processInstanceId);

    CamundaAssertionUtil.assertWaitingActivity(AssertWaitingActivityDto.builder()
        .processDefinitionKey(PROCESS_DEFINITION_KEY)
        .processInstanceId(processInstanceId)
        .formKey("not-exists")
        .activityDefinitionId(ACTIVITY_DEFINITION_ID)
        .build());

    executeWaitingJob("Event_027mlj2");

    BpmnAwareTests.assertThat(processInstance).isEnded();

    Optional<ApplicationStepInfo> resultStep =
        applicationContextService.steps().get(processInstanceId, ACTIVITY_DEFINITION_ID);
    assertThat(resultStep)
        .isNotEmpty()
        .get()
        .hasFieldOrPropertyWithValue("status", ApplicationStepInfo.Status.SUCCESS);
  }
}
