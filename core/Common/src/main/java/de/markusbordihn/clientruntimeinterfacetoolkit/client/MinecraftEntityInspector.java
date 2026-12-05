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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityBoundsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

public final class MinecraftEntityInspector {

  private static final double DISTANCE_PRECISION = 1000.0d;

  private MinecraftEntityInspector() {}

  public static EntityListSnapshot inspect(EntityQuery query) {
    Minecraft minecraft = Minecraft.getInstance();
    ClientLevel level = minecraft.level;
    LocalPlayer player = minecraft.player;
    if (level == null || player == null) {
      return EntityListSnapshot.NO_WORLD;
    }

    List<EntitySnapshot> candidates =
        level
            .getEntities(
                (Entity) null,
                player.getBoundingBox().inflate(query.radius()),
                MinecraftEntityInspector::isNoPlayer)
            .stream()
            .map(entity -> describe(entity, player))
            .toList();

    return EntityInspector.nearest(candidates, query);
  }

  private static boolean isNoPlayer(Entity entity) {
    return !(entity instanceof Player);
  }

  private static EntityBoundsSnapshot boundsOf(AABB box) {
    return new EntityBoundsSnapshot(
        new PositionSnapshot(box.minX, box.minY, box.minZ),
        new PositionSnapshot(box.maxX, box.maxY, box.maxZ));
  }

  private static String vehicleOf(Entity entity) {
    Entity vehicle = entity.getVehicle();
    return vehicle == null ? null : vehicle.getUUID().toString();
  }

  private static EntitySnapshot describe(Entity entity, LocalPlayer player) {
    LivingEntity living = entity instanceof LivingEntity livingEntity ? livingEntity : null;
    return new EntitySnapshot(
        entity.getUUID().toString(),
        BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(),
        entity.hasCustomName() ? entity.getCustomName().getString() : null,
        entity.isCustomNameVisible(),
        new PositionSnapshot(entity.getX(), entity.getY(), entity.getZ()),
        new RotationSnapshot(entity.getYRot(), entity.getXRot()),
        entity.getYHeadRot(),
        boundsOf(entity.getBoundingBox()),
        entity.getEyeHeight(),
        entity.getPose().name().toLowerCase(Locale.ROOT),
        entity.isInvisible(),
        entity.isOnFire(),
        living == null ? null : Float.valueOf(living.getHealth()),
        living == null ? null : Float.valueOf(living.getMaxHealth()),
        vehicleOf(entity),
        entity.getPassengers().stream().map(passenger -> passenger.getUUID().toString()).toList(),
        Math.round(entity.distanceTo(player) * DISTANCE_PRECISION) / DISTANCE_PRECISION,
        isTargeted(entity));
  }

  private static boolean isTargeted(Entity entity) {
    return Minecraft.getInstance().hitResult instanceof EntityHitResult entityHitResult
        && entityHitResult.getEntity() == entity;
  }
}
