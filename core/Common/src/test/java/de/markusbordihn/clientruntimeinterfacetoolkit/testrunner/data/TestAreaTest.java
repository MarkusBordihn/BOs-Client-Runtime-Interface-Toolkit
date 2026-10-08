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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TestAreaTest {

  private static Set<String> blocksOf(List<TestArea> slabs) {
    Set<String> blocks = new HashSet<>();
    for (TestArea slab : slabs) {
      Set<String> slabBlocks = new HashSet<>();
      for (int x = slab.minX(); x <= slab.maxX(); x++) {
        for (int y = slab.minY(); y <= slab.maxY(); y++) {
          for (int z = slab.minZ(); z <= slab.maxZ(); z++) {
            slabBlocks.add(x + "," + y + "," + z);
            Assertions.assertTrue(blocks.add(x + "," + y + "," + z), "Overlapping slabs");
          }
        }
      }
      Assertions.assertTrue(slabBlocks.size() <= TestArea.MAX_BLOCKS_PER_FILL);
    }

    return blocks;
  }

  @Test
  @DisplayName("Corners in any order describe the same area")
  void cornersInAnyOrder() {
    Assertions.assertEquals(new TestArea(-2, 60, -5, 4, 70, 3), new TestArea(4, 60, 3, -2, 70, -5));
  }

  @Test
  @DisplayName("Scene coordinates count from the minimum corner, whatever corner came first")
  void sceneCoordinatesCountFromTheMinimumCorner() {
    TestArea area = TestArea.between(12, 70, -3, 4, 64, 5);

    Assertions.assertEquals(new BlockPosition(6, 65, -1), area.blockAt(2, 1, 2));
    Assertions.assertEquals(new Position(6.5d, 65.0d, -0.5d), area.positionAt(2.5d, 1.0d, 2.5d));
  }

  @Test
  @DisplayName("Scene coordinates may lie outside the area")
  void sceneCoordinatesMayLieOutsideTheArea() {
    TestArea area = TestArea.between(0, 64, 0, 3, 64, 3);

    Assertions.assertEquals(new BlockPosition(-1, 65, 4), area.blockAt(-1, 1, 4));
  }

  @Test
  @DisplayName("An area within the fill limit stays one slab")
  void smallAreaStaysOneSlab() {
    TestArea area = TestArea.between(0, 64, 0, 31, 95, 31);

    Assertions.assertEquals(List.of(area), area.slabs());
  }

  @Test
  @DisplayName("A large area splits into slabs within the fill limit that cover it exactly")
  void largeAreaSplitsIntoSlabs() {
    TestArea area = TestArea.between(-20, 0, -20, 19, 40, 19);

    List<TestArea> slabs = area.slabs();

    Assertions.assertTrue(slabs.size() > 1);
    Assertions.assertEquals(40 * 41 * 40, blocksOf(slabs).size());
  }

  @Test
  @DisplayName("A floor wider than the fill limit splits into strips")
  void wideFloorSplitsIntoStrips() {
    TestArea area = TestArea.between(0, 64, 0, 299, 64, 199);

    Assertions.assertEquals(300 * 200, blocksOf(area.slabs()).size());
  }
}
