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

package com.epam.digital.data.platform.bpms.engine.config.rabbitmq;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the RabbitMQ external-task notification publisher.
 *
 * <p>The whole feature is gated by {@link #enabled} (default {@code false}). Environment-specific
 * values ({@link #exchangeName}) are intentionally left unset so a misconfiguration fails fast at
 * startup rather than silently using a wrong default.
 */
@Data
@ConfigurationProperties(prefix = "bpm.rabbitmq")
public class ExternalTaskRabbitProperties {

  /** Master feature flag. When {@code false}, no Rabbit beans are created and no messages are sent. */
  private boolean enabled = false;

  /** Topic exchange name. Required when {@link #enabled} is {@code true}. */
  private String exchangeName;

  /**
   * Allow-list of external-task topic names to publish. Empty (default) means publish for every
   * topic — convenient for environments where every external task is consumed via RabbitMQ.
   */
  private List<String> observedTopics = new ArrayList<>();

  /**
   * Number of tasks fetched per page during the startup recovery phase.
   * Smaller values reduce memory usage; larger values reduce the number of DB round-trips.
   */
  private int recoveryPageSize = 100;

  /**
   * Maximum number of publish attempts for a single notification before it is dropped.
   * Applies to both the recovery phase and the normal drain phase.
   */
  private int notificationRetryAttempts = 5;

  /**
   * Initial backoff interval in milliseconds between publish retry attempts.
   */
  private long notificationRetryInitialIntervalMs = 1000L;

  /**
   * Multiplier for the backoff interval between publish retry attempts.
   */
  private double notificationRetryMultiplier = 2.0;

  /**
   * Maximum backoff interval in milliseconds between publish retry attempts.
   */
  private long notificationRetryMaxIntervalMs = 30_000L;
}
