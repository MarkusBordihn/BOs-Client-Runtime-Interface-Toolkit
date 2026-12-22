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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraBob;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraBobAxis;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMove;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMovePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraRange;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraRangeOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;

public final class CameraMoveDefaults {

  public static final double MINIMUM_START_DISTANCE = 2.0d;
  public static final double MAXIMUM_START_DISTANCE = 12.0d;
  public static final double MINIMUM_START_HEIGHT = -2.0d;
  public static final double MAXIMUM_START_HEIGHT = 8.0d;
  public static final double ORBIT_DEGREES = 90.0d;
  public static final double CLOSE_UP_SHARE = 0.4d;
  public static final double TRUCK_SHARE = 0.5d;
  public static final double CRANE_RISE = 4.0d;
  public static final double FLYOVER_TURN_DEGREES = 60.0d;
  public static final double FLYOVER_DISTANCE_FACTOR = 2.5d;
  public static final double FLYOVER_RISE = 16.0d;
  public static final double HOVER_AMPLITUDE = 0.15d;
  public static final int HOVER_PERIOD_TICKS = 80;

  private static final double STANDING_ON_TARGET_DISTANCE = 0.01d;
  private static final double FALLBACK_DISTANCE = 4.0d;

  private CameraMoveDefaults() {}

  public static CameraMove resolve(
      CameraMoveRequest request, PositionSnapshot eye, PositionSnapshot target) {
    double horizontalDistance = Math.hypot(eye.x() - target.x(), eye.z() - target.z());
    double startDistance =
        horizontalDistance < STANDING_ON_TARGET_DISTANCE
            ? FALLBACK_DISTANCE
            : clamped(horizontalDistance, MINIMUM_START_DISTANCE, MAXIMUM_START_DISTANCE);
    CameraRange angles = CameraRange.constant(CameraTurn.yawDegreesTowards(eye, target));
    CameraRange distances = CameraRange.constant(startDistance);
    CameraRange heights =
        CameraRange.constant(
            clamped(eye.y() - target.y(), MINIMUM_START_HEIGHT, MAXIMUM_START_HEIGHT));
    CameraRange sides = CameraRange.constant(0.0d);
    CameraBob bob = CameraBob.NONE;
    for (CameraMovePreset preset : request.presets()) {
      switch (preset) {
        case ORBIT -> angles = new CameraRange(angles.from(), angles.to() + ORBIT_DEGREES);
        case PUSH_IN ->
            distances = new CameraRange(distances.from(), closeUpOf(distances.from()));
        case PULL_OUT -> distances = new CameraRange(closeUpOf(distances.to()), distances.to());
        case TRUCK ->
            sides =
                new CameraRange(-startDistance * TRUCK_SHARE, startDistance * TRUCK_SHARE);
        case CRANE -> heights = new CameraRange(heights.from(), heights.to() + CRANE_RISE);
        case FLYOVER -> {
          angles = new CameraRange(angles.from() + FLYOVER_TURN_DEGREES, angles.to());
          distances =
              new CameraRange(distances.from() * FLYOVER_DISTANCE_FACTOR, distances.to());
          heights = new CameraRange(heights.from() + FLYOVER_RISE, heights.to());
        }
        case HOVER -> bob = new CameraBob(HOVER_AMPLITUDE, HOVER_PERIOD_TICKS, CameraBobAxis.VERTICAL);
      }
    }

    return new CameraMove(
        request.lookAt(),
        applied(request.angleDegrees(), angles),
        applied(request.distance(), distances),
        applied(request.height(), heights),
        applied(request.side(), sides),
        request.durationTicks(),
        request.holdBeforeTicks(),
        request.holdAfterTicks(),
        request.easing(),
        request.look(),
        request.bob() == null ? bob : request.bob());
  }

  // A lone from keeps the preset's change, so "orbit" with angle.from 0 still turns 90 degrees.
  static CameraRange applied(CameraRangeOverride override, CameraRange defaults) {
    double from = override.from() == null ? defaults.from() : override.from();
    if (override.to() != null) {
      return new CameraRange(from, override.to());
    }

    if (override.by() != null) {
      return new CameraRange(from, from + override.by());
    }

    return new CameraRange(from, from + defaults.to() - defaults.from());
  }

  private static double closeUpOf(double distance) {
    return Math.max(CameraMove.MINIMUM_DISTANCE, distance * CLOSE_UP_SHARE);
  }

  private static double clamped(double value, double minimum, double maximum) {
    return Math.max(minimum, Math.min(maximum, value));
  }
}
