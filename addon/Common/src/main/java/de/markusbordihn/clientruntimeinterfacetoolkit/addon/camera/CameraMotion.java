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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;

public sealed interface CameraMotion {

  static CameraMotion of(CameraPath path) {
    return new AlongKeyframes(path);
  }

  static CameraMotion of(CameraMove move) {
    return new AroundTarget(move);
  }

  int totalTicks();

  CameraTarget lookAt();

  CameraPlacement placementAt(double elapsedTicks, PositionSnapshot lookAtPosition);

  record AlongKeyframes(CameraPath path) implements CameraMotion {

    @Override
    public int totalTicks() {
      return this.path.totalTicks();
    }

    @Override
    public CameraTarget lookAt() {
      return this.path.lookAt();
    }

    @Override
    public CameraPlacement placementAt(double elapsedTicks, PositionSnapshot lookAtPosition) {
      return CameraPathSampler.sample(this.path, elapsedTicks, lookAtPosition);
    }
  }

  record AroundTarget(CameraMove move) implements CameraMotion {

    @Override
    public int totalTicks() {
      return this.move.totalTicks();
    }

    @Override
    public CameraTarget lookAt() {
      return this.move.lookAt();
    }

    @Override
    public CameraPlacement placementAt(double elapsedTicks, PositionSnapshot lookAtPosition) {
      return CameraMoveSampler.sample(this.move, elapsedTicks, lookAtPosition);
    }
  }
}
