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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@FunctionalInterface
public interface BlockInspector {

  double MAXIMUM_DISTANCE = 64.0d;

  static boolean withinRange(
      double playerX, double playerY, double playerZ, BlockPositionSnapshot position) {
    double deltaX = position.x() + 0.5d - playerX;
    double deltaY = position.y() + 0.5d - playerY;
    double deltaZ = position.z() + 0.5d - playerZ;

    return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ
        <= MAXIMUM_DISTANCE * MAXIMUM_DISTANCE;
  }

  BlockStateSnapshot inspect(BlockPositionSnapshot position);

  default Map<BlockPositionSnapshot, BlockStateSnapshot> inspectAll(
      Set<BlockPositionSnapshot> positions) {
    Map<BlockPositionSnapshot, BlockStateSnapshot> blocks = new HashMap<>();
    for (BlockPositionSnapshot position : positions) {
      blocks.put(position, this.inspect(position));
    }

    return blocks;
  }
}
