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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;

public final class CameraShake {

  public static final double MAXIMUM_STRENGTH = 1.0d;
  public static final double YAW_DEGREES = 1.5d;
  public static final double PITCH_DEGREES = 1.0d;
  public static final double POSITION_BLOCKS = 0.05d;

  private static final double TICKS_PER_SECOND = 20.0d;
  private static final double SLOW_HERTZ = 0.37d;
  private static final double MIDDLE_HERTZ = 0.89d;
  private static final double FAST_HERTZ = 1.93d;
  private static final double MIDDLE_SHARE = 0.6d;
  private static final double FAST_SHARE = 0.3d;
  private static final double X_PHASE = 0.0d;
  private static final double Y_PHASE = 1.3d;
  private static final double Z_PHASE = 2.9d;
  private static final double YAW_PHASE = 4.1d;
  private static final double PITCH_PHASE = 5.7d;

  private CameraShake() {}

  public static CameraPlacement shaken(
      CameraPlacement placement, double strength, double elapsedTicks) {
    if (strength <= 0.0d) {
      return placement;
    }

    double seconds = elapsedTicks / TICKS_PER_SECOND;
    double position = strength * POSITION_BLOCKS;
    return new CameraPlacement(
        placement.eyeX() + position * wave(seconds, X_PHASE),
        placement.eyeY() + position * wave(seconds, Y_PHASE),
        placement.eyeZ() + position * wave(seconds, Z_PHASE),
        (float)
            CameraTurn.normalizedDegrees(
                placement.yawDegrees() + strength * YAW_DEGREES * wave(seconds, YAW_PHASE)),
        (float)
            CameraTurn.clampedPitchDegrees(
                placement.pitchDegrees() + strength * PITCH_DEGREES * wave(seconds, PITCH_PHASE)));
  }

  private static double wave(double seconds, double phase) {
    double slow = Math.sin(2.0d * Math.PI * SLOW_HERTZ * seconds + phase);
    double middle = Math.sin(2.0d * Math.PI * MIDDLE_HERTZ * seconds + 1.7d * phase);
    double fast = Math.sin(2.0d * Math.PI * FAST_HERTZ * seconds + 2.3d * phase);
    return (slow + MIDDLE_SHARE * middle + FAST_SHARE * fast) / (1.0d + MIDDLE_SHARE + FAST_SHARE);
  }
}
