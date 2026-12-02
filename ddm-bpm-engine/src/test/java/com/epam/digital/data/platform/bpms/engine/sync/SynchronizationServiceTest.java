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
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class SynchronizationServiceTest {

  private final SynchronizationService service = new SynchronizationService();
  private ExecutorService threadPool;

  @BeforeEach
  void setUp(TestInfo testInfo) {
    var testName = testInfo.getDisplayName();
    var counter = new AtomicInteger(0);
    threadPool = Executors.newFixedThreadPool(2,
        r -> new Thread(r, testName + "-worker-" + counter.incrementAndGet()));
  }

  @AfterEach
  void tearDown() throws InterruptedException {
    threadPool.shutdown();
    if (!threadPool.awaitTermination(5, TimeUnit.SECONDS)) {
      threadPool.shutdownNow();
    }
  }

  @Test
  void testConsistentOperations() throws ExecutionException, InterruptedException, TimeoutException {
    var list = new ArrayList<Integer>();
    var lockAcquired = new CountDownLatch(1);
    var proceedWithWork = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.execute(1, () -> {
      lockAcquired.countDown();
      try {
        if (!proceedWithWork.await(5, TimeUnit.SECONDS)) {
          throw new RuntimeException("Timeout waiting for proceedWithWork");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      list.add(1);
    }));

    if (!lockAcquired.await(5, TimeUnit.SECONDS)) {
      throw new RuntimeException("Timeout waiting for lockAcquired");
    }

    var evaluateFuture = threadPool.submit(() -> service.evaluate(1, () -> {
      list.add(2);
      return 2;
    }));

    proceedWithWork.countDown();

    getWithTimeout(future1, "first thread (execute) to finish its work after being unblocked");
    var result = getWithTimeout(evaluateFuture, "second thread (evaluate) to finish after acquiring the released lock");

    assertThat(result).isEqualTo(2);
    assertThat(list.get(0)).isEqualTo(1);
    assertThat(list.get(1)).isEqualTo(2);
  }

  @Test
  void testThrowsIfLocked() throws ExecutionException, InterruptedException, TimeoutException {
    var list = new ArrayList<Integer>();
    var latch = new CountDownLatch(1);
    var lockAcquired = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.executeOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        if (!latch.await(5, TimeUnit.SECONDS)) {
          throw new RuntimeException("Timeout waiting for latch");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      list.add(1);
    }, RuntimeException::new));

    if (!lockAcquired.await(5, TimeUnit.SECONDS)) {
      throw new RuntimeException("Timeout waiting for lockAcquired");
    }

    var future2 = threadPool.submit(
      () -> service.evaluateOrThrow(1, () -> "result", () -> new RuntimeException("error")));

    ExecutionException exception;
    try {
      exception = assertThrows(ExecutionException.class,
          () -> getWithTimeout(future2, "second thread to be immediately rejected because the first thread is holding the lock"));
    } finally {
      latch.countDown();
    }

    getWithTimeout(future1, "first thread to finish its work after being unblocked by the latch");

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
  void evaluateOrThrow_shouldThrowException_whenLockIsHeld() throws InterruptedException, ExecutionException, TimeoutException {
    var lockAcquired = new CountDownLatch(1);
    var releaseLock = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.evaluateOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        if (!releaseLock.await(5, TimeUnit.SECONDS)) {
          throw new RuntimeException("Timeout waiting for releaseLock");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      return "result1";
    }, RuntimeException::new));

    if (!lockAcquired.await(5, TimeUnit.SECONDS)) {
      throw new RuntimeException("Timeout waiting for lockAcquired");
    }

    var future2 = threadPool.submit(() -> service.evaluateOrThrow(1, () -> "result2",
      () -> new RuntimeException("locked")));

    ExecutionException exception;
    try {
      exception = assertThrows(ExecutionException.class,
          () -> getWithTimeout(future2, "second thread to be rejected with an exception because the first thread still holds the lock"));
    } finally {
      releaseLock.countDown();
    }

    getWithTimeout(future1, "first thread to finish returning its result after the lock was released");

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
        if (!releaseLock.await(5, TimeUnit.SECONDS)) {
          throw new RuntimeException("Timeout waiting for releaseLock");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
      return "result1";
    }, RuntimeException::new));

    if (!lockAcquired.await(5, TimeUnit.SECONDS)) {
      releaseLock.countDown();
      throw new RuntimeException("Timeout waiting for lockAcquired");
    }

    try {
      var result = service.evaluateOrThrow(2, () -> "result2", () -> new RuntimeException("error"));
      assertThat(result).isEqualTo("result2");
    } finally {
      releaseLock.countDown();
    }

    getWithTimeout(future1, "first thread (locked on key 1) to finish after its lock was released");
  }

  @Test
  void executeOrThrow_shouldThrowException_whenLockIsHeld() throws InterruptedException, ExecutionException, TimeoutException {
    var lockAcquired = new CountDownLatch(1);
    var releaseLock = new CountDownLatch(1);

    var future1 = threadPool.submit(() -> service.executeOrThrow(1, () -> {
      lockAcquired.countDown();
      try {
        if (!releaseLock.await(5, TimeUnit.SECONDS)) {
          throw new RuntimeException("Timeout waiting for releaseLock");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(e);
      }
    }, RuntimeException::new));

    if (!lockAcquired.await(5, TimeUnit.SECONDS)) {
      releaseLock.countDown();
      throw new RuntimeException("Timeout waiting for lockAcquired");
    }

    var future2 = threadPool.submit(() -> service.executeOrThrow(1, () -> {},
      () -> new RuntimeException("locked")));

    ExecutionException exception;
    try {
      exception = assertThrows(ExecutionException.class,
          () -> getWithTimeout(future2, "second thread to be rejected with an exception because the first thread still holds the lock"));
    } finally {
      releaseLock.countDown();
    }

    getWithTimeout(future1, "first thread to finish executing its task after the lock was released");

    assertThat(exception.getCause()).isInstanceOf(RuntimeException.class);
    assertThat(exception.getCause().getMessage()).isEqualTo("locked");
  }

  private static <T> T getWithTimeout(Future<T> future, String description)
      throws ExecutionException, InterruptedException, TimeoutException {
    try {
      return future.get(10, TimeUnit.SECONDS);
    } catch (TimeoutException e) {
      var message = new TimeoutException(
          "[" + Thread.currentThread().getName() + "] Timed out after 10s waiting for: " + description);
      message.initCause(e);
      throw message;
    }
  }
}
