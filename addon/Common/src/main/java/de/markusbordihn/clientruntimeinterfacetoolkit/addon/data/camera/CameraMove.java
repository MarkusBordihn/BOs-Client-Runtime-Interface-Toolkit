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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import java.util.Objects;

public record CameraMove(
    CameraTarget lookAt,
    CameraRange angleDegrees,
    CameraRange distance,
    CameraRange height,
    CameraRange side,
    int durationTicks,
    int holdBeforeTicks,
    int holdAfterTicks,
    Easing easing,
    CameraMoveLook look,
    CameraBob bob) {

  public static final double MINIMUM_DISTANCE = 0.5d;
  public static final double MAXIMUM_DISTANCE = 256.0d;
  public static final double MAXIMUM_HEIGHT = 256.0d;

  public CameraMove {
    Objects.requireNonNull(lookAt, "lookAt");
    Objects.requireNonNull(angleDegrees, "angleDegrees");
    Objects.requireNonNull(distance, "distance");
    Objects.requireNonNull(height, "height");
    Objects.requireNonNull(side, "side");
    Objects.requireNonNull(easing, "easing");
    Objects.requireNonNull(look, "look");
    Objects.requireNonNull(bob, "bob");
    requireWithin("distance.from", distance.from(), MINIMUM_DISTANCE, MAXIMUM_DISTANCE);
    requireWithin("distance.to", distance.to(), MINIMUM_DISTANCE, MAXIMUM_DISTANCE);
    requireWithin("height.from", height.from(), -MAXIMUM_HEIGHT, MAXIMUM_HEIGHT);
    requireWithin("height.to", height.to(), -MAXIMUM_HEIGHT, MAXIMUM_HEIGHT);
    requireWithin("side.from", side.from(), -MAXIMUM_DISTANCE, MAXIMUM_DISTANCE);
    requireWithin("side.to", side.to(), -MAXIMUM_DISTANCE, MAXIMUM_DISTANCE);
    requireWithin("durationTicks", durationTicks, 1, CameraPath.MAXIMUM_TICKS);
    requireWithin("holdBeforeTicks", holdBeforeTicks, 0, CameraPath.MAXIMUM_TICKS);
    requireWithin("holdAfterTicks", holdAfterTicks, 0, CameraPath.MAXIMUM_TICKS);
  }

  private static void requireWithin(String name, double value, double minimum, double maximum) {
    if (!(value >= minimum && value <= maximum)) {
      throw new IllegalArgumentException(
          name + " must be between " + minimum + " and " + maximum + " but was " + value + ".");
    }
  }

  public int totalTicks() {
    return this.holdBeforeTicks + this.durationTicks + this.holdAfterTicks;
  }

  public CameraMove withLookAt(CameraTarget lookAt) {
    return new CameraMove(
        lookAt,
        this.angleDegrees,
        this.distance,
        this.height,
        this.side,
        this.durationTicks,
        this.holdBeforeTicks,
        this.holdAfterTicks,
        this.easing,
        this.look,
        this.bob);
  }
}
