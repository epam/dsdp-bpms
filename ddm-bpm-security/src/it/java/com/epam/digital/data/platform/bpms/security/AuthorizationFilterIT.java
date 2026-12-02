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

package com.epam.digital.data.platform.bpms.security;

import org.camunda.bpm.engine.rest.dto.repository.ProcessDefinitionDto;
import org.camunda.bpm.engine.rest.dto.runtime.ProcessInstanceDto;
import org.camunda.bpm.engine.rest.dto.task.TaskDto;
import org.camunda.bpm.engine.test.Deployment;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationFilterIT extends BaseIT {

  @Test
  @Deployment(resources = "bpmn/testInitSystemVariablesProcess.bpmn")
  void shouldReadUserTasks() {
    ProcessDefinitionDto[] processDefinitionDtos = getForObject("api/process-definition",
        ProcessDefinitionDto[].class);
    ProcessDefinitionDto processDefinition = Stream.of(processDefinitionDtos)
        .filter(pd -> "testInitSystemVariablesProcess_key".equals(pd.getKey())).findFirst().get();

    ProcessInstanceDto processInstance = postForObject(
        "api/process-definition/" + processDefinition.getId() + "/start", "{}",
        ProcessInstanceDto.class);

    TaskDto[] tasks = getForObject(
        String.format("api/task?processInstanceId=%s", processInstance.getId()), TaskDto[].class);

    assertThat(tasks).isNotEmpty();
    Stream.of(tasks).forEach(task -> assertThat(task.getAssignee()).isEqualTo("testuser"));
  }

  @Test
  @Deployment(resources = "bpmn/testInitSystemVariablesProcess.bpmn")
  void shouldNotReadUserTasks() throws IOException {
    ProcessDefinitionDto[] processDefinitionDtos = getForObject("api/process-definition",
        ProcessDefinitionDto[].class);
    ProcessDefinitionDto processDefinition = Stream.of(processDefinitionDtos)
        .filter(pd -> "testInitSystemVariablesProcess_key".equals(pd.getKey())).findFirst().get();
    //create process instance
    ProcessInstanceDto processInstance = postForObject(
        "api/process-definition/" + processDefinition.getId() + "/start", "{}",
        ProcessInstanceDto.class);

    //get user tasks by another user
    String testuser2Token = new String(BaseIT.class.getResourceAsStream("/json/testuser2AccessToken.json")
        .readAllBytes());
    TaskDto[] userTasks = getForObject(
        String.format("api/task?processInstanceId=%s", processInstance.getId()), TaskDto[].class,
        testuser2Token);

    assertThat(userTasks).isEmpty();
  }

  @Test
  @Deployment(resources = "bpmn/testInitSystemVariablesProcess.bpmn")
  void shouldReadOnlyPermittedTasks() throws IOException {
    ProcessDefinitionDto[] processDefinitionDtos = getForObject("api/process-definition",
        ProcessDefinitionDto[].class);
    ProcessDefinitionDto processDefinition = Stream.of(processDefinitionDtos)
        .filter(pd -> "testInitSystemVariablesProcess_key".equals(pd.getKey())).findFirst().get();

    //testuser
    ProcessInstanceDto testUserProcessInstance = postForObject(
        "api/process-definition/" + processDefinition.getId() + "/start", "{}",
        ProcessInstanceDto.class);

    //testuser2
    String testuser2Token = new String(BaseIT.class.getResourceAsStream("/json/testuser2AccessToken.json")
        .readAllBytes());
    ProcessInstanceDto testUser2ProcessInstance = postForObject(
        "api/process-definition/" + processDefinition.getId() + "/start", "{}",
        ProcessInstanceDto.class);

    TaskDto[] testuserTasks = getForObject(
        String.format("api/task?processInstanceId=%s", testUserProcessInstance.getId()),
        TaskDto[].class);
    assertThat(testuserTasks).isNotEmpty();
    Stream.of(testuserTasks).forEach(historyTask -> {
      assertThat(historyTask.getAssignee()).isEqualTo("testuser");
    });

    TaskDto[] testuser2Tasks = getForObject(
        String.format("api/task?processInstanceId=%s", testUser2ProcessInstance.getId()),
        TaskDto[].class, testuser2Token);
    assertThat(testuserTasks).isNotEmpty();
    Stream.of(testuser2Tasks).forEach(historyTask -> {
      assertThat(historyTask.getAssignee()).isEqualTo("testuser2");
    });
  }
}
