package com.epam.digital.data.platform.bpms.engine.config.parse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.camunda.bpm.engine.impl.bpmn.parser.BpmnParser;
import org.camunda.bpm.engine.impl.core.variable.mapping.InputParameter;
import org.camunda.bpm.engine.impl.core.variable.mapping.IoMapping;
import org.camunda.bpm.engine.impl.core.variable.mapping.value.ParameterValueProvider;
import org.camunda.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.camunda.bpm.engine.impl.pvm.process.ActivityImpl;
import org.camunda.bpm.engine.impl.task.TaskDefinition;
import org.camunda.bpm.engine.impl.util.xml.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransientBpmnParseTest {
  private TransientBpmnParse transientBpmnParse;

  @Mock
  private BpmnParser bpmnParser;

  @Mock
  private Element activityElement;

  @Mock
  private ActivityImpl activity;

  @Mock
  private IoMapping ioMapping;

  @Mock
  private InputParameter inputParameter;

  @Mock
  private ParameterValueProvider valueProvider;

  @Mock
  private Element taskElement;

  @Mock
  private TaskDefinition taskDefinition;

  @Mock
  private Element processElement;

  @Mock
  private ProcessDefinitionEntity processDefinition;

  @BeforeEach
  void setUp() {
    transientBpmnParse = new TransientBpmnParse(bpmnParser);
  }

  @Test
  void parseActivityInputOutput_shouldDoNothing_whenIoMappingIsNull() {
    when(activity.getIoMapping()).thenReturn(null);

    transientBpmnParse.parseActivityInputOutput(activityElement, activity);

    verify(activity).getIoMapping();
  }

  @Test
  void parseActivityInputOutput_shouldWrapInputParameters_whenIoMappingExists() {
    when(activity.getIoMapping()).thenReturn(ioMapping);
    when(inputParameter.getName()).thenReturn("testParam");
    when(inputParameter.getValueProvider()).thenReturn(valueProvider);
    when(ioMapping.getInputParameters()).thenReturn(List.of(inputParameter));

    transientBpmnParse.parseActivityInputOutput(activityElement, activity);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<InputParameter>> captor = ArgumentCaptor.forClass(List.class);
    verify(ioMapping).setInputParameters(captor.capture());

    var capturedList = captor.getValue();
    assertThat(capturedList).hasSize(1);
    assertThat(capturedList.get(0)).isInstanceOf(TransientInputParameter.class);
  }

  @Test
  void parseActivityInputOutput_shouldHandleEmptyInputParameters() {
    when(activity.getIoMapping()).thenReturn(ioMapping);
    when(ioMapping.getInputParameters()).thenReturn(Collections.emptyList());

    transientBpmnParse.parseActivityInputOutput(activityElement, activity);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<InputParameter>> captor = ArgumentCaptor.forClass(List.class);
    verify(ioMapping).setInputParameters(captor.capture());

    var capturedList = captor.getValue();
    assertThat(capturedList).isEmpty();
  }

  @Test
  void parseUserTaskCustomExtensions_shouldNotSetAssigneeToNull_whenAssigneeIsNull() {
    when(taskElement.attributeNS(any(), eq("assignee"))).thenReturn(null);

    transientBpmnParse.parseUserTaskCustomExtensions(taskElement, activity, taskDefinition);

    verify(taskDefinition, never()).setAssigneeExpression(null);
  }

  @Test
  void validateAndSetHTTL_shouldSetDefault180_whenExceptionOccurs() {
    when(processDefinition.getKey()).thenReturn("testProcess");

    transientBpmnParse.validateAndSetHTTL(processElement, processDefinition, false);

    verify(processDefinition).setHistoryTimeToLive(180);
  }
}
