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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public record CameraFollow(
    CameraTarget target,
    PositionSnapshot offset,
    CameraOffsetSpace offsetSpace,
    int smoothingTicks,
    int lookSmoothingTicks,
    boolean avoidBlocks) {

  public static final int MAXIMUM_SMOOTHING_TICKS = 200;

  public CameraFollow {
    Objects.requireNonNull(target, "target");
    Objects.requireNonNull(offset, "offset");
    Objects.requireNonNull(offsetSpace, "offsetSpace");
    if (target instanceof CameraPointTarget) {
      throw new IllegalArgumentException("A following view needs an entity, not a point.");
    }
    requireSmoothing("smoothingTicks", smoothingTicks);
    requireSmoothing("lookSmoothingTicks", lookSmoothingTicks);
  }

  private static void requireSmoothing(String name, int ticks) {
    if (ticks < 0 || ticks > MAXIMUM_SMOOTHING_TICKS) {
      throw new IllegalArgumentException(
          name
              + " must be between 0 and "
              + MAXIMUM_SMOOTHING_TICKS
              + " but was "
              + ticks
              + ".");
    }
  }

  public CameraFollow withTarget(CameraTarget target) {
    return new CameraFollow(
        target,
        this.offset,
        this.offsetSpace,
        this.smoothingTicks,
        this.lookSmoothingTicks,
        this.avoidBlocks);
  }
}
