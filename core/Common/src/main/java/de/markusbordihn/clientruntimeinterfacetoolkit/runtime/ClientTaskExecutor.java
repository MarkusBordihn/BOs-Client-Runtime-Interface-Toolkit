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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientTaskExecutor {

  public static final int QUEUE_CAPACITY = 64;
  public static final long DRAIN_BUDGET_NANOS = TimeUnit.MILLISECONDS.toNanos(4L);
  public static final long DEFAULT_DEADLINE_NANOS = TimeUnit.SECONDS.toNanos(2L);

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final Map<ThreadAffinity, BlockingQueue<PendingTask<?>>> queues =
      new EnumMap<>(ThreadAffinity.class);
  private final Queue<Runnable> heldResults = new ConcurrentLinkedQueue<>();
  private final LongAdder rejected = new LongAdder();
  private final LongAdder timeouts = new LongAdder();
  private final LongSupplier nanoTimeSource;

  public ClientTaskExecutor() {
    this(System::nanoTime);
  }

  public ClientTaskExecutor(LongSupplier nanoTimeSource) {
    this.nanoTimeSource = nanoTimeSource;
    for (ThreadAffinity affinity : ThreadAffinity.values()) {
      this.queues.put(affinity, new ArrayBlockingQueue<>(QUEUE_CAPACITY));
    }
  }

  public <T> CompletableFuture<T> submit(ThreadAffinity affinity, String name, Callable<T> body) {
    return this.submit(affinity, name, DEFAULT_DEADLINE_NANOS, body);
  }

  public <T> CompletableFuture<T> submit(
      ThreadAffinity affinity, String name, long deadlineNanos, Callable<T> body) {
    CompletableFuture<T> future = new CompletableFuture<>();
    PendingTask<T> task =
        new PendingTask<>(name, this.nanoTimeSource.getAsLong() + deadlineNanos, body, future);

    if (!this.queues.get(affinity).offer(task)) {
      this.rejected.increment();
      future.completeExceptionally(
          new RejectedExecutionException(
              "Task queue " + affinity + " is full at " + QUEUE_CAPACITY + " tasks."));
    }

    return future;
  }

  public void drain(ThreadAffinity affinity) {
    this.drain(affinity, Runnable::run);
  }

  public void drainHoldingResults(ThreadAffinity affinity) {
    this.drain(affinity, this.heldResults::add);
  }

  public boolean holdsResults() {
    return !this.heldResults.isEmpty();
  }

  public void releaseHeldResults() {
    Runnable result;
    while ((result = this.heldResults.poll()) != null) {
      result.run();
    }
  }

  private void drain(ThreadAffinity affinity, Consumer<Runnable> resultDelivery) {
    BlockingQueue<PendingTask<?>> queue = this.queues.get(affinity);
    if (queue.isEmpty()) {
      return;
    }

    long drainUntilNanos = this.nanoTimeSource.getAsLong() + DRAIN_BUDGET_NANOS;
    PendingTask<?> task;
    while ((task = queue.poll()) != null) {
      if (!this.expire(task, this.nanoTimeSource.getAsLong())) {
        resultDelivery.accept(task.run());
      }
      if (this.nanoTimeSource.getAsLong() >= drainUntilNanos) {
        return;
      }
    }
  }

  public void expireOverdue() {
    long nowNanos = this.nanoTimeSource.getAsLong();
    this.queues.values().forEach(queue -> queue.removeIf(task -> this.expire(task, nowNanos)));
  }

  public int queueDepth(ThreadAffinity affinity) {
    return this.queues.get(affinity).size();
  }

  public long rejectedCount() {
    return this.rejected.sum();
  }

  public long timeoutCount() {
    return this.timeouts.sum();
  }

  private boolean expire(PendingTask<?> task, long nowNanos) {
    if (!task.expire(nowNanos)) {
      return false;
    }

    this.timeouts.increment();
    return true;
  }

  public void cancelAll() {
    this.releaseHeldResults();
    List<PendingTask<?>> pending = new ArrayList<>();
    this.queues.values().forEach(queue -> queue.drainTo(pending));
    pending.forEach(
        task -> task.future.completeExceptionally(new CancellationException("Toolkit stopped.")));
  }

  private record PendingTask<T>(
      String name, long deadlineNanos, Callable<T> body, CompletableFuture<T> future) {

    private boolean expire(long nowNanos) {
      if (nowNanos < this.deadlineNanos) {
        return false;
      }

      this.future.completeExceptionally(
          new TimeoutException("Task " + this.name + " expired before it ran."));
      return true;
    }

    private Runnable run() {
      try {
        T result = this.body.call();
        return () -> this.future.complete(result);
      } catch (Throwable throwable) {
        log.error("Client task {} failed.", this.name, throwable);
        return () -> this.future.completeExceptionally(throwable);
      }
    }
  }
}
