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

package de.markusbordihn.clientruntimeinterfacetoolkit.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraTurnSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnOffset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraTurnCurveTest {

  private static final double TOLERANCE = 1.0e-9d;
  private static final int SAMPLES = 200;

  private static CameraTurnSchedule naturalTurn(
      double yawDegrees, double pitchDegrees, double startPitchDegrees) {
    return new CameraTurnSchedule(
        40,
        CameraTurn.turnUnitsForDegrees(yawDegrees),
        CameraTurn.turnUnitsForDegrees(pitchDegrees),
        startPitchDegrees,
        Easing.EASE_IN_OUT,
        TurnPath.NATURAL);
  }

  private static double degreesOf(double turnUnits) {
    return turnUnits * CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT;
  }

  private static double progressOf(int sample) {
    return (double) sample / SAMPLES;
  }

  @Test
  @DisplayName("A straight linear turn moves in proportion to the elapsed time")
  void aStraightLinearTurnIsProportional() {
    CameraTurnSchedule schedule =
        new CameraTurnSchedule(10, 100.0d, 50.0d, 0.0d, Easing.LINEAR, TurnPath.STRAIGHT);

    TurnOffset offset = CameraTurnCurve.offsetAt(schedule, 0.3d);

    Assertions.assertEquals(30.0d, offset.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(15.0d, offset.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A natural turn starts at zero and lands exactly on the target")
  void aNaturalTurnLandsExactly() {
    CameraTurnSchedule schedule = naturalTurn(90.0d, -20.0d, 0.0d);

    TurnOffset start = CameraTurnCurve.offsetAt(schedule, 0.0d);
    TurnOffset end = CameraTurnCurve.offsetAt(schedule, 1.0d);

    Assertions.assertEquals(0.0d, start.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(0.0d, start.pitchTurnUnits(), TOLERANCE);
    Assertions.assertEquals(schedule.totalYawTurnUnits(), end.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(schedule.totalPitchTurnUnits(), end.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("A natural turn runs a little past its target and no further than the limit")
  void aNaturalTurnOvershootsWithinTheLimit() {
    CameraTurnSchedule schedule = naturalTurn(90.0d, 0.0d, 0.0d);
    double limit =
        90.0d + CameraTurnCurve.MAX_OVERSHOOT_DEGREES + 2.0d * CameraTurnCurve.TREMOR_DEGREES;

    double furthest = 0.0d;
    for (int i = 0; i <= SAMPLES; i++) {
      furthest =
          Math.max(furthest, degreesOf(CameraTurnCurve.offsetAt(schedule, progressOf(i)).yawTurnUnits()));
    }

    Assertions.assertTrue(furthest > 90.0d);
    Assertions.assertTrue(furthest <= limit);
  }

  @Test
  @DisplayName("A natural turn replays the same curve for the same turn")
  void aNaturalTurnIsRepeatable() {
    Assertions.assertEquals(
        CameraTurnCurve.offsetAt(naturalTurn(45.0d, 10.0d, 0.0d), 0.4d),
        CameraTurnCurve.offsetAt(naturalTurn(45.0d, 10.0d, 0.0d), 0.4d));
  }

  @Test
  @DisplayName("A natural turn never leaves the pitch range the game clamps to")
  void aNaturalTurnStaysInsideThePitchRange() {
    CameraTurnSchedule schedule = naturalTurn(10.0d, 89.0d, 0.0d);

    for (int i = 0; i <= SAMPLES; i++) {
      double pitchDegrees =
          degreesOf(CameraTurnCurve.offsetAt(schedule, progressOf(i)).pitchTurnUnits());
      Assertions.assertTrue(pitchDegrees <= CameraTurn.MAXIMUM_PITCH_DEGREES + TOLERANCE);
    }
  }
}
