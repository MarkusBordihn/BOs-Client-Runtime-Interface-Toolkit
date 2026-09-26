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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraTurnTest {

  private static final double TOLERANCE = 1.0e-9d;

  @Test
  @DisplayName("Converts degrees into the turn units the player applies")
  void convertsDegreesIntoTurnUnits() {
    Assertions.assertEquals(600.0d, CameraTurn.turnUnitsForDegrees(90.0d), TOLERANCE);
    Assertions.assertEquals(-600.0d, CameraTurn.turnUnitsForDegrees(-90.0d), TOLERANCE);
    Assertions.assertEquals(0.0d, CameraTurn.turnUnitsForDegrees(0.0d), TOLERANCE);
  }

  @Test
  @DisplayName("A turn unit is worth the vanilla degrees per unit")
  void turnUnitMatchesVanillaStep() {
    double turnUnits = CameraTurn.turnUnitsForDegrees(CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT);
    Assertions.assertEquals(
        CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT,
        turnUnits * CameraTurn.VANILLA_DEGREES_PER_TURN_UNIT,
        TOLERANCE);
  }

  @Test
  @DisplayName("Scales a mouse delta with the cubed vanilla sensitivity")
  void scalesMouseDeltaWithSensitivity() {
    double scaled =
        0.5d * CameraTurn.VANILLA_SENSITIVITY_SCALE + CameraTurn.VANILLA_SENSITIVITY_OFFSET;
    double expected = 10.0d * scaled * scaled * scaled * CameraTurn.VANILLA_SENSITIVITY_FACTOR;
    Assertions.assertEquals(expected, CameraTurn.turnUnitsForMouseDelta(10.0d, 0.5d), TOLERANCE);
  }

  @Test
  @DisplayName("A higher sensitivity turns further for the same mouse delta")
  void higherSensitivityTurnsFurther() {
    double low = CameraTurn.turnUnitsForMouseDelta(10.0d, 0.2d);
    double high = CameraTurn.turnUnitsForMouseDelta(10.0d, 0.8d);
    Assertions.assertTrue(high > low, "Expected " + high + " to exceed " + low);
  }

  @Test
  @DisplayName("Normalizes a yaw difference to the shorter way around")
  void normalizesToShorterWayAround() {
    Assertions.assertEquals(-10.0d, CameraTurn.normalizedDegrees(350.0d), TOLERANCE);
    Assertions.assertEquals(10.0d, CameraTurn.normalizedDegrees(-350.0d), TOLERANCE);
    Assertions.assertEquals(0.0d, CameraTurn.normalizedDegrees(720.0d), TOLERANCE);
    Assertions.assertEquals(45.0d, CameraTurn.normalizedDegrees(405.0d), TOLERANCE);
  }

  @Test
  @DisplayName("Clamps the pitch to the range the player can reach")
  void clampsPitchToReachableRange() {
    Assertions.assertEquals(
        CameraTurn.MAXIMUM_PITCH_DEGREES, CameraTurn.clampedPitchDegrees(120.0d), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.MINIMUM_PITCH_DEGREES, CameraTurn.clampedPitchDegrees(-120.0d), TOLERANCE);
    Assertions.assertEquals(30.0d, CameraTurn.clampedPitchDegrees(30.0d), TOLERANCE);
  }

  @Test
  @DisplayName("Aims at the block center without a face and at the face center with one")
  void aimsAtTheBlockOrFaceCenter() {
    BlockPositionSnapshot block = new BlockPositionSnapshot(-4, 64, 2);
    Assertions.assertEquals(
        new PositionSnapshot(-3.5d, 64.5d, 2.5d), CameraTurn.aimPoint(block, null));
    Assertions.assertEquals(
        new PositionSnapshot(-3.5d, 64.5d, 2.0d), CameraTurn.aimPoint(block, BlockSide.NORTH));
    Assertions.assertEquals(
        new PositionSnapshot(-4.0d, 64.5d, 2.5d), CameraTurn.aimPoint(block, BlockSide.WEST));
    Assertions.assertEquals(
        new PositionSnapshot(-3.5d, 64.0d, 2.5d), CameraTurn.aimPoint(block, BlockSide.DOWN));
  }

  @Test
  @DisplayName("Turns towards a point with a negative fractional coordinate")
  void turnsTowardsANegativeFractionalPoint() {
    PositionSnapshot eye = new PositionSnapshot(0.0d, 64.0d, 0.0d);
    PositionSnapshot point = new PositionSnapshot(-3.7d, 64.0d, 0.0d);
    Assertions.assertEquals(90.0d, CameraTurn.yawDegreesTowards(eye, point), TOLERANCE);
    Assertions.assertEquals(0.0d, CameraTurn.pitchDegreesTowards(eye, point), TOLERANCE);
  }
}
