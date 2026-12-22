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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMove;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveLook;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMovePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraRange;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraRangeOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraMoveTest {

  private static final double TOLERANCE = 1.0e-6d;
  private static final PositionSnapshot TARGET = new PositionSnapshot(0.0d, 68.0d, 0.0d);
  private static final PositionSnapshot EYE_NORTH_OF_TARGET = new PositionSnapshot(0.0d, 70.0d, -5.0d);

  private static CameraMoveRequest request(
      List<CameraMovePreset> presets, CameraRangeOverride angle, CameraRangeOverride distance) {
    return new CameraMoveRequest(
        new CameraPointTarget(TARGET),
        presets,
        angle,
        distance,
        CameraRangeOverride.NONE,
        CameraRangeOverride.NONE,
        20,
        5,
        0,
        Easing.LINEAR,
        CameraMoveLook.TARGET,
        null);
  }

  private static CameraMove resolved(List<CameraMovePreset> presets) {
    return CameraMoveDefaults.resolve(
        request(presets, CameraRangeOverride.NONE, CameraRangeOverride.NONE),
        EYE_NORTH_OF_TARGET,
        TARGET);
  }

  private static void assertRange(double from, double to, CameraRange range) {
    Assertions.assertEquals(from, range.from(), TOLERANCE);
    Assertions.assertEquals(to, range.to(), TOLERANCE);
  }

  private static void assertEye(double x, double y, double z, CameraPlacement placement) {
    Assertions.assertEquals(x, placement.eyeX(), TOLERANCE);
    Assertions.assertEquals(y, placement.eyeY(), TOLERANCE);
    Assertions.assertEquals(z, placement.eyeZ(), TOLERANCE);
  }

  @Test
  @DisplayName("Without presets the move holds the current view's pose")
  void startsWhereTheViewStands() {
    CameraMove move = resolved(List.of());

    assertRange(0.0d, 0.0d, move.angleDegrees());
    assertRange(5.0d, 5.0d, move.distance());
    assertRange(2.0d, 2.0d, move.height());
    assertRange(0.0d, 0.0d, move.side());
  }

  @Test
  @DisplayName("Presets combine in order")
  void presetsCombine() {
    CameraMove move = resolved(List.of(CameraMovePreset.ORBIT, CameraMovePreset.PUSH_IN));

    assertRange(0.0d, 90.0d, move.angleDegrees());
    assertRange(5.0d, 2.0d, move.distance());
  }

  @Test
  @DisplayName("A lone from keeps the preset's change, by is relative to from")
  void overridesRefinePresets() {
    CameraMove move =
        CameraMoveDefaults.resolve(
            request(
                List.of(CameraMovePreset.ORBIT),
                new CameraRangeOverride(30.0d, null, null),
                new CameraRangeOverride(null, null, -1.0d)),
            EYE_NORTH_OF_TARGET,
            TARGET);

    assertRange(30.0d, 120.0d, move.angleDegrees());
    assertRange(5.0d, 4.0d, move.distance());
  }

  @Test
  @DisplayName("An orbit holds, circles the target facing it, and lands on the end pose")
  void orbitCirclesTheTarget() {
    CameraMove move = resolved(List.of(CameraMovePreset.ORBIT));

    CameraPlacement held = CameraMoveSampler.sample(move, 5.0d, TARGET);
    CameraPlacement end = CameraMoveSampler.sample(move, move.totalTicks(), TARGET);

    assertEye(0.0d, 70.0d, -5.0d, held);
    Assertions.assertEquals(0.0d, held.yawDegrees(), TOLERANCE);
    assertEye(5.0d, 70.0d, 0.0d, end);
    Assertions.assertEquals(90.0d, end.yawDegrees(), 1.0e-4d);
  }

  @Test
  @DisplayName("A fixed look keeps the start facing while the camera moves")
  void fixedLookKeepsFacing() {
    CameraMove truck = resolved(List.of(CameraMovePreset.TRUCK));
    CameraMove fixed =
        new CameraMove(
            truck.lookAt(),
            truck.angleDegrees(),
            truck.distance(),
            truck.height(),
            truck.side(),
            truck.durationTicks(),
            truck.holdBeforeTicks(),
            truck.holdAfterTicks(),
            truck.easing(),
            CameraMoveLook.FIXED,
            truck.bob());

    CameraPlacement start = CameraMoveSampler.sample(fixed, 0.0d, TARGET);
    CameraPlacement end = CameraMoveSampler.sample(fixed, fixed.totalTicks(), TARGET);

    Assertions.assertEquals(start.yawDegrees(), end.yawDegrees(), TOLERANCE);
    Assertions.assertEquals(-5.0d, end.eyeX() - start.eyeX(), TOLERANCE);
  }

  @Test
  @DisplayName("Shake stays within its limits and repeats on every take")
  void shakeStaysBounded() {
    CameraPlacement still = new CameraPlacement(1.0d, 2.0d, 3.0d, 45.0f, 10.0f);

    Assertions.assertSame(still, CameraShake.shaken(still, 0.0d, 17.0d));
    for (int tick = 0; tick < 400; tick++) {
      CameraPlacement shaken = CameraShake.shaken(still, 1.0d, tick);
      Assertions.assertEquals(shaken, CameraShake.shaken(still, 1.0d, tick));
      Assertions.assertTrue(Math.abs(shaken.yawDegrees() - 45.0f) <= CameraShake.YAW_DEGREES);
      Assertions.assertTrue(Math.abs(shaken.pitchDegrees() - 10.0f) <= CameraShake.PITCH_DEGREES);
      Assertions.assertTrue(Math.abs(shaken.eyeY() - 2.0d) <= CameraShake.POSITION_BLOCKS);
    }
  }
}
