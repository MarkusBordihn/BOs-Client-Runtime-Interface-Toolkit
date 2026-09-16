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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CaptureSchedule {

  public static final int IDLE_INTERVAL_TICKS = 20;
  public static final long DEMAND_GRACE_NANOS = TimeUnit.SECONDS.toNanos(5L);

  private final AtomicBoolean inventoryRead = new AtomicBoolean();

  private int skippedTicks;

  public boolean captureDue(int connectedSessions, long nanosSinceLastRead) {
    if (connectedSessions > 0 || nanosSinceLastRead < DEMAND_GRACE_NANOS) {
      this.skippedTicks = 0;
      return true;
    }

    if (this.skippedTicks + 1 >= IDLE_INTERVAL_TICKS) {
      this.skippedTicks = 0;
      return true;
    }

    this.skippedTicks++;
    return false;
  }

  public void markInventoryRead() {
    this.inventoryRead.set(true);
  }

  public boolean inventoryDemanded(Set<EventName> selectedEvents, Set<EventName> awaitedEvents) {
    return this.inventoryRead.get()
        || selectedEvents.contains(EventName.INVENTORY_CHANGED)
        || awaitedEvents.contains(EventName.INVENTORY_CHANGED);
  }
}
