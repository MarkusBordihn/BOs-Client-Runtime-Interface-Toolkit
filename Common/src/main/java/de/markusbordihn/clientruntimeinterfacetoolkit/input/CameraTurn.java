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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;

public final class CameraTurn {

  public static final double VANILLA_DEGREES_PER_TURN_UNIT = 0.15d;
  public static final double VANILLA_SENSITIVITY_SCALE = 0.6d;
  public static final double VANILLA_SENSITIVITY_OFFSET = 0.2d;
  public static final double VANILLA_SENSITIVITY_FACTOR = 8.0d;
  public static final double MINIMUM_PITCH_DEGREES = -90.0d;
  public static final double MAXIMUM_PITCH_DEGREES = 90.0d;

  private CameraTurn() {}

  public static double turnUnitsForDegrees(double degrees) {
    return degrees / VANILLA_DEGREES_PER_TURN_UNIT;
  }

  public static double turnUnitsForMouseDelta(double delta, double sensitivity) {
    double scaledSensitivity = sensitivity * VANILLA_SENSITIVITY_SCALE + VANILLA_SENSITIVITY_OFFSET;
    double cubedSensitivity = scaledSensitivity * scaledSensitivity * scaledSensitivity;
    return delta * cubedSensitivity * VANILLA_SENSITIVITY_FACTOR;
  }

  public static double normalizedDegrees(double degrees) {
    return Math.IEEEremainder(degrees, 360.0d);
  }

  public static double clampedPitchDegrees(double degrees) {
    return Math.max(MINIMUM_PITCH_DEGREES, Math.min(MAXIMUM_PITCH_DEGREES, degrees));
  }

  public static double yawDegreesTowards(
      PositionSnapshot eyePosition, BlockPositionSnapshot block) {
    double deltaX = blockCenter(block.x()) - eyePosition.x();
    double deltaZ = blockCenter(block.z()) - eyePosition.z();
    return Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0d;
  }

  public static double pitchDegreesTowards(
      PositionSnapshot eyePosition, BlockPositionSnapshot block) {
    double deltaX = blockCenter(block.x()) - eyePosition.x();
    double deltaY = blockCenter(block.y()) - eyePosition.y();
    double deltaZ = blockCenter(block.z()) - eyePosition.z();
    double horizontalDistance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    return -Math.toDegrees(Math.atan2(deltaY, horizontalDistance));
  }

  private static double blockCenter(int coordinate) {
    return coordinate + 0.5d;
  }
}
