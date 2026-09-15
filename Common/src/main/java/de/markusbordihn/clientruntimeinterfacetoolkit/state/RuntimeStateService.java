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
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class RuntimeStateService {

  private final AtomicReference<RuntimeSnapshot> latest =
      new AtomicReference<>(RuntimeSnapshot.EMPTY);
  private final AtomicLong sequence = new AtomicLong();
  private final AtomicLong lastReadAt = new AtomicLong(System.nanoTime());

  public RuntimeSnapshot publish(RuntimeSnapshot snapshot) {
    RuntimeSnapshot published =
        snapshot.withPublication(this.sequence.incrementAndGet(), Instant.now());
    this.latest.set(published);
    return published;
  }

  public RuntimeSnapshot latest() {
    this.lastReadAt.set(System.nanoTime());
    return this.latest.get();
  }

  public RuntimeSnapshot published() {
    return this.latest.get();
  }

  public long nanosSinceLastRead() {
    return System.nanoTime() - this.lastReadAt.get();
  }
}
