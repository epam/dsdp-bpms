/*
 * Copyright 2024-2025 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.epam.digital.data.platform.bpm.observation.tracing.exporter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import lombok.SneakyThrows;

@Component
@Primary
public class TestSpanExporter implements SpanExporter {

  private final ConcurrentLinkedQueue<SpanData> reportedSpans;
  private final List<SpanData> allSpans;
  private final ReentrantReadWriteLock lock;

  public TestSpanExporter() {
    this.reportedSpans = new ConcurrentLinkedQueue<>();
    this.allSpans = new LinkedList<>();
    this.lock = new ReentrantReadWriteLock();
  }

  public List<SpanData> getAllSpans() {
    this.lock.readLock().lock();
    try {
      return new ArrayList<>(allSpans);
    } finally {
      this.lock.readLock().unlock();
    }
  }

  public void clearSpans() {
    this.lock.writeLock().lock();
    try {
      allSpans.clear();
    } finally {
      this.lock.writeLock().unlock();
    }
  }

  @Override
  @SneakyThrows
  public CompletableResultCode export(@NonNull Collection<SpanData> spans) {
    this.reportedSpans.addAll(spans);
    return CompletableResultCode.ofSuccess();
  }

  @Override
  public CompletableResultCode flush() {
    this.lock.writeLock().lock();
    try {
      while (!this.reportedSpans.isEmpty()) {
        this.allSpans.add(this.reportedSpans.poll());
      }
    } finally {
      this.lock.writeLock().unlock();
    }
    return CompletableResultCode.ofSuccess();
  }

  @Override
  public CompletableResultCode shutdown() {
    return CompletableResultCode.ofSuccess();
  }
}
