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

package com.epam.digital.data.platform.bpms.storage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Provides background executors for immediate end event cleanup.
 */
@Configuration
public class EndEventListenerConfig {

  /**
   * Creates the executor for immediate end event cleanup.
   *
   * @param poolSize maximum worker count
   * @return the cleanup executor
   */
  @Bean
  public TaskExecutor endEventListenerExecutor(
      @Value("${cleanup.bp-end-listeners.thread-pool-size:10}") int poolSize) {
    var executor = new ThreadPoolTaskExecutor();
    executor.setMaxPoolSize(poolSize);
    executor.initialize();
    return executor;
  }
}
