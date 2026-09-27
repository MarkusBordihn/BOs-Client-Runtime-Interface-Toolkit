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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CameraServiceTest {

  private static final CameraPlacement PLACEMENT = new CameraPlacement(1.5, 70.0, -3.25, 90, 10);

  private final FakeCameraView view = new FakeCameraView();
  private final CameraService service = new CameraService(this.view);

  private static RunDescriptor runOf(String sessionId) {
    return new RunDescriptor("101112-abcd", "camera", List.of(), sessionId, Instant.EPOCH);
  }

  @Test
  @DisplayName("Closing the owning session returns the view")
  void closingTheOwningSessionReturnsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT);

    this.service.sessionClosed("s1");

    Assertions.assertNull(this.service.placement());
  }

  @Test
  @DisplayName("Closing another session keeps the view in place")
  void closingAnotherSessionKeepsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT);

    this.service.sessionClosed("s2");

    Assertions.assertEquals(PLACEMENT, this.service.placement());
  }

  @Test
  @DisplayName("A failed or aborted run of the owner returns the view")
  void aFailedRunOfTheOwnerReturnsTheView() {
    for (RunStatus status : List.of(RunStatus.FAIL, RunStatus.ABORTED)) {
      this.service.detachOnClientThread("s1", PLACEMENT);

      this.service.runEnded(runOf("s1"), status);

      Assertions.assertNull(this.service.placement(), status.name());
    }
  }

  @Test
  @DisplayName("A passed run or a run of another session keeps the view in place")
  void aPassedRunKeepsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT);

    this.service.runEnded(runOf("s1"), RunStatus.PASS);
    this.service.runEnded(runOf("s2"), RunStatus.FAIL);

    Assertions.assertEquals(PLACEMENT, this.service.placement());
  }

  @Test
  @DisplayName("Stopping the toolkit returns the view")
  void stoppingTheToolkitReturnsTheView() {
    this.service.detachOnClientThread("s1", PLACEMENT);

    this.service.toolkitStopping();

    Assertions.assertNull(this.service.placement());
  }

  @Test
  @DisplayName("Release reports whether the view was detached")
  void releaseReportsWhetherTheViewWasDetached() {
    this.service.detachOnClientThread("s1", PLACEMENT);

    Assertions.assertTrue(this.service.release());
    Assertions.assertFalse(this.service.release());
  }

  @Test
  @DisplayName("A refused placement keeps the previous owner")
  void aRefusedPlacementKeepsThePreviousOwner() {
    this.service.detachOnClientThread("s1", PLACEMENT);
    this.view.failingWith(new IllegalStateException("No world is loaded."));

    Assertions.assertThrows(
        IllegalStateException.class, () -> this.service.detachOnClientThread("s2", PLACEMENT));
    this.service.sessionClosed("s1");

    Assertions.assertNull(this.service.placement());
  }
}
