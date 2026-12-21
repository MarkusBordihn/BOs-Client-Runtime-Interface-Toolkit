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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.action;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.UUID;

public record CameraTrackAction(
    PositionSnapshot point, UUID entity, int smoothingTicks, int durationTicks, boolean stop)
    implements ClientAction {

  public static final String COMMAND = "camera.track";
  public static final int DEFAULT_SMOOTHING_TICKS = 6;
  public static final int MAX_SMOOTHING_TICKS = 200;
  public static final int MAX_DURATION_TICKS = 72_000;

  public CameraTrackAction {
    if (!stop && (point == null) == (entity == null)) {
      throw new IllegalArgumentException("A camera track follows either a point or an entity.");
    }
    if (smoothingTicks < 0 || smoothingTicks > MAX_SMOOTHING_TICKS) {
      throw new IllegalArgumentException(
          "smoothingTicks must be between 0 and " + MAX_SMOOTHING_TICKS + ".");
    }
    if (durationTicks < 0 || durationTicks > MAX_DURATION_TICKS) {
      throw new IllegalArgumentException(
          "durationTicks must be between 0 and " + MAX_DURATION_TICKS + ".");
    }
  }

  public static CameraTrackAction stopping() {
    return new CameraTrackAction(null, null, 0, 0, true);
  }

  public boolean endless() {
    return this.durationTicks == 0;
  }

  @Override
  public String command() {
    return COMMAND;
  }
}
