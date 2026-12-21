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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveLook;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.EasingCurves;

public final class CameraMoveSampler {

  private CameraMoveSampler() {}

  public static CameraPlacement sample(
      CameraMove move, double elapsedTicks, PositionSnapshot target) {
    double linearProgress = (elapsedTicks - move.holdBeforeTicks()) / move.durationTicks();
    double progress =
        EasingCurves.eased(move.easing(), Math.max(0.0d, Math.min(1.0d, linearProgress)));
    PositionSnapshot eye = eyeAt(move, progress, bobOffset(move.bob(), elapsedTicks), target);
    if (move.look() == CameraMoveLook.FIXED) {
      CameraPlacement start =
          CameraPathSampler.placementFacing(eyeAt(move, 0.0d, 0.0d, target), target);
      return new CameraPlacement(
          eye.x(), eye.y(), eye.z(), start.yawDegrees(), start.pitchDegrees());
    }

    return CameraPathSampler.placementFacing(eye, target);
  }

  private static PositionSnapshot eyeAt(
      CameraMove move, double progress, double bob, PositionSnapshot target) {
    double yawRadians = Math.toRadians(move.angleDegrees().at(progress));
    double distance = move.distance().at(progress);
    double side = move.side().at(progress);
    double height = move.height().at(progress);
    if (move.bob().axis() == CameraBobAxis.SIDEWAYS) {
      side += bob;
    } else {
      height += bob;
    }

    // Minecraft yaw 0 looks south (+z), and the right hand of that view points west (-x).
    double forwardX = -Math.sin(yawRadians);
    double forwardZ = Math.cos(yawRadians);
    double rightX = -forwardZ;
    double rightZ = forwardX;
    return new PositionSnapshot(
        target.x() - forwardX * distance + rightX * side,
        target.y() + height,
        target.z() - forwardZ * distance + rightZ * side);
  }

  private static double bobOffset(CameraBob bob, double elapsedTicks) {
    if (bob.amplitude() == 0.0d) {
      return 0.0d;
    }

    return bob.amplitude() * Math.sin(2.0d * Math.PI * elapsedTicks / bob.periodTicks());
  }
}
