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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraPathSamplerTest {

  private static final double TOLERANCE = 1.0e-6;

  private static CameraKeyframe keyframeAt(double x, float yaw, float pitch) {
    return new CameraKeyframe(new PositionSnapshot(x, 64.0, 0.0), yaw, pitch);
  }

  private static CameraPlacement sample(CameraPath path, double elapsedTicks) {
    PositionSnapshot lookAtPosition =
        path.lookAt() instanceof CameraPointTarget pointTarget ? pointTarget.position() : null;

    return CameraPathSampler.sample(path, elapsedTicks, lookAtPosition);
  }

  private static CameraPath straightPath(Easing easing) {
    return new CameraPath(
        List.of(keyframeAt(0.0, 0.0f, -10.0f), keyframeAt(10.0, 90.0f, 30.0f)),
        null,
        10,
        5,
        5,
        easing);
  }

  @Test
  @DisplayName("The first hold stays on the first keyframe")
  void theFirstHoldStaysOnTheFirstKeyframe() {
    CameraPath path = straightPath(Easing.LINEAR);

    for (double elapsedTicks : new double[] {0.0, 2.5, 5.0}) {
      CameraPlacement placement = sample(path, elapsedTicks);

      Assertions.assertEquals(0.0, placement.eyeX(), TOLERANCE);
      Assertions.assertEquals(-10.0f, placement.pitchDegrees(), TOLERANCE);
    }
  }

  @Test
  @DisplayName("Halfway along two keyframes the view is in the middle")
  void halfwayTheViewIsInTheMiddle() {
    CameraPlacement placement = sample(straightPath(Easing.LINEAR), 10.0);

    Assertions.assertEquals(5.0, placement.eyeX(), TOLERANCE);
    Assertions.assertEquals(64.0, placement.eyeY(), TOLERANCE);
    Assertions.assertEquals(45.0f, placement.yawDegrees(), TOLERANCE);
    Assertions.assertEquals(10.0f, placement.pitchDegrees(), TOLERANCE);
  }

  @Test
  @DisplayName("The last hold and anything after it stay on the last keyframe")
  void theLastHoldStaysOnTheLastKeyframe() {
    CameraPath path = straightPath(Easing.LINEAR);

    for (double elapsedTicks : new double[] {15.0, 18.0, 500.0}) {
      CameraPlacement placement = sample(path, elapsedTicks);

      Assertions.assertEquals(10.0, placement.eyeX(), TOLERANCE);
      Assertions.assertEquals(90.0f, placement.yawDegrees(), TOLERANCE);
    }
  }

  @Test
  @DisplayName("Ease in and out starts slower than linear and meets it halfway")
  void easeInOutStartsSlower() {
    CameraPath linear = straightPath(Easing.LINEAR);
    CameraPath eased = straightPath(Easing.EASE_IN_OUT);

    Assertions.assertTrue(
        sample(eased, 7.0).eyeX() < sample(linear, 7.0).eyeX());
    Assertions.assertEquals(5.0, sample(eased, 10.0).eyeX(), TOLERANCE);
  }

  @Test
  @DisplayName("The spline passes through every keyframe")
  void theSplinePassesThroughEveryKeyframe() {
    CameraPath path =
        new CameraPath(
            List.of(
                keyframeAt(0.0, 0.0f, 0.0f),
                new CameraKeyframe(new PositionSnapshot(4.0, 70.0, 3.0), 0.0f, 0.0f),
                keyframeAt(12.0, 0.0f, 0.0f)),
            null,
            20,
            0,
            0,
            Easing.LINEAR);

    CameraPlacement middle = sample(path, 10.0);

    Assertions.assertEquals(4.0, middle.eyeX(), TOLERANCE);
    Assertions.assertEquals(70.0, middle.eyeY(), TOLERANCE);
    Assertions.assertEquals(3.0, middle.eyeZ(), TOLERANCE);
  }

  @Test
  @DisplayName("Yaw turns the short way across south-north at 180 degrees")
  void yawTurnsTheShortWay() {
    CameraPath path =
        new CameraPath(
            List.of(keyframeAt(0.0, 170.0f, 0.0f), keyframeAt(10.0, -170.0f, 0.0f)),
            null,
            10,
            0,
            0,
            Easing.LINEAR);

    float halfwayYaw = sample(path, 5.0).yawDegrees();

    Assertions.assertEquals(180.0, Math.abs(halfwayYaw), TOLERANCE);
  }

  @Test
  @DisplayName("A look-at point overrides the keyframe rotation on every frame")
  void aLookAtPointOverridesTheRotation() {
    CameraPath path =
        new CameraPath(
            List.of(
                new CameraKeyframe(new PositionSnapshot(0.0, 64.0, 0.0), null, null),
                new CameraKeyframe(new PositionSnapshot(10.0, 64.0, 0.0), null, null)),
            new CameraPointTarget(new PositionSnapshot(5.0, 64.0, 5.0)),
            10,
            0,
            0,
            Easing.LINEAR);

    Assertions.assertEquals(-45.0f, sample(path, 0.0).yawDegrees(), 1.0e-4);
    Assertions.assertEquals(0.0f, sample(path, 5.0).yawDegrees(), 1.0e-4);
    Assertions.assertEquals(45.0f, sample(path, 10.0).yawDegrees(), 1.0e-4);
  }
}
