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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public record CameraLookAction(
    MoveMode mode,
    double yawDegrees,
    double pitchDegrees,
    PositionSnapshot lookAt,
    int ticks,
    Easing easing,
    TurnPath path)
    implements ClientAction {

  public static final String COMMAND = "camera.look";
  public static final int MAX_TICKS = 600;
  public static final Easing DEFAULT_EASING = Easing.EASE_IN_OUT;

  public CameraLookAction {
    Objects.requireNonNull(mode, "mode");
    Objects.requireNonNull(easing, "easing");
    Objects.requireNonNull(path, "path");
    if (ticks < 1 || ticks > MAX_TICKS) {
      throw new IllegalArgumentException("A camera turn runs for 1 to " + MAX_TICKS + " ticks.");
    }
  }

  public CameraLookAction(
      MoveMode mode, double yawDegrees, double pitchDegrees, PositionSnapshot lookAt, int ticks) {
    this(mode, yawDegrees, pitchDegrees, lookAt, ticks, DEFAULT_EASING, TurnPath.STRAIGHT);
  }

  public boolean looksAtPoint() {
    return this.lookAt != null;
  }

  @Override
  public String command() {
    return COMMAND;
  }

  @Override
  public boolean batchable() {
    return this.ticks <= 1;
  }
}
