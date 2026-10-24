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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.ArrayList;
import java.util.List;

public final class SightLine {

  private SightLine() {}

  public static List<BlockPositionSnapshot> blocksBeforeTargetBlock(
      PositionSnapshot eye, PositionSnapshot target) {
    Axis xAxis = new Axis(eye.x(), target.x());
    Axis yAxis = new Axis(eye.y(), target.y());
    Axis zAxis = new Axis(eye.z(), target.z());
    List<BlockPositionSnapshot> blocks = new ArrayList<>();
    while (!xAxis.reachedEnd() || !yAxis.reachedEnd() || !zAxis.reachedEnd()) {
      blocks.add(new BlockPositionSnapshot(xAxis.block, yAxis.block, zAxis.block));
      Axis nextAxis = xAxis;
      if (yAxis.boundaryProgress < nextAxis.boundaryProgress) {
        nextAxis = yAxis;
      }
      if (zAxis.boundaryProgress < nextAxis.boundaryProgress) {
        nextAxis = zAxis;
      }
      if (nextAxis.boundaryProgress > 1.0d) {
        break;
      }

      nextAxis.step();
    }

    return blocks;
  }

  private static final class Axis {

    private final int endBlock;
    private final int direction;
    private final double progressPerBlock;
    private int block;
    private double boundaryProgress;

    private Axis(double from, double to) {
      this.block = (int) Math.floor(from);
      this.endBlock = (int) Math.floor(to);
      double distance = to - from;
      this.direction = (int) Math.signum(distance);
      if (this.direction == 0) {
        this.progressPerBlock = Double.POSITIVE_INFINITY;
        this.boundaryProgress = Double.POSITIVE_INFINITY;
        return;
      }

      this.progressPerBlock = 1.0d / Math.abs(distance);
      double firstBoundary = this.direction > 0 ? this.block + 1.0d : this.block;
      this.boundaryProgress = Math.abs(firstBoundary - from) * this.progressPerBlock;
    }

    private boolean reachedEnd() {
      return this.block == this.endBlock;
    }

    private void step() {
      this.block += this.direction;
      this.boundaryProgress += this.progressPerBlock;
    }
  }
}
