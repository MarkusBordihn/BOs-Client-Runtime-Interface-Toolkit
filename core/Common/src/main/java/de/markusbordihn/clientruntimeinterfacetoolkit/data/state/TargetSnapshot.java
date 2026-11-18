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

public sealed interface TargetSnapshot {

  TargetSnapshot MISS = new Miss();

  TargetKind kind();

  boolean sameTarget(TargetSnapshot other);

  record Miss() implements TargetSnapshot {

    @Override
    public TargetKind kind() {
      return TargetKind.MISS;
    }

    @Override
    public boolean sameTarget(TargetSnapshot other) {
      return other instanceof Miss;
    }
  }

  record Block(
      String id, BlockPositionSnapshot position, BlockSide side, double distance, int destroyStage)
      implements TargetSnapshot {

    public static final int NOT_DESTROYING = -1;

    public Block {
      Objects.requireNonNull(id, "id");
      Objects.requireNonNull(position, "position");
      Objects.requireNonNull(side, "side");
    }

    public Block(String id, BlockPositionSnapshot position, BlockSide side, double distance) {
      this(id, position, side, distance, NOT_DESTROYING);
    }

    @Override
    public TargetKind kind() {
      return TargetKind.BLOCK;
    }

    @Override
    public boolean sameTarget(TargetSnapshot other) {
      return other instanceof Block block
          && this.id.equals(block.id)
          && this.position.equals(block.position)
          && this.side == block.side;
    }
  }

  record Entity(String id, int runtimeId, PositionSnapshot position, double distance)
      implements TargetSnapshot {

    public Entity {
      Objects.requireNonNull(id, "id");
      Objects.requireNonNull(position, "position");
    }

    @Override
    public TargetKind kind() {
      return TargetKind.ENTITY;
    }

    @Override
    public boolean sameTarget(TargetSnapshot other) {
      return other instanceof Entity entity && this.runtimeId == entity.runtimeId;
    }
  }
}
