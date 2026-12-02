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

package com.epam.digital.data.platform.bpms.storage.schedule;

import com.epam.digital.data.platform.storage.file.service.DistributedLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Scheduled job for cleaning up old process instances.
 * <p>
 * Uses distributed locking via PostgreSQL advisory locks to ensure the job
 * runs only once across multiple pod instances in a clustered environment.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "bpms.scheduled.clean-process.enabled", havingValue = "true")
public class BPDeleteScheduler {
  private static final String LOCK_NAME = "business-process-cleaner-job";

  @Value("${bpms.scheduled.clean-process.ttl:30D}")
  private Duration ttl;

  @Value("${bpms.scheduled.clean-process.batch-size:150}")
  private int batchSize;

  private final HistoryService historyService;
  private final RuntimeService runtimeService;
  private final DistributedLockService distributedLockService;

  @Scheduled(cron = "${bpms.scheduled.clean-process.cron}",
      zone = "${bpms.scheduled.clean-process.timezone}")
  @Transactional
  public void cleanup() {
    log.info("Attempting to acquire lock for scheduled job: {}", LOCK_NAME);
    if (!distributedLockService.tryAcquireLock(LOCK_NAME)) {
      log.debug("Could not acquire lock for scheduled job: {}. Another instance is already running this job.",
          LOCK_NAME);
      return;
    }

    // Lock is automatically released when the transaction ends (commit or rollback)
    log.debug("Lock acquired. Starting cleanup of old process instances (older than {} days)", ttl);
    Date threshold = Date.from(Instant.now().minus(ttl));
    int totalDeleted = 0;

    while (true) {
      List<HistoricProcessInstance> oldProcesses = historyService.createHistoricProcessInstanceQuery()
          .rootProcessInstances()
          .unfinished()
          .startedBefore(threshold)
          .listPage(0, batchSize);

      if (oldProcesses.isEmpty()) {
        log.info("No unfinished process instances found");
        break;
      }

      List<String> ids = oldProcesses.stream().map(HistoricProcessInstance::getId)
          .toList();

      log.debug("Deleting batch of {} process instances", ids.size());

      for (String id : ids) {
        runtimeService.deleteProcessInstance(id, "Terminating outdated processes", false, false, true, false);
        totalDeleted++;
      }
    }
    log.info("Cleanup completed. Total process instances deleted: {}", totalDeleted);
  }
}
