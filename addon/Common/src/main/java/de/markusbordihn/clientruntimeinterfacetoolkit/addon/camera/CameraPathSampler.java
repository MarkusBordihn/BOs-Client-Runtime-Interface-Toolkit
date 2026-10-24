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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.EasingCurves;
import java.util.List;
import java.util.function.ToDoubleFunction;

public final class CameraPathSampler {

  private CameraPathSampler() {}

  public static CameraPlacement sample(
      CameraPath path, double elapsedTicks, PositionSnapshot lookAtPosition) {
    double linearProgress = (elapsedTicks - path.holdBeforeTicks()) / path.durationTicks();
    double progress =
        EasingCurves.eased(path.easing(), Math.max(0.0d, Math.min(1.0d, linearProgress)));
    List<CameraKeyframe> keyframes = path.keyframes();
    int segments = keyframes.size() - 1;
    double scaledProgress = progress * segments;
    int segment = Math.min((int) Math.floor(scaledProgress), segments - 1);
    double segmentProgress = scaledProgress - segment;

    PositionSnapshot eye =
        new PositionSnapshot(
            splineAt(keyframes, keyframe -> keyframe.position().x(), segment, segmentProgress),
            splineAt(keyframes, keyframe -> keyframe.position().y(), segment, segmentProgress),
            splineAt(keyframes, keyframe -> keyframe.position().z(), segment, segmentProgress));
    if (lookAtPosition != null) {
      return placementFacing(eye, lookAtPosition);
    }

    return placementOf(
        eye,
        catmullRom(unwrappedYaws(keyframes), segment, segmentProgress),
        splineAt(keyframes, CameraKeyframe::pitchDegrees, segment, segmentProgress));
  }

  public static CameraPlacement placementFacing(PositionSnapshot eye, PositionSnapshot point) {
    return placementOf(
        eye, CameraTurn.yawDegreesTowards(eye, point), CameraTurn.pitchDegreesTowards(eye, point));
  }

  private static CameraPlacement placementOf(PositionSnapshot eye, double yaw, double pitch) {
    return new CameraPlacement(
        eye.x(),
        eye.y(),
        eye.z(),
        (float) CameraTurn.normalizedDegrees(yaw),
        (float) CameraTurn.clampedPitchDegrees(pitch));
  }

  private static double splineAt(
      List<CameraKeyframe> keyframes,
      ToDoubleFunction<CameraKeyframe> channel,
      int segment,
      double segmentProgress) {
    return catmullRom(channelOf(keyframes, channel), segment, segmentProgress);
  }

  private static double[] channelOf(
      List<CameraKeyframe> keyframes, ToDoubleFunction<CameraKeyframe> channel) {
    return keyframes.stream().mapToDouble(channel).toArray();
  }

  // Each yaw moves the shortest way from the one before, so 170 to -170 turns 20 degrees, not 340.
  private static double[] unwrappedYaws(List<CameraKeyframe> keyframes) {
    double[] yaws = channelOf(keyframes, CameraKeyframe::yawDegrees);
    for (int i = 1; i < yaws.length; i++) {
      yaws[i] = yaws[i - 1] + CameraTurn.normalizedDegrees(yaws[i] - yaws[i - 1]);
    }

    return yaws;
  }

  private static double catmullRom(double[] values, int segment, double t) {
    double before = values[Math.max(segment - 1, 0)];
    double from = values[segment];
    double to = values[segment + 1];
    double after = values[Math.min(segment + 2, values.length - 1)];
    double squared = t * t;

    return 0.5d
        * (2.0d * from
            + (to - before) * t
            + (2.0d * before - 5.0d * from + 4.0d * to - after) * squared
            + (3.0d * from - before - 3.0d * to + after) * squared * t);
  }
}
