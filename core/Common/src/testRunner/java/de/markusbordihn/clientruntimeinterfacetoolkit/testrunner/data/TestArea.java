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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import java.util.ArrayList;
import java.util.List;

public record TestArea(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

  // The block limit of the vanilla /fill command, which control.world.fill enforces as well.
  public static final int MAX_BLOCKS_PER_FILL = 32768;

  public TestArea {
    int cornerX = minX;
    int cornerY = minY;
    int cornerZ = minZ;
    minX = Math.min(cornerX, maxX);
    minY = Math.min(cornerY, maxY);
    minZ = Math.min(cornerZ, maxZ);
    maxX = Math.max(cornerX, maxX);
    maxY = Math.max(cornerY, maxY);
    maxZ = Math.max(cornerZ, maxZ);
  }

  public static TestArea between(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
    return new TestArea(fromX, fromY, fromZ, toX, toY, toZ);
  }

  public static TestArea between(BlockPosition from, BlockPosition to) {
    return new TestArea(
        Math.toIntExact(from.x()),
        Math.toIntExact(from.y()),
        Math.toIntExact(from.z()),
        Math.toIntExact(to.x()),
        Math.toIntExact(to.y()),
        Math.toIntExact(to.z()));
  }

  public static TestArea block(int x, int y, int z) {
    return new TestArea(x, y, z, x, y, z);
  }

  // Plain int arithmetic suffices, Minecraft keeps block coordinates within +-30,000,000.
  private static int span(int min, int max) {
    return max - min + 1;
  }

  private static int lastOf(int start, int step, int max) {
    return Math.min(start + step - 1, max);
  }

  public BlockPosition blockAt(int fromMinX, int fromMinY, int fromMinZ) {
    return new BlockPosition(
        this.minX + (long) fromMinX, this.minY + (long) fromMinY, this.minZ + (long) fromMinZ);
  }

  public Position positionAt(double fromMinX, double fromMinY, double fromMinZ) {
    return new Position(this.minX + fromMinX, this.minY + fromMinY, this.minZ + fromMinZ);
  }

  public List<TestArea> slabs() {
    int stripDepth = Math.min(span(this.minZ, this.maxZ), MAX_BLOCKS_PER_FILL);
    int stripWidth = Math.min(span(this.minX, this.maxX), MAX_BLOCKS_PER_FILL / stripDepth);
    int slabHeight =
        Math.min(span(this.minY, this.maxY), MAX_BLOCKS_PER_FILL / (stripWidth * stripDepth));
    List<TestArea> slabs = new ArrayList<>();
    for (int y = this.minY; y <= this.maxY; y += slabHeight) {
      for (int x = this.minX; x <= this.maxX; x += stripWidth) {
        for (int z = this.minZ; z <= this.maxZ; z += stripDepth) {
          slabs.add(
              new TestArea(
                  x,
                  y,
                  z,
                  lastOf(x, stripWidth, this.maxX),
                  lastOf(y, slabHeight, this.maxY),
                  lastOf(z, stripDepth, this.maxZ)));
        }
      }
    }

    return slabs;
  }
}
