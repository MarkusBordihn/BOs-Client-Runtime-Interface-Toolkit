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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SnapshotFixtures {

  public static final long SEQUENCE = 4711L;
  public static final Instant CAPTURED_AT = Instant.parse("2026-09-12T12:34:56.120Z");
  public static final long GAME_TICK = 88213L;
  public static final String PROFILE_NAME = "Steve";
  public static final UUID PROFILE_UUID = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
  public static final String SKIN_URL = "https://textures.minecraft.net/texture/1a2b3c";
  public static final String CAPE_URL = "https://textures.minecraft.net/texture/4d5e6f";

  private SnapshotFixtures() {}

  public static RuntimeSnapshot inWorld() {
    return new RuntimeSnapshot(
        SEQUENCE,
        CAPTURED_AT,
        GAME_TICK,
        ConnectionMode.SINGLEPLAYER,
        player(),
        hotbar(),
        inventory(),
        blockTarget(),
        world(),
        containerScreen(),
        window(),
        cursor(),
        PresentationSnapshot.DEFAULT);
  }

  public static RuntimeSnapshot inWorldLookingAt(TargetSnapshot target) {
    return inWorld().withWorldState(inventory(), target, world());
  }

  public static RuntimeSnapshot atMenu() {
    return new RuntimeSnapshot(
        SEQUENCE,
        CAPTURED_AT,
        null,
        ConnectionMode.MENU,
        null,
        null,
        null,
        null,
        null,
        titleScreen(),
        window(),
        cursor(),
        PresentationSnapshot.DEFAULT);
  }

  public static RuntimeSnapshot snapshot(
      long sequence,
      ConnectionMode connectionMode,
      PlayerSnapshot player,
      HotbarSnapshot hotbar,
      ScreenSnapshot screen) {
    return new RuntimeSnapshot(
        sequence,
        CAPTURED_AT,
        connectionMode.hasWorld() ? GAME_TICK : null,
        connectionMode,
        player,
        hotbar,
        null,
        null,
        null,
        screen,
        window(),
        cursor(),
        PresentationSnapshot.DEFAULT);
  }

  public static PlayerSnapshot player(
      PositionSnapshot position, VitalsSnapshot vitals, MovementSnapshot movement) {
    return new PlayerSnapshot(
        position,
        new RotationSnapshot(90.0f, -12.5f),
        vitals,
        movement,
        "minecraft:overworld",
        GameMode.SURVIVAL,
        false,
        List.of(),
        ShoulderEntitiesSnapshot.EMPTY);
  }

  public static ScreenSnapshot containerScreen() {
    return new ScreenSnapshot(
        true,
        "net.minecraft.client.gui.screens.inventory.InventoryScreen",
        List.of(
            "net.minecraft.client.gui.screens.inventory.InventoryScreen",
            "net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen",
            "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen"),
        "minecraft:inventory",
        "Crafting",
        "container.crafting",
        false,
        true,
        false);
  }

  public static ScreenSnapshot titleScreen() {
    return new ScreenSnapshot(
        true,
        "net.minecraft.client.gui.screens.TitleScreen",
        List.of("net.minecraft.client.gui.screens.TitleScreen"),
        "minecraft:title",
        "Minecraft",
        null,
        false,
        false,
        false);
  }

  public static WindowSnapshot window() {
    return new WindowSnapshot(1920, 1080, 3, 640, 360, true, false, false);
  }

  public static CursorSnapshot cursor() {
    return new CursorSnapshot(320.0d, 180.5d, CoordinateSpace.GUI);
  }

  public static PlayerSnapshot player() {
    return new PlayerSnapshot(
        new PositionSnapshot(12.5, 64.0, -7.25),
        new RotationSnapshot(90.0f, -12.5f),
        new VitalsSnapshot(18.0f, 20.0f, 0.0f, 17, 4, 300, 300),
        new MovementSnapshot(
            true, false, false, false, true, false, false, false, PlayerPose.STANDING),
        "minecraft:overworld",
        GameMode.SURVIVAL,
        false,
        List.of(new EffectSnapshot("minecraft:speed", 1, 600)),
        new ShoulderEntitiesSnapshot("minecraft:parrot", null));
  }

  public static HotbarSnapshot hotbar() {
    List<ItemStackSnapshot> slots = new ArrayList<>(HotbarSnapshot.SLOT_COUNT);
    slots.add(new ItemStackSnapshot(0, "minecraft:stone_sword", 1, "Stone Sword", 12, 131));
    for (int slot = 1; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }

    return new HotbarSnapshot(2, slots);
  }

  public static InventorySnapshot inventory() {
    List<ItemStackSnapshot> slots = new ArrayList<>(InventorySnapshot.SLOT_COUNT);
    for (int slot = 0; slot < InventorySnapshot.SLOT_COUNT; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }
    slots.set(0, new ItemStackSnapshot(0, "minecraft:stone_sword", 1, "Stone Sword", 12, 131));
    slots.set(13, new ItemStackSnapshot(13, "minecraft:cobblestone", 42, "Cobblestone", 0, 0));
    slots.set(
        InventorySnapshot.FIRST_ARMOR_SLOT,
        new ItemStackSnapshot(
            InventorySnapshot.FIRST_ARMOR_SLOT,
            "minecraft:leather_boots",
            1,
            "Leather Boots",
            3,
            65));
    slots.set(
        InventorySnapshot.OFFHAND_SLOT,
        new ItemStackSnapshot(
            InventorySnapshot.OFFHAND_SLOT, "minecraft:shield", 1, "Shield", 0, 336));

    return new InventorySnapshot(2, slots, ItemStackSnapshot.empty(InventorySnapshot.CURSOR_SLOT));
  }

  public static InventorySnapshot fullInventory() {
    List<ItemStackSnapshot> slots = new ArrayList<>(InventorySnapshot.SLOT_COUNT);
    for (int slot = 0; slot < InventorySnapshot.SLOT_COUNT; slot++) {
      slots.add(packedSlot(slot));
    }

    return new InventorySnapshot(2, slots, packedSlot(InventorySnapshot.CURSOR_SLOT));
  }

  private static ItemStackSnapshot packedSlot(int slot) {
    return new ItemStackSnapshot(
        slot, "minecraft:netherite_chestplate", 64, "Netherite Chestplate", 407, 592);
  }

  public static TargetSnapshot blockTarget() {
    return new TargetSnapshot.Block(
        "minecraft:stone", new BlockPositionSnapshot(10, 63, -3), BlockSide.UP, 3.2d);
  }

  public static TargetSnapshot entityTarget() {
    return new TargetSnapshot.Entity(
        "minecraft:cow", 42, new PositionSnapshot(10.5d, 64.0d, -3.5d), 2.1d);
  }

  public static EntitySnapshot entity(String uuid, String type, double distance) {
    return entity(uuid, type, distance, false, null);
  }

  public static EntitySnapshot entity(
      String uuid, String type, double distance, boolean onFire, String vehicle) {
    return entity(uuid, type, null, distance, onFire, vehicle);
  }

  public static EntitySnapshot namedEntity(
      String uuid, String type, String customName, double distance) {
    return entity(uuid, type, customName, distance, false, null);
  }

  public static EntitySnapshot targetedEntityWithoutHealth(
      String uuid, String type, double distance) {
    EntitySnapshot entity = entity(uuid, type, distance);
    return new EntitySnapshot(
        entity.uuid(),
        entity.type(),
        entity.customName(),
        entity.customNameVisible(),
        entity.position(),
        entity.rotation(),
        entity.headYaw(),
        entity.boundingBox(),
        entity.eyeHeight(),
        entity.pose(),
        entity.invisible(),
        entity.onFire(),
        null,
        null,
        entity.vehicle(),
        entity.passengers(),
        entity.distance(),
        true);
  }

  private static EntitySnapshot entity(
      String uuid,
      String type,
      String customName,
      double distance,
      boolean onFire,
      String vehicle) {
    return new EntitySnapshot(
        uuid,
        type,
        customName,
        false,
        new PositionSnapshot(distance, 64.0d, 0.0d),
        new RotationSnapshot(90.0f, 0.0f),
        45.0f,
        new EntityBoundsSnapshot(
            new PositionSnapshot(distance - 0.3d, 64.0d, -0.3d),
            new PositionSnapshot(distance + 0.3d, 65.95d, 0.3d)),
        1.62d,
        "standing",
        false,
        onFire,
        12.5f,
        20.0f,
        vehicle,
        List.of(),
        distance,
        false);
  }

  public static WorldSnapshot world() {
    return new WorldSnapshot(
        "minecraft:overworld",
        6000L,
        90000L,
        false,
        false,
        Difficulty.NORMAL,
        false,
        new BlockPositionSnapshot(0, 64, 0),
        "New World",
        true);
  }

  public static ProfileSource profileSource() {
    return new ProfileSource(PROFILE_NAME, PROFILE_UUID, null);
  }

  public static ProfileSnapshot profile() {
    return new ProfileSnapshot(
        PROFILE_NAME,
        PROFILE_UUID,
        new SkinSnapshot(SKIN_URL, SkinModel.SLIM),
        new CapeSnapshot(CAPE_URL),
        false);
  }

  public static ProfileSnapshot pendingProfile() {
    return ProfileSnapshot.pending(PROFILE_NAME, PROFILE_UUID);
  }
}
