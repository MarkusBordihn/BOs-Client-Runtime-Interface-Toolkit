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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class TargetCapture {

  private static final double DISTANCE_PRECISION = 1000.0d;

  private TargetCapture() {}

  public static TargetSnapshot capture(
      Level level, HitResult hitResult, Vec3 eyePosition, int destroyStage) {
    if (hitResult == null || hitResult.getType() == HitResult.Type.MISS) {
      return TargetSnapshot.MISS;
    }

    if (hitResult instanceof BlockHitResult blockHitResult) {
      return captureBlock(level, blockHitResult, eyePosition, destroyStage);
    }

    if (hitResult instanceof EntityHitResult entityHitResult) {
      return captureEntity(entityHitResult, eyePosition);
    }

    return TargetSnapshot.MISS;
  }

  @SuppressWarnings("deprecation")
  private static TargetSnapshot captureBlock(
      Level level, BlockHitResult blockHitResult, Vec3 eyePosition, int destroyStage) {
    BlockPos blockPos = blockHitResult.getBlockPos();
    return new TargetSnapshot.Block(
        BuiltInRegistries.BLOCK.getKey(level.getBlockState(blockPos).getBlock()).toString(),
        new BlockPositionSnapshot(blockPos.getX(), blockPos.getY(), blockPos.getZ()),
        blockSide(blockHitResult.getDirection()),
        distance(eyePosition, blockHitResult.getLocation()),
        destroyStage);
  }

  private static TargetSnapshot captureEntity(EntityHitResult entityHitResult, Vec3 eyePosition) {
    Entity entity = entityHitResult.getEntity();
    return new TargetSnapshot.Entity(
        BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(),
        entity.getId(),
        new PositionSnapshot(entity.getX(), entity.getY(), entity.getZ()),
        distance(eyePosition, entityHitResult.getLocation()));
  }

  private static BlockSide blockSide(Direction direction) {
    return switch (direction) {
      case DOWN -> BlockSide.DOWN;
      case UP -> BlockSide.UP;
      case NORTH -> BlockSide.NORTH;
      case SOUTH -> BlockSide.SOUTH;
      case WEST -> BlockSide.WEST;
      case EAST -> BlockSide.EAST;
    };
  }

  private static double distance(Vec3 eyePosition, Vec3 location) {
    return Math.round(eyePosition.distanceTo(location) * DISTANCE_PRECISION) / DISTANCE_PRECISION;
  }
}
