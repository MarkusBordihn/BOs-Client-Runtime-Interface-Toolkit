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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.Optional;

public final class CameraTargetTracker {

  private final CameraTarget target;
  private PositionSnapshot lastKnownPosition;
  private boolean lost;

  private CameraTargetTracker(CameraTarget target, PositionSnapshot position) {
    this.target = target;
    this.lastKnownPosition = position;
  }

  public static CameraTargetTracker of(CameraTarget target, EntityLocator locator) {
    return new CameraTargetTracker(target, positionOf(target, locator));
  }

  public static PositionSnapshot positionOf(CameraTarget target, EntityLocator locator) {
    if (target instanceof CameraPointTarget pointTarget) {
      return pointTarget.position();
    }

    CameraEntityTarget entityTarget = (CameraEntityTarget) target;
    return locator
        .locate(entityTarget, 1.0f)
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    "No entity " + entityTarget.entity() + " is loaded near the player."));
  }

  public synchronized PositionSnapshot positionAt(float partialTick, EntityLocator locator) {
    if (this.target instanceof CameraEntityTarget entityTarget) {
      Optional<PositionSnapshot> located = locator.locate(entityTarget, partialTick);
      located.ifPresent(position -> this.lastKnownPosition = position);
      this.lost = located.isEmpty();
    }

    return this.lastKnownPosition;
  }

  public synchronized PositionSnapshot lastKnownPosition() {
    return this.lastKnownPosition;
  }

  public synchronized boolean isLost() {
    return this.lost;
  }
}
