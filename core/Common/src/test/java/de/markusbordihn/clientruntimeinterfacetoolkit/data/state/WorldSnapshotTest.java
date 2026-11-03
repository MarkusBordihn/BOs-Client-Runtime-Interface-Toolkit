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

class WorldSnapshotTest {

  private static WorldSnapshot world(long dayTime, boolean raining, Difficulty difficulty) {
    return new WorldSnapshot(
        "minecraft:overworld",
        dayTime,
        90000L,
        raining,
        false,
        difficulty,
        false,
        new BlockPositionSnapshot(0, 64, 0),
        "New World",
        true);
  }

  @Test
  @DisplayName("The game second is the day time divided by twenty ticks")
  void gameSecondIsTheDayTimeDividedByTwentyTicks() {
    Assertions.assertEquals(0L, world(0L, false, Difficulty.NORMAL).dayTimeSecond());
    Assertions.assertEquals(300L, world(6000L, false, Difficulty.NORMAL).dayTimeSecond());
    Assertions.assertEquals(300L, world(6019L, false, Difficulty.NORMAL).dayTimeSecond());
    Assertions.assertEquals(301L, world(6020L, false, Difficulty.NORMAL).dayTimeSecond());
  }

  @Test
  @DisplayName("Passing time alone leaves the environment unchanged")
  void passingTimeLeavesTheEnvironmentUnchanged() {
    Assertions.assertTrue(
        world(6000L, false, Difficulty.NORMAL)
            .sameEnvironment(world(18000L, false, Difficulty.NORMAL)));
  }

  @Test
  @DisplayName("Weather and difficulty change the environment")
  void weatherAndDifficultyChangeTheEnvironment() {
    Assertions.assertFalse(
        world(6000L, false, Difficulty.NORMAL)
            .sameEnvironment(world(6000L, true, Difficulty.NORMAL)));
    Assertions.assertFalse(
        world(6000L, false, Difficulty.NORMAL)
            .sameEnvironment(world(6000L, false, Difficulty.HARD)));
    Assertions.assertFalse(world(6000L, false, Difficulty.NORMAL).sameEnvironment(null));
  }
}
