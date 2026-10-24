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
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SightLineTest {

  private static final PositionSnapshot EYE = new PositionSnapshot(0.5, 64.5, 0.5);

  private static BlockPositionSnapshot blockAt(int x, int z) {
    return new BlockPositionSnapshot(x, 64, z);
  }

  @Test
  @DisplayName("A straight line lists every block in a row up to the target block")
  void aStraightLineListsEveryBlockInARow() {
    Assertions.assertEquals(
        List.of(blockAt(0, 0), blockAt(1, 0), blockAt(2, 0), blockAt(3, 0)),
        SightLine.blocksBeforeTargetBlock(EYE, new PositionSnapshot(4.5, 64.5, 0.5)));
  }

  @Test
  @DisplayName("A line towards negative coordinates counts down past zero")
  void aLineTowardsNegativeCoordinatesCountsDown() {
    Assertions.assertEquals(
        List.of(blockAt(0, 0), blockAt(-1, 0), blockAt(-2, 0)),
        SightLine.blocksBeforeTargetBlock(EYE, new PositionSnapshot(-2.5, 64.5, 0.5)));
  }

  @Test
  @DisplayName("A diagonal line lists each block it crosses, in order")
  void aDiagonalLineListsEachCrossedBlock() {
    Assertions.assertEquals(
        List.of(blockAt(0, 0), blockAt(1, 0), blockAt(1, 1)),
        SightLine.blocksBeforeTargetBlock(EYE, new PositionSnapshot(2.5, 64.5, 1.5)));
  }

  @Test
  @DisplayName("Eye and target in the same block list nothing")
  void eyeAndTargetInTheSameBlockListNothing() {
    Assertions.assertEquals(
        List.of(), SightLine.blocksBeforeTargetBlock(EYE, new PositionSnapshot(0.9, 64.1, 0.2)));
  }
}
