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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraFollow;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraOffsetSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Objects;

public final class FollowCameraShot implements CameraShot {

  private final CameraEntityTarget followedEntity;
  private final PositionSnapshot offset;
  private final CameraOffsetSpace offsetSpace;
  private final int smoothingTicks;
  private final int lookSmoothingTicks;
  private final boolean avoidBlocks;
  private final CameraTargetTracker followed;
  private final CameraTargetTracker lookAt;
  private final boolean showsPlayer;
  private float offsetYawDegrees;
  private PositionSnapshot previousEye;
  private PositionSnapshot currentEye;
  private PositionSnapshot previousLook;
  private PositionSnapshot currentLook;

  public FollowCameraShot(
      CameraFollow follow,
      CameraTargetTracker followed,
      CameraTargetTracker lookAt,
      boolean showsPlayer,
      EntityLocator locator) {
    this.followedEntity = (CameraEntityTarget) follow.target();
    this.offset = follow.offset();
    this.offsetSpace = follow.offsetSpace();
    this.smoothingTicks = follow.smoothingTicks();
    this.lookSmoothingTicks = follow.lookSmoothingTicks();
    this.avoidBlocks = follow.avoidBlocks();
    this.followed = Objects.requireNonNull(followed, "followed");
    this.lookAt = Objects.requireNonNull(lookAt, "lookAt");
    this.showsPlayer = showsPlayer;
    this.offsetYawDegrees = this.offsetYawFrom(locator);
    PositionSnapshot anchor = followed.lastKnownPosition();
    this.currentEye = this.clearedEye(anchor, this.eyeFrom(anchor), locator);
    this.previousEye = this.currentEye;
    this.currentLook = lookAt.lastKnownPosition();
    this.previousLook = this.currentLook;
  }

  private static PositionSnapshot rotatedOffset(PositionSnapshot offset, float yawDegrees) {
    double yawRadians = Math.toRadians(yawDegrees);
    double cos = Math.cos(yawRadians);
    double sin = Math.sin(yawRadians);
    return new PositionSnapshot(
        offset.x() * cos - offset.z() * sin, offset.y(), offset.x() * sin + offset.z() * cos);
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
    PositionSnapshot anchor = this.followed.positionAt(1.0f, locator);
    this.offsetYawDegrees = this.offsetYawFrom(locator);
    PositionSnapshot smoothedEye =
        between(this.currentEye, this.eyeFrom(anchor), 1.0d / (this.smoothingTicks + 1));
    this.previousEye = this.currentEye;
    this.currentEye = this.clearedEye(anchor, smoothedEye, locator);
    this.previousLook = this.currentLook;
    this.currentLook =
        between(
            this.currentLook,
            this.lookAt.positionAt(1.0f, locator),
            1.0d / (this.lookSmoothingTicks + 1));
  }

  @Override
  public synchronized CameraPlacement placementAt(float partialTick, EntityLocator locator) {
    PositionSnapshot look =
        this.lookSmoothingTicks == 0
            ? this.lookAt.positionAt(partialTick, locator)
            : between(this.previousLook, this.currentLook, partialTick);
    return CameraPathSampler.placementFacing(
        between(this.previousEye, this.currentEye, partialTick), look);
  }

  @Override
  public synchronized CameraPlacement lastKnownPlacement() {
    PositionSnapshot look =
        this.lookSmoothingTicks == 0 ? this.lookAt.lastKnownPosition() : this.currentLook;
    return CameraPathSampler.placementFacing(this.currentEye, look);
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

  private float offsetYawFrom(EntityLocator locator) {
    if (this.offsetSpace == CameraOffsetSpace.WORLD) {
      return 0.0f;
    }

    return locator
        .yawDegrees(this.followedEntity, this.offsetSpace)
        .orElse(this.offsetYawDegrees);
  }

  private PositionSnapshot eyeFrom(PositionSnapshot anchor) {
    PositionSnapshot turnedOffset = rotatedOffset(this.offset, this.offsetYawDegrees);
    return new PositionSnapshot(
        anchor.x() + turnedOffset.x(),
        anchor.y() + turnedOffset.y(),
        anchor.z() + turnedOffset.z());
  }

  private PositionSnapshot clearedEye(
      PositionSnapshot anchor, PositionSnapshot eye, EntityLocator locator) {
    return this.avoidBlocks ? locator.unblockedEye(anchor, eye) : eye;
  }
}
