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

public record CameraMoveRequest(
    CameraTarget lookAt,
    List<CameraMovePreset> presets,
    CameraRangeOverride angleDegrees,
    CameraRangeOverride distance,
    CameraRangeOverride height,
    CameraRangeOverride side,
    int durationTicks,
    int holdBeforeTicks,
    int holdAfterTicks,
    Easing easing,
    CameraMoveLook look,
    CameraBob bob) {

  public CameraMoveRequest {
    Objects.requireNonNull(lookAt, "lookAt");
    presets = List.copyOf(presets);
    Objects.requireNonNull(angleDegrees, "angleDegrees");
    Objects.requireNonNull(distance, "distance");
    Objects.requireNonNull(height, "height");
    Objects.requireNonNull(side, "side");
    Objects.requireNonNull(easing, "easing");
    Objects.requireNonNull(look, "look");
  }

  public CameraMoveRequest withLookAt(CameraTarget lookAt) {
    return new CameraMoveRequest(
        lookAt,
        this.presets,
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
