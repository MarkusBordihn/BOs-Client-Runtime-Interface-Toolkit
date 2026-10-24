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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraFollow;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public final class FollowCameraShot implements CameraShot {

  private final PositionSnapshot offset;
  private final int smoothingTicks;
  private final CameraTargetTracker followed;
  private final CameraTargetTracker lookAt;
  private final boolean showsPlayer;
  private PositionSnapshot previousEye;
  private PositionSnapshot currentEye;

  public FollowCameraShot(
      CameraFollow follow,
      CameraTargetTracker followed,
      CameraTargetTracker lookAt,
      boolean showsPlayer) {
    this.offset = follow.offset();
    this.smoothingTicks = follow.smoothingTicks();
    this.followed = Objects.requireNonNull(followed, "followed");
    this.lookAt = Objects.requireNonNull(lookAt, "lookAt");
    this.showsPlayer = showsPlayer;
    this.currentEye = this.offsetFrom(followed.lastKnownPosition());
    this.previousEye = this.currentEye;
  }

  private static PositionSnapshot between(
      PositionSnapshot from, PositionSnapshot to, double progress) {
    return new PositionSnapshot(
        from.x() + (to.x() - from.x()) * progress,
        from.y() + (to.y() - from.y()) * progress,
        from.z() + (to.z() - from.z()) * progress);
  }

  @Override
  public CameraMode mode() {
    return CameraMode.FOLLOW;
  }

  @Override
  public synchronized void tick(EntityLocator locator) {
    PositionSnapshot wantedEye = this.offsetFrom(this.followed.positionAt(1.0f, locator));
    this.previousEye = this.currentEye;
    this.currentEye = between(this.currentEye, wantedEye, 1.0d / (this.smoothingTicks + 1));
  }

  @Override
  public synchronized CameraPlacement placementAt(float partialTick, EntityLocator locator) {
    return CameraPathSampler.placementFacing(
        between(this.previousEye, this.currentEye, partialTick),
        this.lookAt.positionAt(partialTick, locator));
  }

  @Override
  public synchronized CameraPlacement lastKnownPlacement() {
    return CameraPathSampler.placementFacing(this.currentEye, this.lookAt.lastKnownPosition());
  }

  @Override
  public boolean showsPlayer() {
    return this.showsPlayer;
  }

  @Override
  public boolean targetLost() {
    return this.followed.isLost() || this.lookAt.isLost();
  }

  @Override
  public void lost(String reason) {}

  private PositionSnapshot offsetFrom(PositionSnapshot anchor) {
    return new PositionSnapshot(
        anchor.x() + this.offset.x(), anchor.y() + this.offset.y(), anchor.z() + this.offset.z());
  }
}
