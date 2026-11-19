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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.state;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TargetSnapshotTest {

  private static final int FIRST_COW = 1;
  private static final int SECOND_COW = 2;

  private static TargetSnapshot block(int x, BlockSide side, double distance) {
    return new TargetSnapshot.Block(
        "minecraft:stone", new BlockPositionSnapshot(x, 63, -3), side, distance);
  }

  private static TargetSnapshot entity(int runtimeId, double x) {
    return new TargetSnapshot.Entity(
        "minecraft:cow", runtimeId, new PositionSnapshot(x, 64.0d, -3.5d), 2.1d);
  }

  @Test
  @DisplayName("Every kind reports its own wire name")
  void everyKindReportsItsOwnWireName() {
    Assertions.assertEquals("miss", TargetSnapshot.MISS.kind().wireName());
    Assertions.assertEquals("block", block(10, BlockSide.UP, 3.2d).kind().wireName());
    Assertions.assertEquals("entity", entity(FIRST_COW, 10.5d).kind().wireName());
  }

  @Test
  @DisplayName("A block stays the same target while only the distance changes")
  void blockStaysTheSameTargetWhileOnlyTheDistanceChanges() {
    Assertions.assertTrue(block(10, BlockSide.UP, 3.2d).sameTarget(block(10, BlockSide.UP, 2.4d)));
    Assertions.assertFalse(block(10, BlockSide.UP, 3.2d).sameTarget(block(11, BlockSide.UP, 3.2d)));
    Assertions.assertFalse(
        block(10, BlockSide.UP, 3.2d).sameTarget(block(10, BlockSide.NORTH, 3.2d)));
  }

  @Test
  @DisplayName("A block stays the same target while mining cracks it")
  void blockStaysTheSameTargetWhileMiningCracksIt() {
    TargetSnapshot untouched =
        new TargetSnapshot.Block(
            "minecraft:stone", new BlockPositionSnapshot(10, 63, -3), BlockSide.UP, 3.2d);
    TargetSnapshot cracked =
        new TargetSnapshot.Block(
            "minecraft:stone", new BlockPositionSnapshot(10, 63, -3), BlockSide.UP, 3.2d, 4);

    Assertions.assertTrue(untouched.sameTarget(cracked));
  }

  @Test
  @DisplayName("An entity stays the same target while it moves, another of its type does not")
  void entityStaysTheSameTargetWhileItMoves() {
    Assertions.assertTrue(entity(FIRST_COW, 10.5d).sameTarget(entity(FIRST_COW, 11.5d)));
    Assertions.assertFalse(entity(FIRST_COW, 10.5d).sameTarget(entity(SECOND_COW, 10.5d)));
  }

  @Test
  @DisplayName("Kinds are never the same target as each other")
  void kindsAreNeverTheSameTargetAsEachOther() {
    Assertions.assertFalse(TargetSnapshot.MISS.sameTarget(block(10, BlockSide.UP, 3.2d)));
    Assertions.assertFalse(block(10, BlockSide.UP, 3.2d).sameTarget(TargetSnapshot.MISS));
    Assertions.assertFalse(block(10, BlockSide.UP, 3.2d).sameTarget(entity(FIRST_COW, 10.5d)));
    Assertions.assertTrue(TargetSnapshot.MISS.sameTarget(new TargetSnapshot.Miss()));
  }
}
