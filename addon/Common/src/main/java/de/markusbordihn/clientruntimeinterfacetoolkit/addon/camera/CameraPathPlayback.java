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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathState;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import java.util.Objects;

public final class CameraPathPlayback implements CameraShot {

  private final long pathId;
  private final CameraMotion motion;
  private final CameraTargetTracker lookAt;
  private final boolean showsPlayer;
  private final double shakeStrength;
  private long elapsedTicks;
  private CameraPathState state = CameraPathState.RUNNING;
  private String detail;

  public CameraPathPlayback(
      long pathId,
      CameraMotion motion,
      CameraTargetTracker lookAt,
      boolean showsPlayer,
      double shakeStrength) {
    this.pathId = pathId;
    this.motion = Objects.requireNonNull(motion, "motion");
    this.lookAt = lookAt;
    this.showsPlayer = showsPlayer;
    this.shakeStrength = shakeStrength;
  }

  public long pathId() {
    return this.pathId;
  }

  @Override
  public boolean showsPlayer() {
    return this.showsPlayer;
  }

  @Override
  public CameraMode mode() {
    return CameraMode.PATH;
  }

  public synchronized boolean isRunning() {
    return this.state == CameraPathState.RUNNING;
  }

  public synchronized void advance() {
    if (this.state != CameraPathState.RUNNING) {
      return;
    }

    this.elapsedTicks++;
    if (this.elapsedTicks >= this.motion.totalTicks()) {
      this.state = CameraPathState.COMPLETED;
    }
  }

  @Override
  public synchronized CameraPlacement placementAt(float partialTick, EntityLocator locator) {
    double elapsed =
        Math.min(
            this.elapsedTicks + (this.state == CameraPathState.RUNNING ? partialTick : 0.0d),
            this.motion.totalTicks());
    CameraPlacement placement =
        this.motion.placementAt(
            elapsed, this.lookAt == null ? null : this.lookAt.positionAt(partialTick, locator));

    return CameraShake.shaken(placement, this.shakeStrength, elapsed);
  }

  @Override
  public synchronized CameraPlacement lastKnownPlacement() {
    return this.motion.placementAt(
        this.elapsedTicks, this.lookAt == null ? null : this.lookAt.lastKnownPosition());
  }

  @Override
  public boolean targetLost() {
    return this.lookAt != null && this.lookAt.isLost();
  }

  @Override
  public void lost(String reason) {
    this.end(CameraPathState.FAILED, reason);
  }

  public synchronized void end(CameraPathState endState, String reason) {
    if (this.state == CameraPathState.RUNNING) {
      this.state = endState;
      this.detail = reason;
    }
  }

  public synchronized CameraPathStatus status() {
    return new CameraPathStatus(
        this.pathId, this.state, this.elapsedTicks, this.motion.totalTicks(), this.detail);
  }
}
