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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class EventRecorder implements AutoCloseable {

  private static final String MODE_ALL = "all";

  private final BlockingQueue<RuntimeEvent> received = new LinkedBlockingQueue<>();
  private final Consumer<RuntimeEvent> listener = this.received::add;
  private final GameClient client;
  private final Duration defaultTimeout;

  EventRecorder(GameClient client, Duration defaultTimeout) {
    this.client = client;
    this.defaultTimeout = defaultTimeout;
    this.client.onEvent(this.listener);
  }

  public RuntimeEvent await(String name) {
    return this.await(name, this.defaultTimeout);
  }

  public RuntimeEvent await(String name, Duration timeout) {
    return this.poll(name, timeout)
        .orElseThrow(
            () ->
                new ConditionNotMetException(
                    MODE_ALL, List.of(Until.eventReceived(name)), timeout, JsonValue.EMPTY));
  }

  public Optional<RuntimeEvent> poll(String name, Duration timeout) {
    return this.poll(event -> event.name().equals(name), timeout);
  }

  public Optional<RuntimeEvent> poll(Predicate<RuntimeEvent> matches, Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    long remaining = timeout.toNanos();
    while (remaining > 0L) {
      RuntimeEvent event = this.take(remaining);
      if (event == null) {
        return Optional.empty();
      }

      if (matches.test(event)) {
        return Optional.of(event);
      }

      remaining = deadline - System.nanoTime();
    }

    return Optional.empty();
  }

  public List<RuntimeEvent> recorded() {
    return List.copyOf(this.received);
  }

  public void clear() {
    this.received.clear();
  }

  @Override
  public void close() {
    this.client.removeEventListener(this.listener);
    this.received.clear();
  }

  private RuntimeEvent take(long remainingNanos) {
    try {
      return this.received.poll(remainingNanos, TimeUnit.NANOSECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for an event.", e);
    }
  }
}
