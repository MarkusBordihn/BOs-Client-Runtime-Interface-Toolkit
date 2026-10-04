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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.List;

public final class FakeCameraView implements CameraView {

  static final CameraKeyframe PLAYER_EYES =
      new CameraKeyframe(new PositionSnapshot(4.5, 65.62, -8.5), 45.0f, 15.0f);

  private CameraShot shot;
  private List<PositionSnapshot> requiredPositions = List.of();
  private RuntimeException showFailure;
  private boolean worldTicking = true;

  void failingWith(RuntimeException failure) {
    this.showFailure = failure;
  }

  void paused(boolean paused) {
    this.worldTicking = !paused;
  }

  CameraPlacement placement() {
    return this.shot == null ? null : this.shot.placementAt(0.0f);
  }

  List<PositionSnapshot> requiredPositions() {
    return this.requiredPositions;
  }

  void loseShot(String reason) {
    CameraShot lostShot = this.shot;
    this.shot = null;
    lostShot.lost(reason);
  }

  @Override
  public void showOnClientThread(CameraShot shot, List<PositionSnapshot> requiredPositions) {
    if (this.showFailure != null) {
      throw this.showFailure;
    }

    this.shot = shot;
    this.requiredPositions = List.copyOf(requiredPositions);
  }

  @Override
  public void release() {
    this.shot = null;
  }

  @Override
  public CameraShot shot() {
    return this.shot;
  }

  @Override
  public boolean isWorldTicking() {
    return this.worldTicking;
  }

  @Override
  public CameraKeyframe captureOnClientThread() {
    if (this.showFailure != null) {
      throw this.showFailure;
    }

    return PLAYER_EYES;
  }

  @Override
  public void renderFrameStarting(float partialTick) {}
}
