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
import java.util.List;
import java.util.Objects;

public record CameraPath(
    List<CameraKeyframe> keyframes,
    CameraTarget lookAt,
    int durationTicks,
    int holdBeforeTicks,
    int holdAfterTicks,
    Easing easing) {

  public static final int MINIMUM_KEYFRAMES = 2;
  public static final int MAXIMUM_KEYFRAMES = 64;
  public static final int MAXIMUM_TICKS = 72_000;

  public CameraPath {
    keyframes = List.copyOf(keyframes);
    Objects.requireNonNull(easing, "easing");
    if (keyframes.size() < MINIMUM_KEYFRAMES || keyframes.size() > MAXIMUM_KEYFRAMES) {
      throw new IllegalArgumentException(
          "A path needs between "
              + MINIMUM_KEYFRAMES
              + " and "
              + MAXIMUM_KEYFRAMES
              + " keyframes but had "
              + keyframes.size()
              + ".");
    }
    requireTicks("durationTicks", durationTicks, 1);
    requireTicks("holdBeforeTicks", holdBeforeTicks, 0);
    requireTicks("holdAfterTicks", holdAfterTicks, 0);
    if (lookAt == null && keyframes.stream().anyMatch(keyframe -> keyframe.yawDegrees() == null)) {
      throw new IllegalArgumentException("Without lookAt every keyframe needs yaw and pitch.");
    }
  }

  private static void requireTicks(String name, int ticks, int minimum) {
    if (ticks < minimum || ticks > MAXIMUM_TICKS) {
      throw new IllegalArgumentException(
          name
              + " must be between "
              + minimum
              + " and "
              + MAXIMUM_TICKS
              + " but was "
              + ticks
              + ".");
    }
  }

  public int totalTicks() {
    return this.holdBeforeTicks + this.durationTicks + this.holdAfterTicks;
  }

  public CameraPath withLookAt(CameraTarget lookAt) {
    return new CameraPath(
        this.keyframes,
        lookAt,
        this.durationTicks,
        this.holdBeforeTicks,
        this.holdAfterTicks,
        this.easing);
  }
}
