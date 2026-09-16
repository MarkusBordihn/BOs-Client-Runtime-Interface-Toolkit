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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoalescerTest {

  private final Coalescer coalescer = new Coalescer();

  @Test
  @DisplayName("A coalescable event is dropped until the sequence gap is reached")
  void coalescableEventIsDroppedUntilGapIsReached() {
    Assertions.assertTrue(this.coalescer.accept(this.movement(10L)));
    Assertions.assertFalse(this.coalescer.accept(this.movement(11L)));
    Assertions.assertFalse(
        this.coalescer.accept(this.movement(10L + Coalescer.MINIMUM_SEQUENCE_GAP - 1)));
    Assertions.assertTrue(
        this.coalescer.accept(this.movement(10L + Coalescer.MINIMUM_SEQUENCE_GAP)));
  }

  @Test
  @DisplayName("An event that is not coalescable always passes")
  void nonCoalescableEventAlwaysPasses() {
    Assertions.assertTrue(this.coalescer.accept(EventFixtures.screenChanged(10L)));
    Assertions.assertTrue(this.coalescer.accept(EventFixtures.screenChanged(11L)));
  }

  @Test
  @DisplayName("Every event name keeps its own sequence gap")
  void everyEventNameKeepsItsOwnGap() {
    Assertions.assertTrue(this.coalescer.accept(this.movement(10L)));
    Assertions.assertTrue(
        this.coalescer.accept(EventFixtures.coalescable(EventName.HOTBAR_CHANGED, 11L)));
    Assertions.assertFalse(this.coalescer.accept(this.movement(11L)));
  }

  @Test
  @DisplayName("Two names of one family do not share a sequence gap")
  void twoNamesOfOneFamilyDoNotShareAGap() {
    Assertions.assertTrue(
        this.coalescer.accept(EventFixtures.coalescable(EventName.WORLD_CHANGED, 10L)));
    Assertions.assertTrue(
        this.coalescer.accept(EventFixtures.coalescable(EventName.WORLD_TIME_CHANGED, 11L)));
    Assertions.assertFalse(
        this.coalescer.accept(EventFixtures.coalescable(EventName.WORLD_CHANGED, 11L)));
  }

  @Test
  @DisplayName("A resubscribe forgets the last accepted sequence")
  void resetForgetsLastAcceptedSequence() {
    Assertions.assertTrue(this.coalescer.accept(this.movement(10L)));
    this.coalescer.reset();

    Assertions.assertTrue(this.coalescer.accept(this.movement(11L)));
  }

  private ToolkitEvent movement(long sequence) {
    return EventFixtures.coalescable(EventName.PLAYER_MOVEMENT_CHANGED, sequence);
  }
}
