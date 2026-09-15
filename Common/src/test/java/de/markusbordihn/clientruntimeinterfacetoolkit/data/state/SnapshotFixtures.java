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
        containerScreen(),
        window(),
        cursor());
  }

  public static RuntimeSnapshot atMenu() {
    return new RuntimeSnapshot(
        SEQUENCE,
        CAPTURED_AT,
        null,
        ConnectionMode.MENU,
        null,
        null,
        titleScreen(),
        window(),
        cursor());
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
        screen,
        window(),
        cursor());
  }

  public static PlayerSnapshot player(
      PositionSnapshot position, VitalsSnapshot vitals, MovementSnapshot movement) {
    return new PlayerSnapshot(
        position,
        new RotationSnapshot(90.0f, -12.5f),
        vitals,
        movement,
        "minecraft:overworld",
        GameMode.SURVIVAL);
  }

  public static ScreenSnapshot containerScreen() {
    return new ScreenSnapshot(
        true,
        "net.minecraft.client.gui.screens.inventory.InventoryScreen",
        "minecraft:inventory",
        "Crafting",
        "container.crafting",
        false,
        true);
  }

  public static ScreenSnapshot titleScreen() {
    return new ScreenSnapshot(
        true,
        "net.minecraft.client.gui.screens.TitleScreen",
        "minecraft:title",
        "Minecraft",
        null,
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
        new VitalsSnapshot(18.0f, 20.0f, 0.0f, 17, 4),
        new MovementSnapshot(true, false, false, false, true),
        "minecraft:overworld",
        GameMode.SURVIVAL);
  }

  public static HotbarSnapshot hotbar() {
    List<ItemStackSnapshot> slots = new ArrayList<>(HotbarSnapshot.SLOT_COUNT);
    slots.add(new ItemStackSnapshot(0, "minecraft:stone_sword", 1, "Stone Sword", 12, 131));
    for (int slot = 1; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }

    return new HotbarSnapshot(2, slots);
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
