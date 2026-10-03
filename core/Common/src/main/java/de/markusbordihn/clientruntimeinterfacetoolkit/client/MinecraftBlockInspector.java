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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class MinecraftBlockInspector {

  private MinecraftBlockInspector() {}

  public static BlockStateSnapshot inspect(BlockPositionSnapshot position) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    LocalPlayer player = minecraft.player;
    if (level == null || player == null) {
      return BlockStateSnapshot.unavailable(position, BlockAvailability.NO_WORLD);
    }

    if (!BlockInspector.withinRange(player.getX(), player.getY(), player.getZ(), position)) {
      return BlockStateSnapshot.unavailable(position, BlockAvailability.OUT_OF_RANGE);
    }

    BlockPos blockPos = new BlockPos(position.x(), position.y(), position.z());
    if (!level.isLoaded(blockPos)) {
      return BlockStateSnapshot.unavailable(position, BlockAvailability.UNLOADED);
    }

    BlockState state = level.getBlockState(blockPos);
    Map<String, String> properties = new HashMap<>();
    for (Property<?> property : state.getProperties()) {
      properties.put(property.getName(), valueName(state, property));
    }

    return new BlockStateSnapshot(
        position,
        BlockAvailability.LOADED,
        BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),
        properties);
  }

  private static <T extends Comparable<T>> String valueName(
      BlockState state, Property<T> property) {
    return property.getName(state.getValue(property));
  }
}
