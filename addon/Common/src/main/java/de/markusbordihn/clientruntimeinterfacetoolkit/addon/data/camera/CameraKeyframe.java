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
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import java.util.Objects;

public record CameraKeyframe(PositionSnapshot position, Float yawDegrees, Float pitchDegrees) {

  public CameraKeyframe {
    Objects.requireNonNull(position, "position");
    if ((yawDegrees == null) != (pitchDegrees == null)) {
      throw new IllegalArgumentException("A keyframe sets yaw and pitch together or neither.");
    }
    if (pitchDegrees != null
        && (pitchDegrees < CameraTurn.MINIMUM_PITCH_DEGREES
            || pitchDegrees > CameraTurn.MAXIMUM_PITCH_DEGREES)) {
      throw new IllegalArgumentException(
          "A keyframe pitch must be between -90 and 90 but was " + pitchDegrees + ".");
    }
  }
}
