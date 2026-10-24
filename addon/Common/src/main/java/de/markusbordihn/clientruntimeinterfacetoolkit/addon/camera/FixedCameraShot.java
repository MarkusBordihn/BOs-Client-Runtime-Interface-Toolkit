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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public record FixedCameraShot(
    CameraPlacement placement, CameraTargetTracker lookAt, boolean showsPlayer)
    implements CameraShot {

  public FixedCameraShot {
    Objects.requireNonNull(placement, "placement");
  }

  @Override
  public CameraMode mode() {
    return CameraMode.FIXED;
  }

  @Override
  public CameraPlacement placementAt(float partialTick, EntityLocator locator) {
    if (this.lookAt == null) {
      return this.placement;
    }

    return this.facing(this.lookAt.positionAt(partialTick, locator));
  }

  @Override
  public CameraPlacement lastKnownPlacement() {
    if (this.lookAt == null) {
      return this.placement;
    }

    return this.facing(this.lookAt.lastKnownPosition());
  }

  @Override
  public boolean targetLost() {
    return this.lookAt != null && this.lookAt.isLost();
  }

  @Override
  public void lost(String reason) {}

  private CameraPlacement facing(PositionSnapshot point) {
    return CameraPathSampler.placementFacing(
        new PositionSnapshot(this.placement.eyeX(), this.placement.eyeY(), this.placement.eyeZ()),
        point);
  }
}
