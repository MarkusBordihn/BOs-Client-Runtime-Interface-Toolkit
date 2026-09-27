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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraTurnSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraTurnTrackerTest {

  private static final double TOLERANCE = 1.0e-9d;

  private final CameraTurnTracker tracker = new CameraTurnTracker();
  private final List<InputDelivery.TurnPlayer> delivered = new ArrayList<>();

  private void deliver(InputDelivery delivery) {
    this.delivered.add(Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, delivery));
  }

  private double totalYawTurnUnits() {
    return this.delivered.stream().mapToDouble(InputDelivery.TurnPlayer::yawTurnUnits).sum();
  }

  @Test
  @DisplayName("Ten steps sum up to the full turn without drift")
  void tenStepsSumUpToTheFullTurn() {
    this.tracker.schedule("s1", new CameraTurnSchedule(10, 90.0d, -30.0d), this::deliver);
    for (int i = 1; i < 10; i++) {
      this.tracker.advance(this::deliver);
    }

    Assertions.assertEquals(10, this.delivered.size());
    Assertions.assertEquals(90.0d, this.totalYawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        -30.0d,
        this.delivered.stream().mapToDouble(InputDelivery.TurnPlayer::pitchTurnUnits).sum(),
        TOLERANCE);
    Assertions.assertEquals(9.0d, this.delivered.get(0).yawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A finished turn stops delivering")
  void aFinishedTurnStopsDelivering() {
    this.tracker.schedule("s1", new CameraTurnSchedule(3, 30.0d, 0.0d), this::deliver);
    for (int i = 0; i < 5; i++) {
      this.tracker.advance(this::deliver);
    }

    Assertions.assertEquals(3, this.delivered.size());
  }

  @Test
  @DisplayName("A turn of a single tick is delivered at once and not tracked")
  void aSingleTickTurnIsDeliveredAtOnce() {
    this.tracker.schedule("s1", new CameraTurnSchedule(1, 45.0d, 0.0d), this::deliver);
    this.tracker.advance(this::deliver);

    Assertions.assertEquals(1, this.delivered.size());
    Assertions.assertEquals(45.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A second turn of the same session replaces the first")
  void aSecondTurnOfTheSameSessionReplacesTheFirst() {
    this.tracker.schedule("s1", new CameraTurnSchedule(4, 40.0d, 0.0d), this::deliver);
    this.tracker.schedule("s1", new CameraTurnSchedule(2, 10.0d, 0.0d), this::deliver);
    this.tracker.advance(this::deliver);
    this.tracker.advance(this::deliver);

    Assertions.assertEquals(3, this.delivered.size());
    Assertions.assertEquals(20.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A closed session drops its remaining steps")
  void aClosedSessionDropsItsRemainingSteps() {
    this.tracker.schedule("s1", new CameraTurnSchedule(4, 40.0d, 0.0d), this::deliver);
    this.tracker.cancelSession("s1");
    this.tracker.advance(this::deliver);

    Assertions.assertEquals(1, this.delivered.size());
  }

  @Test
  @DisplayName("Turns of several sessions advance side by side")
  void turnsOfSeveralSessionsAdvanceSideBySide() {
    this.tracker.schedule("s1", new CameraTurnSchedule(2, 10.0d, 0.0d), this::deliver);
    this.tracker.schedule("s2", new CameraTurnSchedule(2, 20.0d, 0.0d), this::deliver);
    this.tracker.advance(this::deliver);

    Assertions.assertEquals(4, this.delivered.size());
    Assertions.assertEquals(30.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Cancelling all turns stops every session")
  void cancellingAllTurnsStopsEverySession() {
    this.tracker.schedule("s1", new CameraTurnSchedule(4, 40.0d, 0.0d), this::deliver);
    this.tracker.schedule("s2", new CameraTurnSchedule(4, 40.0d, 0.0d), this::deliver);
    this.tracker.cancelAll();
    this.tracker.advance(this::deliver);

    Assertions.assertEquals(2, this.delivered.size());
  }
}
