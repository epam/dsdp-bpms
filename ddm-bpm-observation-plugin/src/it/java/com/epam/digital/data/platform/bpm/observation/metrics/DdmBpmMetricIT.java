/*
 * Copyright 2024-2025 EPAM Systems.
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

package com.epam.digital.data.platform.bpm.observation.metrics;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import com.epam.digital.data.platform.bpm.observation.BaseIT;
import io.zonky.test.db.postgres.embedded.LiquibasePreparer;
import lombok.SneakyThrows;

class  DdmBpmMetricIT extends BaseIT {

  @Autowired
  private DataSource dataSource;

  @ParameterizedTest
  @MethodSource("provideParamsForMetrics")
  @SneakyThrows
  void testMetricGathering(String sqlScript, DdmBpmMetric metric, double expectedMetricNumber) {
    if (Objects.nonNull(sqlScript)) {
      LiquibasePreparer.forClasspathLocation(StringUtils.join("liquibase/",sqlScript)).prepare(dataSource);
    }

    final var metricName = metric.getName().replace(".", "_");
    final var metricDescription = metric.getDescription();

    final var expectedContent = String.format(Locale.US,"# HELP %s %s%n# TYPE %s gauge%n%s %.1f",
        metricName, metricDescription, metricName, metricName, expectedMetricNumber);

    Assertions.assertThat(sendGet("/actuator/prometheus")).contains(expectedContent);
  }

  private static Stream<Arguments> provideParamsForMetrics() {
    return Stream.of(
        Arguments.of("user-count-metric.sql", DdmBpmProcessEngineMetric.USER_COUNT_METRIC, 3D),
        Arguments.of("auth-count-metric.sql", DdmBpmProcessEngineMetric.AUTHORIZATION_COUNT_METRIC, 4D),
        Arguments.of(null, DdmBpmProcessEngineMetric.DEPLOYMENTS_METRIC, 1D),
        Arguments.of(null, DdmBpmProcessEngineMetric.ACTIVE_PROCESS_DEFINITIONS_METRIC, 19D),
        Arguments.of("user-tasks-metrics.sql", DdmBpmBusinessProcessMetric.ACTIVE_USER_TASKS_METRIC, 9D),
        Arguments.of("user-tasks-metrics.sql", DdmBpmBusinessProcessMetric.ACTIVE_USER_TASKS_ASSIGNED_METRIC, 5D),
        Arguments.of("user-tasks-metrics.sql", DdmBpmBusinessProcessMetric.ACTIVE_USER_TASKS_UNASSIGNED_METRIC, 4D),
        Arguments.of("process-instance-metrics.sql", DdmBpmBusinessProcessMetric.COMPLETED_ROOT_PROCESS_INSTANCES_METRIC, 3D),
        Arguments.of("process-instance-metrics.sql", DdmBpmBusinessProcessMetric.TERMINATED_ROOT_PROCESS_INSTANCES_METRIC, 2D),
        Arguments.of("process-instance-metrics.sql", DdmBpmBusinessProcessMetric.SUSPENDED_ROOT_PROCESS_INSTANCES_METRIC, 2D),
        Arguments.of("process-instance-metrics.sql", DdmBpmBusinessProcessMetric.ACTIVE_ROOT_PROCESS_INSTANCES_METRIC, 1D),
        Arguments.of("process-instance-metrics.sql", DdmBpmBusinessProcessMetric.ROOT_PROCESS_INSTANCES_METRIC, 9D),
        Arguments.of("active-incidents-metric.sql", DdmBpmBusinessProcessMetric.ACTIVE_INCIDENTS_METRIC, 6D),
        Arguments.of("subscription-metrics.sql", DdmBpmSubscriptionsMetric.ACTIVE_SIGNAL_EVENT_SUBSCRIPTIONS_METRIC, 1D),
        Arguments.of("subscription-metrics.sql", DdmBpmSubscriptionsMetric.ACTIVE_CONDITIONAL_EVENT_SUBSCRIPTIONS_METRIC, 2D),
        Arguments.of("subscription-metrics.sql", DdmBpmSubscriptionsMetric.ACTIVE_COMPENSATE_EVENT_SUBSCRIPTIONS_METRIC, 3D),
        Arguments.of("subscription-metrics.sql", DdmBpmSubscriptionsMetric.ACTIVE_MESSAGE_EVENT_SUBSCRIPTIONS_METRIC, 4D),
        Arguments.of("async-jobs-metrics.sql", DdmBpmAsyncJobsMetric.MESSAGE_JOBS_METRIC, 3D),
        Arguments.of("async-jobs-metrics.sql", DdmBpmAsyncJobsMetric.TIMER_JOBS_METRIC, 2D),
        Arguments.of("async-jobs-metrics.sql", DdmBpmAsyncJobsMetric.EXECUTABLE_TIMER_JOBS_METRIC, 1D),
        Arguments.of("async-jobs-metrics.sql", DdmBpmAsyncJobsMetric.EXECUTABLE_JOBS_METRIC, 4D),
        Arguments.of("history-cleanup-metric.sql", DdmBpmHistoryCleanupMetric.REMOVED_PROCESS_INSTANCES_METRICS, 702D),
        Arguments.of("history-cleanup-metric.sql", DdmBpmHistoryCleanupMetric.REMOVED_TASKS_METRICS, 2792D)
    );
  }
}
