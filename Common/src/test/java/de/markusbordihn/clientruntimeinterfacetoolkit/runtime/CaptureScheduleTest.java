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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CaptureScheduleTest {

  private static final int TICKS = 20 * CaptureSchedule.IDLE_INTERVAL_TICKS;
  private static final long LONG_AGO = CaptureSchedule.DEMAND_GRACE_NANOS * 10L;
  private static final long JUST_NOW = 0L;

  private final CaptureSchedule schedule = new CaptureSchedule();

  private int captures(int ticks, int connectedSessions, long nanosSinceLastRead) {
    int captures = 0;
    for (int tick = 0; tick < ticks; tick++) {
      if (this.schedule.captureDue(connectedSessions, nanosSinceLastRead)) {
        captures++;
      }
    }

    return captures;
  }

  @Test
  @DisplayName("A connected session captures on every tick")
  void connectedSessionCapturesEveryTick() {
    Assertions.assertEquals(TICKS, this.captures(TICKS, 1, LONG_AGO));
  }

  @Test
  @DisplayName("A read without a session keeps the capture at full rate during the grace period")
  void recentReadCapturesEveryTick() {
    Assertions.assertEquals(TICKS, this.captures(TICKS, 0, JUST_NOW));
  }

  @Test
  @DisplayName("Without a session and without a read the capture slows down to the idle interval")
  void idleCapturesOnlyEveryIdleInterval() {
    Assertions.assertEquals(
        TICKS / CaptureSchedule.IDLE_INTERVAL_TICKS, this.captures(TICKS, 0, LONG_AGO));
  }

  @Test
  @DisplayName("A connecting session captures again on the very next tick")
  void connectingSessionCapturesOnTheNextTick() {
    this.captures(CaptureSchedule.IDLE_INTERVAL_TICKS - 1, 0, LONG_AGO);

    Assertions.assertTrue(this.schedule.captureDue(1, LONG_AGO));
  }

  @Test
  @DisplayName("A read captures again on the very next tick")
  void readCapturesOnTheNextTick() {
    this.captures(CaptureSchedule.IDLE_INTERVAL_TICKS - 1, 0, LONG_AGO);

    Assertions.assertTrue(this.schedule.captureDue(0, JUST_NOW));
  }

  @Test
  @DisplayName("A disconnect slows the capture down again without an extra idle capture")
  void disconnectReturnsToTheIdleInterval() {
    this.captures(TICKS, 1, LONG_AGO);

    Assertions.assertEquals(
        TICKS / CaptureSchedule.IDLE_INTERVAL_TICKS, this.captures(TICKS, 0, LONG_AGO));
  }

  @Test
  @DisplayName("Nobody asking for the inventory leaves it out of the capture")
  void idleScheduleDoesNotDemandTheInventory() {
    Assertions.assertFalse(this.schedule.inventoryDemanded(Set.of(), Set.of()));
  }

  @Test
  @DisplayName("A read of the inventory demands it from then on")
  void readOfTheInventoryDemandsIt() {
    this.schedule.markInventoryRead();

    Assertions.assertTrue(this.schedule.inventoryDemanded(Set.of(), Set.of()));
  }

  @Test
  @DisplayName("A subscribed or awaited inventory event demands the inventory")
  void subscribedOrAwaitedInventoryEventDemandsIt() {
    Assertions.assertTrue(
        this.schedule.inventoryDemanded(Set.of(EventName.INVENTORY_CHANGED), Set.of()));
    Assertions.assertTrue(
        this.schedule.inventoryDemanded(Set.of(), Set.of(EventName.INVENTORY_CHANGED)));
  }

  @Test
  @DisplayName("An event of another family does not demand the inventory")
  void anotherEventDoesNotDemandTheInventory() {
    Assertions.assertFalse(
        this.schedule.inventoryDemanded(
            Set.of(EventName.HOTBAR_CHANGED), Set.of(EventName.WORLD_CHANGED)));
  }
}
