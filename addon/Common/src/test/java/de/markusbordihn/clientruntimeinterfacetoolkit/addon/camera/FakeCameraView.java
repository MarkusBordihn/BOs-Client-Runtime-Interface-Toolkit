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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraOffsetSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightBlock;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class FakeCameraView implements CameraView {

  static final CameraKeyframe PLAYER_EYES =
      new CameraKeyframe(new PositionSnapshot(4.5, 65.62, -8.5), 45.0f, 15.0f);

  private CameraShot shot;
  private List<PositionSnapshot> requiredPositions = List.of();
  private RuntimeException showFailure;
  private boolean worldTicking = true;
  private final Map<UUID, PositionSnapshot> entities = new HashMap<>();
  private final Map<UUID, Float> yaws = new HashMap<>();
  private final Map<String, UUID> taggedEntities = new HashMap<>();
  private List<CameraSightBlock> sightBlocks = List.of();
  private Double wallDistance;

  void failingWith(RuntimeException failure) {
    this.showFailure = failure;
  }

  void turnEntity(UUID entity, float yawDegrees) {
    this.yaws.put(entity, yawDegrees);
  }

  void tagEntity(String tag, UUID entity) {
    this.taggedEntities.put(tag, entity);
  }

  void placeWallAt(double distanceFromAnchor) {
    this.wallDistance = distanceFromAnchor;
  }

  void paused(boolean paused) {
    this.worldTicking = !paused;
  }

  void placeEntity(UUID entity, PositionSnapshot position) {
    this.entities.put(entity, position);
  }

  void removeEntity(UUID entity) {
    this.entities.remove(entity);
  }

  void blockingSightWith(List<CameraSightBlock> sightBlocks) {
    this.sightBlocks = List.copyOf(sightBlocks);
  }

  CameraPlacement placement() {
    return this.shot == null ? null : this.shot.lastKnownPlacement();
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
  public List<CameraSightBlock> blocksBetweenOnClientThread(
      PositionSnapshot eye, PositionSnapshot target) {
    return this.sightBlocks;
  }

  @Override
  public Optional<PositionSnapshot> locate(CameraEntityTarget target, float partialTick) {
    return Optional.ofNullable(this.entities.get(target.entity()));
  }

  @Override
  public Optional<Float> yawDegrees(CameraEntityTarget target, CameraOffsetSpace space) {
    if (!this.entities.containsKey(target.entity())) {
      return Optional.empty();
    }

    return Optional.of(this.yaws.getOrDefault(target.entity(), 0.0f));
  }

  @Override
  public PositionSnapshot unblockedEye(PositionSnapshot anchor, PositionSnapshot eye) {
    double dx = eye.x() - anchor.x();
    double dy = eye.y() - anchor.y();
    double dz = eye.z() - anchor.z();
    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
    if (this.wallDistance == null || distance <= this.wallDistance) {
      return eye;
    }

    double scale = this.wallDistance / distance;
    return new PositionSnapshot(
        anchor.x() + dx * scale, anchor.y() + dy * scale, anchor.z() + dz * scale);
  }

  @Override
  public CompletableFuture<UUID> findEntityTagged(String tag) {
    UUID entity = this.taggedEntities.get(tag);
    if (entity == null) {
      return CompletableFuture.failedFuture(
          new IllegalArgumentException("No entity carries the tag " + tag + "."));
    }

    return CompletableFuture.completedFuture(entity);
  }

  @Override
  public void renderFrameStarting(float partialTick) {}
}
