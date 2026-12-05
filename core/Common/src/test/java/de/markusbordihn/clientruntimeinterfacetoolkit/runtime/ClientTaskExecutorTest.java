/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientTaskExecutorTest {

  private static final String TASK_NAME = "test.task";

  private final long[] nanoTime = {0L};
  private final ClientTaskExecutor clientTaskExecutor =
      new ClientTaskExecutor(() -> this.nanoTime[0]);

  private static Throwable failureOf(CompletableFuture<?> future) {
    return Assertions.assertThrows(ExecutionException.class, future::get).getCause();
  }

  @Test
  @DisplayName("A task only runs when its own affinity is drained")
  void taskRunsOnlyOnItsOwnAffinity() {
    CompletableFuture<String> future =
        this.clientTaskExecutor.submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, () -> "frame");

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertFalse(future.isDone());

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);

    Assertions.assertEquals("frame", future.getNow(null));
  }

  @Test
  @DisplayName("A held result runs the task at once but answers only on release")
  void heldResultAnswersOnlyOnRelease() {
    AtomicInteger runCount = new AtomicInteger();
    CompletableFuture<Integer> future =
        this.clientTaskExecutor.submit(
            ThreadAffinity.CLIENT_TICK, TASK_NAME, runCount::incrementAndGet);

    this.clientTaskExecutor.drainHoldingResults(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(1, runCount.get());
    Assertions.assertFalse(future.isDone());
    Assertions.assertTrue(this.clientTaskExecutor.holdsResults());

    this.clientTaskExecutor.releaseHeldResults();

    Assertions.assertEquals(1, future.getNow(null));
    Assertions.assertFalse(this.clientTaskExecutor.holdsResults());
  }

  @Test
  @DisplayName("A drain stops once the budget is spent and resumes on the next drain")
  void drainStopsOnceTheBudgetIsSpent() {
    AtomicInteger runCount = new AtomicInteger();
    for (int task = 0; task < 3; task++) {
      this.clientTaskExecutor.submit(
          ThreadAffinity.CLIENT_TICK,
          TASK_NAME,
          () -> {
            this.nanoTime[0] += ClientTaskExecutor.DRAIN_BUDGET_NANOS;
            return runCount.incrementAndGet();
          });
    }

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(1, runCount.get());

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(2, runCount.get());
  }

  @Test
  @DisplayName("A task queued past its deadline fails instead of running late")
  void overdueTaskFailsInsteadOfRunningLate() {
    AtomicInteger runCount = new AtomicInteger();
    CompletableFuture<Integer> future =
        this.clientTaskExecutor.submit(
            ThreadAffinity.RENDER_FRAME, TASK_NAME, runCount::incrementAndGet);

    this.nanoTime[0] += ClientTaskExecutor.DEFAULT_DEADLINE_NANOS;
    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);

    Assertions.assertEquals(0, runCount.get());
    Assertions.assertInstanceOf(TimeoutException.class, failureOf(future));
  }

  @Test
  @DisplayName("Expiring overdue tasks clears the queue of a thread that never drains")
  void expireOverdueClearsTheQueueOfAThreadThatNeverDrains() {
    CompletableFuture<String> future =
        this.clientTaskExecutor.submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, () -> "frame");

    this.clientTaskExecutor.expireOverdue();

    Assertions.assertFalse(future.isDone());

    this.nanoTime[0] += ClientTaskExecutor.DEFAULT_DEADLINE_NANOS;
    this.clientTaskExecutor.expireOverdue();

    Assertions.assertInstanceOf(TimeoutException.class, failureOf(future));
  }

  @Test
  @DisplayName("A full queue refuses further tasks instead of growing")
  void fullQueueRefusesFurtherTasks() {
    for (int task = 0; task < ClientTaskExecutor.QUEUE_CAPACITY; task++) {
      Assertions.assertFalse(
          this.clientTaskExecutor
              .submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, () -> "frame")
              .isDone());
    }

    Assertions.assertInstanceOf(
        RejectedExecutionException.class,
        failureOf(
            this.clientTaskExecutor.submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, () -> "")));
  }

  @Test
  @DisplayName("A failing task body fails its own future only")
  void failingTaskBodyFailsItsOwnFuture() {
    CompletableFuture<String> failing =
        this.clientTaskExecutor.submit(
            ThreadAffinity.CLIENT_TICK,
            TASK_NAME,
            () -> {
              throw new IllegalStateException("No render target.");
            });
    CompletableFuture<String> following =
        this.clientTaskExecutor.submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> "tick");

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertInstanceOf(IllegalStateException.class, failureOf(failing));
    Assertions.assertEquals("tick", following.getNow(null));
  }

  @Test
  @DisplayName("Stopping cancels every queued task of every thread")
  void stoppingCancelsEveryQueuedTask() {
    CompletableFuture<String> tick =
        this.clientTaskExecutor.submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> "tick");
    CompletableFuture<String> frame =
        this.clientTaskExecutor.submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, () -> "frame");

    this.clientTaskExecutor.cancelAll();

    Assertions.assertThrows(CancellationException.class, tick::get);
    Assertions.assertThrows(CancellationException.class, frame::get);
  }
}
