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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraServiceTest {

  private static final CameraPlacement PLACEMENT = new CameraPlacement(1.5, 70.0, -3.25, 90, 10);
  private static final CameraKeyframe START =
      new CameraKeyframe(new PositionSnapshot(0.0, 64.0, 0.0), 0.0f, 0.0f);
  private static final CameraKeyframe END =
      new CameraKeyframe(new PositionSnapshot(10.0, 64.0, 0.0), 90.0f, 0.0f);
  private static final PositionSnapshot TARGET = new PositionSnapshot(5.0, 64.0, 5.0);
  private static final CameraPath PATH =
      new CameraPath(List.of(START, END), null, 4, 1, 1, Easing.LINEAR);

  private final FakeCameraView view = new FakeCameraView();
  private final CameraService service = new CameraService(this.view);

  private static RunDescriptor runOf(String sessionId) {
    return new RunDescriptor("101112-abcd", "camera", List.of(), sessionId, Instant.EPOCH);
  }

  private void tick(int ticks) {
    for (int i = 0; i < ticks; i++) {
      this.service.clientTick();
    }
  }

  @Test
  @DisplayName("Closing the owning session returns the view")
  void closingTheOwningSessionReturnsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);

    this.service.sessionClosed("s1");

    Assertions.assertNull(this.view.placement());
  }

  @Test
  @DisplayName("Closing another session keeps the view in place")
  void closingAnotherSessionKeepsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);

    this.service.sessionClosed("s2");

    Assertions.assertEquals(PLACEMENT, this.view.placement());
  }

  @Test
  @DisplayName("A failed or aborted run of the owner returns the view")
  void aFailedRunOfTheOwnerReturnsTheView() {
    for (RunStatus status : List.of(RunStatus.FAIL, RunStatus.ABORTED)) {
      this.service.detachOnClientThread("s1", PLACEMENT, null, false);

      this.service.runEnded(runOf("s1"), status);

      Assertions.assertNull(this.view.placement(), status.name());
    }
  }

  @Test
  @DisplayName("A passed run or a run of another session keeps the view in place")
  void aPassedRunKeepsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);

    this.service.runEnded(runOf("s1"), RunStatus.PASS);
    this.service.runEnded(runOf("s2"), RunStatus.FAIL);

    Assertions.assertEquals(PLACEMENT, this.view.placement());
  }

  @Test
  @DisplayName("Stopping the toolkit returns the view")
  void stoppingTheToolkitReturnsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);

    this.service.toolkitStopping();

    Assertions.assertNull(this.view.placement());
  }

  @Test
  @DisplayName("Release reports whether the view was detached")
  void releaseReportsWhetherTheViewWasDetached() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);

    Assertions.assertTrue(this.service.release());
    Assertions.assertFalse(this.service.release());
  }

  @Test
  @DisplayName("A refused placement keeps the previous owner")
  void aRefusedPlacementKeepsThePreviousOwner() {
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);
    this.view.failingWith(new IllegalStateException("No world is loaded."));

    Assertions.assertThrows(
        IllegalStateException.class,
        () -> this.service.detachOnClientThread("s2", PLACEMENT, null, false));
    this.service.sessionClosed("s1");

    Assertions.assertNull(this.view.placement());
  }

  @Test
  @DisplayName("A path starts running with its holds counted in the duration")
  void aPathStartsRunning() {
    CameraPathStatus status = this.service.playOnClientThread("s1", PATH, false, 0.0d);

    Assertions.assertEquals(new CameraPathStatus(1, CameraPathState.RUNNING, 0, 6, null), status);
    Assertions.assertEquals(0.0, this.view.placement().eyeX());
  }

  @Test
  @DisplayName("A path completes after its ticks and keeps showing its last keyframe")
  void aPathCompletesAndKeepsItsLastKeyframe() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);

    this.tick(10);

    CameraPathStatus status = this.service.pathStatus();
    Assertions.assertEquals(CameraPathState.COMPLETED, status.state());
    Assertions.assertEquals(6, status.elapsedTicks());
    Assertions.assertEquals(10.0, this.view.placement().eyeX(), 1.0e-9);
    Assertions.assertEquals(90.0f, this.view.placement().yawDegrees(), 1.0e-4f);
  }

  @Test
  @DisplayName("A paused world holds the path")
  void aPausedWorldHoldsThePath() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.view.paused(true);

    this.tick(3);

    Assertions.assertEquals(0, this.service.pathStatus().elapsedTicks());
    Assertions.assertEquals(CameraPathState.RUNNING, this.service.pathStatus().state());
  }

  @Test
  @DisplayName("Release, a fixed view or another path cancel a running path with a reason")
  void aRunningPathIsCancelledWithAReason() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.service.release();
    Assertions.assertEquals(
        new CameraPathStatus(1, CameraPathState.CANCELLED, 0, 6, CameraService.RELEASED),
        this.service.pathStatus());

    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.service.detachOnClientThread("s1", PLACEMENT, null, false);
    Assertions.assertEquals(
        CameraService.REPLACED_BY_FIXED_VIEW, this.service.pathStatus().detail());

    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    CameraPathStatus replacement = this.service.playOnClientThread("s1", PATH, false, 0.0d);
    Assertions.assertEquals(4, replacement.pathId());
    Assertions.assertEquals(CameraPathState.RUNNING, this.service.pathStatus().state());
  }

  @Test
  @DisplayName("Closing the owning session cancels its path")
  void closingTheOwningSessionCancelsItsPath() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);

    this.service.sessionClosed("s1");

    Assertions.assertEquals(CameraPathState.CANCELLED, this.service.pathStatus().state());
    Assertions.assertNull(this.view.placement());
  }

  @Test
  @DisplayName("A completed path stays completed after release")
  void aCompletedPathStaysCompletedAfterRelease() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.tick(6);

    this.service.release();

    Assertions.assertEquals(CameraPathState.COMPLETED, this.service.pathStatus().state());
    Assertions.assertNull(this.service.pathStatus().detail());
  }

  @Test
  @DisplayName("A path the view lost is reported failed and no longer advances")
  void aLostPathIsReportedFailed() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.tick(2);

    this.view.loseShot("The chunk at the view was unloaded.");
    this.tick(2);

    Assertions.assertEquals(
        new CameraPathStatus(
            1, CameraPathState.FAILED, 2, 6, "The chunk at the view was unloaded."),
        this.service.pathStatus());
  }

  @Test
  @DisplayName("A path asks the view to check every keyframe and the look-at point")
  void aPathChecksEveryPosition() {
    this.service.playOnClientThread(
        "s1",
        new CameraPath(List.of(START, END), new CameraPointTarget(TARGET), 4, 0, 0, Easing.LINEAR),
        false,
        0.0d);

    Assertions.assertEquals(
        List.of(START.position(), END.position(), TARGET), this.view.requiredPositions());
  }

  @Test
  @DisplayName("A refused path keeps the running one and its id")
  void aRefusedPathKeepsTheRunningOne() {
    this.service.playOnClientThread("s1", PATH, false, 0.0d);
    this.view.failingWith(new IllegalStateException("No world is loaded."));

    Assertions.assertThrows(
        IllegalStateException.class, () -> this.service.playOnClientThread("s1", PATH, false, 0.0d));

    Assertions.assertEquals(1, this.service.pathStatus().pathId());
    Assertions.assertEquals(CameraPathState.RUNNING, this.service.pathStatus().state());
  }
}
