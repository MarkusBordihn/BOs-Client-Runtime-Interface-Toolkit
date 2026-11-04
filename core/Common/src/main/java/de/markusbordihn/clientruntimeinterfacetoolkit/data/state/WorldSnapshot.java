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

import java.util.Objects;

public record WorldSnapshot(
    String dimension,
    long dayTime,
    long gameTime,
    boolean raining,
    boolean thundering,
    Difficulty difficulty,
    boolean hardcore,
    BlockPositionSnapshot spawnPosition,
    String levelId,
    boolean chunksRendered) {

  public static final long TICKS_PER_DAY = 24000L;
  public static final long TICKS_PER_SECOND = 20L;

  public long dayTimeSecond() {
    return this.dayTime / TICKS_PER_SECOND;
  }

  public boolean sameEnvironment(WorldSnapshot other) {
    return other != null
        && Objects.equals(this.dimension, other.dimension)
        && this.raining == other.raining
        && this.thundering == other.thundering
        && this.difficulty == other.difficulty
        && this.hardcore == other.hardcore
        && Objects.equals(this.spawnPosition, other.spawnPosition)
        && Objects.equals(this.levelId, other.levelId);
  }
}
