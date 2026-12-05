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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

public final class WorldCapture {

  private WorldCapture() {}

  public static WorldSnapshot capture(Level level, String levelId, boolean chunksRendered) {
    LevelData levelData = level.getLevelData();
    BlockPos spawnPosition = levelData.getRespawnData().pos();
    return new WorldSnapshot(
        level.dimension().identifier().toString(),
        level.getOverworldClockTime() % WorldSnapshot.TICKS_PER_DAY,
        level.getGameTime(),
        level.isRaining(),
        level.isThundering(),
        difficulty(levelData.getDifficulty()),
        levelData.isHardcore(),
        new BlockPositionSnapshot(spawnPosition.getX(), spawnPosition.getY(), spawnPosition.getZ()),
        levelId,
        chunksRendered);
  }

  private static Difficulty difficulty(net.minecraft.world.Difficulty difficulty) {
    return switch (difficulty) {
      case PEACEFUL -> Difficulty.PEACEFUL;
      case EASY -> Difficulty.EASY;
      case NORMAL -> Difficulty.NORMAL;
      case HARD -> Difficulty.HARD;
    };
  }
}
