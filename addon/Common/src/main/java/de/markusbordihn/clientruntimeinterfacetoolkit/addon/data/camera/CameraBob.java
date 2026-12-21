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

import java.util.Objects;

public record CameraBob(double amplitude, int periodTicks, CameraBobAxis axis) {

  public static final double MAXIMUM_AMPLITUDE = 4.0d;
  public static final int MINIMUM_PERIOD_TICKS = 4;
  public static final int MAXIMUM_PERIOD_TICKS = 2400;
  public static final CameraBob NONE = new CameraBob(0.0d, 80, CameraBobAxis.VERTICAL);

  public CameraBob {
    Objects.requireNonNull(axis, "axis");
    if (amplitude < 0.0d || amplitude > MAXIMUM_AMPLITUDE) {
      throw new IllegalArgumentException(
          "bob.amplitude must be between 0 and " + MAXIMUM_AMPLITUDE + " but was " + amplitude + ".");
    }
    if (periodTicks < MINIMUM_PERIOD_TICKS || periodTicks > MAXIMUM_PERIOD_TICKS) {
      throw new IllegalArgumentException(
          "bob.periodTicks must be between "
              + MINIMUM_PERIOD_TICKS
              + " and "
              + MAXIMUM_PERIOD_TICKS
              + " but was "
              + periodTicks
              + ".");
    }
  }
}
