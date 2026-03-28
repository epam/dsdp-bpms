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

package com.epam.digital.data.platform.bpms.engine.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SynchronizationServiceTest {

  private final SynchronizationService service = new SynchronizationService();
  private final ExecutorService threadPool = Executors.newFixedThreadPool(2);

  @Test
  void testConsistentOperations() throws ExecutionException, InterruptedException {
    var list = new ArrayList<Integer>();
    var latch = new CountDownLatch(1);
    var phaser = new Phaser(2);

    threadPool.execute(() -> {
      phaser.arriveAndAwaitAdvance();
      service.execute(1, () -> {
        list.add(1);
        latch.countDown();
      });
    });

    phaser.arriveAndAwaitAdvance();

    var result = threadPool.submit(() -> service.evaluate(1, () -> {
      try {
        latch.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      list.add(2);
      return 2;
    })).get();

    assertThat(result).isEqualTo(2);
    assertThat(list.get(0)).isEqualTo(1);
    assertThat(list.get(1)).isEqualTo(2);
  }

  @Test
  void testThrowsIfLocked() throws ExecutionException, InterruptedException {
    var list = new ArrayList<Integer>();
    var latch = new CountDownLatch(1);
    var lockAcquired = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.executeOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        latch.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      list.add(1);
    }, RuntimeException::new));

    lockAcquired.await();

    var future2 = threadPool.submit(
      () -> service.evaluateOrThrow(1, () -> "result", () -> new RuntimeException("error")));

    var exception = assertThrows(ExecutionException.class, future2::get);

    latch.countDown();
    future1.get();

    assertThat(exception.getCause()).isInstanceOf(RuntimeException.class);
    assertThat(exception.getCause().getMessage()).isEqualTo("error");
    assertThat(list).hasSize(1).contains(1);
  }

  @Test
  void evaluateOrThrow_shouldReturnResult_whenLockIsAvailable() {
    var result = service.evaluateOrThrow(1, () -> "success", () -> new RuntimeException("error"));

    assertThat(result).isEqualTo("success");
  }

  @Test
  void evaluateOrThrow_shouldThrowException_whenLockIsHeld() throws InterruptedException, ExecutionException {
    var lockAcquired = new CountDownLatch(1);
    var releaseLock = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.evaluateOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        releaseLock.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      return "result1";
    }, RuntimeException::new));

    lockAcquired.await();

    var future2 = threadPool.submit(() -> service.evaluateOrThrow(1, () -> "result2",
      () -> new RuntimeException("locked")));

    var exception = assertThrows(ExecutionException.class, future2::get);

    releaseLock.countDown();
    future1.get();

    assertThat(exception.getCause()).isInstanceOf(RuntimeException.class);
    assertThat(exception.getCause().getMessage()).isEqualTo("locked");
  }

  @Test
  void evaluateOrThrow_shouldReleaseLock_afterSuccessfulExecution() {
    service.evaluateOrThrow(1, () -> "first", () -> new RuntimeException("error"));

    var result = service.evaluateOrThrow(1, () -> "second", () -> new RuntimeException("error"));

    assertThat(result).isEqualTo("second");
  }

  @Test
  void evaluateOrThrow_shouldReleaseLock_whenExceptionOccurs() {
    assertThrows(RuntimeException.class, () -> service.evaluateOrThrow(1, () -> {
      throw new RuntimeException("test exception");
    }, () -> new RuntimeException("lock error")));

    var result = service.evaluateOrThrow(1, () -> "result", () -> new RuntimeException("should not throw"));

    assertThat(result).isEqualTo("result");
  }

  @Test
  void evaluateOrThrow_shouldWorkWithDifferentKeys() throws Throwable {
    var lockAcquired = new CountDownLatch(1);
    var releaseLock = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.evaluateOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        releaseLock.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      return "result1";
    }, RuntimeException::new));

    lockAcquired.await();

    var result = service.evaluateOrThrow(2, () -> "result2", () -> new RuntimeException("error"));

    assertThat(result).isEqualTo("result2");

    releaseLock.countDown();
    future1.get();
  }

  @Test
  void executeOrThrow_shouldThrowException_whenLockIsHeld() throws InterruptedException {
    var lockAcquired = new CountDownLatch(1);
    var releaseLock = new CountDownLatch(1);

    threadPool.submit(() -> service.executeOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        releaseLock.await();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
    }, RuntimeException::new));

    lockAcquired.await();

    var future2 = threadPool.submit(() -> service.executeOrThrow(1, () -> {},
      () -> new RuntimeException("locked")));

    var exception = assertThrows(ExecutionException.class, future2::get);

    releaseLock.countDown();

    assertThat(exception.getCause()).isInstanceOf(RuntimeException.class);
    assertThat(exception.getCause().getMessage()).isEqualTo("locked");
  }
}
