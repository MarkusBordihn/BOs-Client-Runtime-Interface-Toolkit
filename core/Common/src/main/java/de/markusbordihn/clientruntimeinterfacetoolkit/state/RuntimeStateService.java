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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import java.time.Instant;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class RuntimeStateService {

  private final AtomicReference<RuntimeSnapshot> latest =
      new AtomicReference<>(RuntimeSnapshot.EMPTY);
  private final Queue<CompletableFuture<RuntimeSnapshot>> awaitingInventory =
      new ConcurrentLinkedQueue<>();
  private final AtomicLong sequence = new AtomicLong();
  private final AtomicLong lastReadAt = new AtomicLong(System.nanoTime());
  private final AtomicLong screenStableSince = new AtomicLong();
  private final AtomicLong playerStillSince = new AtomicLong();

  private static boolean playerKeptPosition(RuntimeSnapshot previous, RuntimeSnapshot published) {
    return previous.playerAvailable()
        && published.playerAvailable()
        && previous.player().position().equals(published.player().position());
  }

  public RuntimeSnapshot publish(RuntimeSnapshot snapshot) {
    RuntimeSnapshot previous = this.latest.get();
    RuntimeSnapshot published =
        snapshot.withPublication(this.sequence.incrementAndGet(), Instant.now());
    if (!previous.screen().equals(published.screen())) {
      this.screenStableSince.set(published.sequence());
    }
    if (!playerKeptPosition(previous, published)) {
      this.playerStillSince.set(published.sequence());
    }
    this.latest.set(published);
    if (published.inventory() != null || !published.playerAvailable()) {
      this.releaseAwaiting(published);
    }
    return published;
  }

  public long screenStableSince() {
    return this.screenStableSince.get();
  }

  public long playerStillSince() {
    return this.playerStillSince.get();
  }

  public RuntimeSnapshot latest() {
    this.lastReadAt.set(System.nanoTime());
    return this.latest.get();
  }

  public RuntimeSnapshot published() {
    return this.latest.get();
  }

  /**
   * A capture already running when the first inventory read arrives publishes without an
   * inventory, so a read has to outlast that snapshot instead of taking the next one.
   */
  public CompletableFuture<RuntimeSnapshot> nextWithInventory() {
    CompletableFuture<RuntimeSnapshot> awaiting = new CompletableFuture<>();
    this.awaitingInventory.add(awaiting);
    return awaiting;
  }

  public long nanosSinceLastRead() {
    return System.nanoTime() - this.lastReadAt.get();
  }

  public void stop() {
    this.releaseAwaiting(this.latest.get());
  }

  private void releaseAwaiting(RuntimeSnapshot published) {
    CompletableFuture<RuntimeSnapshot> awaiting = this.awaitingInventory.poll();
    while (awaiting != null) {
      awaiting.complete(published);
      awaiting = this.awaitingInventory.poll();
    }
  }
}
