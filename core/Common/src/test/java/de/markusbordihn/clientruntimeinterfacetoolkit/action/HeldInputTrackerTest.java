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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HeldInputTrackerTest {

  private static final int KEY_CODE = 69;
  private static final int OTHER_KEY_CODE = 87;

  private final HeldInputTracker tracker = new HeldInputTracker();
  private final List<InputDelivery> released = new ArrayList<>();

  @Test
  @DisplayName("Starts without any held input")
  void startsEmpty() {
    Assertions.assertTrue(this.tracker.isEmpty());
    Assertions.assertEquals(Set.of(), this.tracker.heldKeys());
  }

  @Test
  @DisplayName("Releases a hold on the tick its lifetime ends")
  void releasesOnTheExpiryTick() {
    this.tracker.hold("s1", 10L, this.hold(KEY_CODE, 5));

    this.tracker.releaseExpired(14L, this.released::add);
    Assertions.assertEquals(List.of(), this.released);

    this.tracker.releaseExpired(15L, this.released::add);
    Assertions.assertEquals(List.of(this.release(KEY_CODE)), this.released);
    Assertions.assertTrue(this.tracker.isEmpty());
  }

  @Test
  @DisplayName("Reports every held key across the sessions")
  void reportsHeldKeys() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 5));
    this.tracker.hold("s2", 0L, this.hold(OTHER_KEY_CODE, 5));

    Assertions.assertEquals(
        Set.of(HeldInputKey.boundKey(KEY_CODE), HeldInputKey.boundKey(OTHER_KEY_CODE)),
        this.tracker.heldKeys());
  }

  @Test
  @DisplayName("A second hold on the same key extends the first one")
  void aSecondHoldReplacesTheFirst() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 5));
    this.tracker.hold("s1", 10L, this.hold(KEY_CODE, 5));

    this.tracker.releaseExpired(5L, this.released::add);
    Assertions.assertEquals(List.of(), this.released);

    this.tracker.releaseExpired(15L, this.released::add);
    Assertions.assertEquals(List.of(this.release(KEY_CODE)), this.released);
  }

  @Test
  @DisplayName("A forgotten hold sends no release when its lifetime ends")
  void aForgottenHoldSendsNoRelease() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 5));
    this.tracker.hold("s2", 0L, this.hold(KEY_CODE, 5));
    this.tracker.hold("s2", 0L, this.hold(OTHER_KEY_CODE, 5));

    this.tracker.forget(HeldInputKey.boundKey(KEY_CODE));
    this.tracker.releaseExpired(5L, this.released::add);

    Assertions.assertEquals(List.of(this.release(OTHER_KEY_CODE)), this.released);
    Assertions.assertTrue(this.tracker.isEmpty());
  }

  @Test
  @DisplayName("Releases only the holds of the closed session")
  void releasesOneSession() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 100));
    this.tracker.hold("s2", 0L, this.hold(OTHER_KEY_CODE, 100));

    this.tracker.releaseSession("s1", this.released::add);

    Assertions.assertEquals(List.of(this.release(KEY_CODE)), this.released);
    Assertions.assertEquals(Set.of(HeldInputKey.boundKey(OTHER_KEY_CODE)), this.tracker.heldKeys());
  }

  @Test
  @DisplayName("Releasing an unknown session changes nothing")
  void releasingAnUnknownSessionChangesNothing() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 100));

    this.tracker.releaseSession("s2", this.released::add);

    Assertions.assertEquals(List.of(), this.released);
    Assertions.assertFalse(this.tracker.isEmpty());
  }

  @Test
  @DisplayName("Releases every hold of every session at once")
  void releasesEverything() {
    this.tracker.hold("s1", 0L, this.hold(KEY_CODE, 100));
    this.tracker.hold("s2", 0L, this.hold(OTHER_KEY_CODE, 100));

    this.tracker.releaseAll(this.released::add);

    Assertions.assertEquals(
        List.of(this.release(KEY_CODE), this.release(OTHER_KEY_CODE)), this.released);
    Assertions.assertTrue(this.tracker.isEmpty());
  }

  private HeldInput hold(int keyCode, int holdTicks) {
    return new HeldInput(HeldInputKey.boundKey(keyCode), holdTicks, this.release(keyCode));
  }

  private InputDelivery release(int keyCode) {
    return new InputDelivery.BoundKey(keyCode, false);
  }
}
