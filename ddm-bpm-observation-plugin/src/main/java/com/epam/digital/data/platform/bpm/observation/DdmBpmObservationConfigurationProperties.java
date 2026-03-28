/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.bpm.observation;

import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmAsyncJobsMetric;
import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmBusinessProcessMetric;
import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmHistoryCleanupMetric;
import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmMetric;
import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmProcessEngineMetric;
import com.epam.digital.data.platform.bpm.observation.metrics.DdmBpmSubscriptionsMetric;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bpm.observation")
@Getter
@Setter
public class DdmBpmObservationConfigurationProperties {

  private boolean enabled = true;
  private MetricsConfiguration metrics = new MetricsConfiguration();
  private TracingConfiguration tracing = new TracingConfiguration();

  @Getter
  @Setter
  public static class MetricsConfiguration {

    private boolean enabled = false;
    private Metrics[] included = Metrics.values();

    @RequiredArgsConstructor
    @Getter
    public enum Metrics {
      ASYNC_JOBS(DdmBpmAsyncJobsMetric.values()),
      BUSINESS_PROCESS(DdmBpmBusinessProcessMetric.values()),
      HISTORY_CLEANUP(DdmBpmHistoryCleanupMetric.values()),
      PROCESS_ENGINE(DdmBpmProcessEngineMetric.values()),
      SUBSCRIPTIONS(DdmBpmSubscriptionsMetric.values());

      private final DdmBpmMetric[] metrics;
    }
  }

  @Getter
  @Setter
  public static class TracingConfiguration {

    private boolean enabled = false;
    private long flushRate = 30000;
    private String bpServiceName;
    private EngineTracingConfiguration engine = new EngineTracingConfiguration();

    @Getter
    @Setter
    public static class EngineTracingConfiguration {

      private boolean enabled = true;
      private ActivityType[] includedActivities = ActivityType.values();

      public enum ActivityType {
        SERVICE_TASK,
        SUB_PROCESS,
        SCRIPT_TASK,
        INTERMEDIATE_THROW_EVENT,
        INTERMEDIATE_CATCH_EVENT,
        SEND_TASK,
        RECEIVE_TASK,
        USER_TASK,
        BUSINESS_RULE_TASK,
        MANUAL_TASK,
        CALL_ACTIVITY
      }
    }
  }
}
