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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorGlide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CursorGlideTrackerTest {

  private static final String SESSION_ID = "session-1";
  private static final CursorSnapshot FROM = new CursorSnapshot(0.0d, 0.0d, CoordinateSpace.GUI);
  private static final CursorSnapshot TO = new CursorSnapshot(40.0d, 20.0d, CoordinateSpace.GUI);
  private static final InputDelivery.ScreenMouseButton PRESS =
      new InputDelivery.ScreenMouseButton(40.0d, 20.0d, 0, true);

  private final VirtualCursor virtualCursor = new VirtualCursor();
  private final CursorGlideTracker tracker = new CursorGlideTracker(this.virtualCursor);
  private final List<InputDelivery> deliveries = new ArrayList<>();

  private static CursorGlide glide(int durationTicks, List<InputDelivery> arrivalDeliveries) {
    return new CursorGlide(TO, new CursorMotion(durationTicks, Easing.LINEAR), arrivalDeliveries);
  }

  @Test
  @DisplayName("Moves one step per tick and lands exactly on the target")
  void movesOneStepPerTick() {
    this.tracker.schedule(SESSION_ID, FROM, glide(4, List.of()), this.deliveries::add);

    Assertions.assertEquals(
        List.of(new InputDelivery.ScreenMouseMove(10.0d, 5.0d)), this.deliveries);

    for (int tick = 0; tick < 5; tick++) {
      this.tracker.advance(this.deliveries::add);
    }

    Assertions.assertEquals(4, this.deliveries.size());
    Assertions.assertEquals(
        new InputDelivery.ScreenMouseMove(40.0d, 20.0d), this.deliveries.get(3));
    Assertions.assertEquals(TO, this.virtualCursor.position());
  }

  @Test
  @DisplayName("Bends a natural glide away from the line and still lands on the target")
  void bendsANaturalGlide() {
    CursorMotion motion = new CursorMotion(4, Easing.LINEAR, CursorPath.NATURAL, true);
    this.tracker.schedule(
        SESSION_ID, FROM, new CursorGlide(TO, motion, List.of()), this.deliveries::add);

    for (int tick = 0; tick < 4; tick++) {
      this.tracker.advance(this.deliveries::add);
    }

    Assertions.assertNotEquals(
        new InputDelivery.ScreenMouseMove(20.0d, 10.0d), this.deliveries.get(1));
    Assertions.assertEquals(
        new InputDelivery.ScreenMouseMove(40.0d, 20.0d), this.deliveries.get(3));
    Assertions.assertEquals(TO, this.virtualCursor.position());
  }

  @Test
  @DisplayName("Delivers the arrival input only in the last step")
  void deliversTheArrivalInputOnArrival() {
    this.tracker.schedule(SESSION_ID, FROM, glide(2, List.of(PRESS)), this.deliveries::add);

    Assertions.assertFalse(this.deliveries.contains(PRESS));

    this.tracker.advance(this.deliveries::add);

    Assertions.assertEquals(PRESS, this.deliveries.get(this.deliveries.size() - 1));
  }

  @Test
  @DisplayName("Drags while a screen button is held")
  void dragsWhileAButtonIsHeld() {
    this.virtualCursor.trackScreenButton(new InputDelivery.ScreenMouseButton(0.0d, 0.0d, 0, true));

    this.tracker.schedule(SESSION_ID, FROM, glide(2, List.of()), this.deliveries::add);

    Assertions.assertEquals(
        new InputDelivery.ScreenMouseDrag(20.0d, 10.0d, 0, 20.0d, 10.0d), this.deliveries.get(1));
  }

  @Test
  @DisplayName("Finishing jumps to the target and delivers the arrival input at once")
  void finishingJumpsToTheTarget() {
    this.tracker.schedule(SESSION_ID, FROM, glide(10, List.of(PRESS)), this.deliveries::add);
    this.tracker.finish(this.deliveries::add);
    this.tracker.advance(this.deliveries::add);

    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(4.0d, 2.0d),
            new InputDelivery.ScreenMouseMove(40.0d, 20.0d),
            PRESS),
        this.deliveries);
  }

  @Test
  @DisplayName("Cancelling another session keeps the glide, cancelling its own drops it")
  void cancelsOnlyItsOwnSession() {
    this.tracker.schedule(SESSION_ID, FROM, glide(4, List.of()), this.deliveries::add);

    this.tracker.cancelSession("session-2");
    this.tracker.advance(this.deliveries::add);
    this.tracker.cancelSession(SESSION_ID);
    this.tracker.advance(this.deliveries::add);

    Assertions.assertEquals(2, this.deliveries.size());
  }
}
