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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraTurnTrackerTest {

  private static final double TOLERANCE = 1.0e-9d;

  private final CameraTurnTracker tracker = new CameraTurnTracker();
  private final List<InputDelivery.TurnPlayer> delivered = new ArrayList<>();

  private static CameraTurnSchedule linearTurn(int ticks, double yawTurnUnits) {
    return new CameraTurnSchedule(
        ticks, yawTurnUnits, 0.0d, 0.0d, Easing.LINEAR, TurnPath.STRAIGHT);
  }

  private void deliver(InputDelivery delivery) {
    this.delivered.add(Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, delivery));
  }

  private double totalYawTurnUnits() {
    return this.delivered.stream().mapToDouble(InputDelivery.TurnPlayer::yawTurnUnits).sum();
  }

  private void advance(int ticks) {
    for (int i = 0; i < ticks; i++) {
      this.tracker.advance(this::deliver);
    }
  }

  @Test
  @DisplayName("Ten ticks sum up to the full turn without drift")
  void tenTicksSumUpToTheFullTurn() {
    this.tracker.schedule(
        "s1",
        new CameraTurnSchedule(10, 90.0d, -30.0d, 0.0d, Easing.EASE_IN_OUT, TurnPath.STRAIGHT));
    this.advance(10);

    Assertions.assertEquals(10, this.delivered.size());
    Assertions.assertEquals(90.0d, this.totalYawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        -30.0d,
        this.delivered.stream().mapToDouble(InputDelivery.TurnPlayer::pitchTurnUnits).sum(),
        TOLERANCE);
  }

  @Test
  @DisplayName("Scheduling alone turns nothing before the first frame or tick")
  void schedulingAloneTurnsNothing() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));

    Assertions.assertEquals(List.of(), this.delivered);
  }

  @Test
  @DisplayName("Frames between two ticks move the turn by the elapsed share")
  void framesMoveTheTurnByTheElapsedShare() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));
    this.tracker.frame(0.5f, this::deliver);
    this.advance(1);
    this.tracker.frame(0.5f, this::deliver);

    Assertions.assertEquals(3, this.delivered.size());
    Assertions.assertEquals(5.0d, this.delivered.get(0).yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(15.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A frame never turns back behind the tick that ran before it")
  void aFrameNeverTurnsBack() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));
    this.tracker.frame(0.75f, this::deliver);
    this.tracker.frame(0.25f, this::deliver);

    Assertions.assertEquals(1, this.delivered.size());
    Assertions.assertEquals(7.5d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Easing starts slower than a linear turn")
  void easingStartsSlower() {
    this.tracker.schedule(
        "s1", new CameraTurnSchedule(4, 40.0d, 0.0d, 0.0d, Easing.EASE_IN_OUT, TurnPath.STRAIGHT));
    this.advance(1);

    Assertions.assertTrue(this.totalYawTurnUnits() < 10.0d);
  }

  @Test
  @DisplayName("A finished turn stops delivering")
  void aFinishedTurnStopsDelivering() {
    this.tracker.schedule("s1", linearTurn(3, 30.0d));
    this.advance(5);

    Assertions.assertEquals(3, this.delivered.size());
  }

  @Test
  @DisplayName("A second turn of the same session replaces the first")
  void aSecondTurnOfTheSameSessionReplacesTheFirst() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));
    this.advance(1);
    this.tracker.schedule("s1", linearTurn(2, 10.0d));
    this.advance(2);

    Assertions.assertEquals(3, this.delivered.size());
    Assertions.assertEquals(20.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A closed session drops its remaining steps")
  void aClosedSessionDropsItsRemainingSteps() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));
    this.advance(1);
    this.tracker.cancelSession("s1");
    this.advance(1);

    Assertions.assertEquals(1, this.delivered.size());
  }

  @Test
  @DisplayName("Turns of several sessions advance side by side")
  void turnsOfSeveralSessionsAdvanceSideBySide() {
    this.tracker.schedule("s1", linearTurn(2, 10.0d));
    this.tracker.schedule("s2", linearTurn(2, 20.0d));
    this.advance(2);

    Assertions.assertEquals(4, this.delivered.size());
    Assertions.assertEquals(30.0d, this.totalYawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Cancelling all turns stops every session")
  void cancellingAllTurnsStopsEverySession() {
    this.tracker.schedule("s1", linearTurn(4, 40.0d));
    this.tracker.schedule("s2", linearTurn(4, 40.0d));
    this.tracker.cancelAll();
    this.advance(1);

    Assertions.assertEquals(List.of(), this.delivered);
  }
}
