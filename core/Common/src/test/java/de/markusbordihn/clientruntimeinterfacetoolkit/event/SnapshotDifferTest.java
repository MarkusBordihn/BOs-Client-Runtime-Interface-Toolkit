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

package de.markusbordihn.clientruntimeinterfacetoolkit.event;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.MovementSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerPose;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SnapshotDifferTest {

  private static final VitalsSnapshot VITALS =
      new VitalsSnapshot(18.0f, 20.0f, 0.0f, 17, 4, 300, 300);

  @Test
  @DisplayName("Identical snapshots produce no event")
  void identicalSnapshotsProduceNoEvent() {
    Assertions.assertTrue(
        SnapshotDiffer.diff(SnapshotFixtures.inWorld(), SnapshotFixtures.inWorld()).isEmpty());
  }

  @Test
  @DisplayName("Entering a world reports every family once")
  void enteringWorldReportsEveryFamily() {
    List<ToolkitEvent> events =
        SnapshotDiffer.diff(SnapshotFixtures.atMenu(), SnapshotFixtures.inWorld());

    Assertions.assertEquals(
        List.of(
            EventName.LIFECYCLE_WORLD_LOADED,
            EventName.SCREEN_CHANGED,
            EventName.PLAYER_MOVEMENT_CHANGED,
            EventName.PLAYER_HEALTH_CHANGED,
            EventName.HOTBAR_CHANGED,
            EventName.INVENTORY_CHANGED,
            EventName.TARGET_CHANGED,
            EventName.WORLD_CHANGED,
            EventName.WORLD_TIME_CHANGED),
        events.stream().map(ToolkitEvent::name).toList());
  }

  @Test
  @DisplayName("Leaving a world reports the unload without a game tick")
  void leavingWorldReportsUnload() {
    ToolkitEvent event =
        SnapshotDiffer.diff(SnapshotFixtures.inWorld(), SnapshotFixtures.atMenu()).get(0);

    Assertions.assertEquals(EventFamily.LIFECYCLE, event.family());
    Assertions.assertEquals(EventName.LIFECYCLE_WORLD_UNLOADED, event.name());
    Assertions.assertEquals(
        ConnectionMode.MENU.name(), event.data().get("connectionMode").getAsString());
    Assertions.assertNull(event.gameTick());
  }

  @Test
  @DisplayName("Only a closing resource loading overlay reports reloaded resources")
  void closingLoadingOverlayReportsReloadedResources() {
    ScreenSnapshot titleScreen = SnapshotFixtures.titleScreen();
    RuntimeSnapshot loading =
        SnapshotFixtures.snapshot(
            1L, ConnectionMode.MENU, null, null, titleScreen.withLoadingOverlay(true));
    RuntimeSnapshot loaded =
        SnapshotFixtures.snapshot(2L, ConnectionMode.MENU, null, null, titleScreen);

    Assertions.assertEquals(
        List.of(EventName.LIFECYCLE_RESOURCES_RELOADED, EventName.SCREEN_CHANGED),
        SnapshotDiffer.diff(loading, loaded).stream().map(ToolkitEvent::name).toList());
    Assertions.assertEquals(
        List.of(EventName.SCREEN_CHANGED),
        SnapshotDiffer.diff(loaded, loading).stream().map(ToolkitEvent::name).toList());
    Assertions.assertTrue(SnapshotDiffer.diff(loading, loading).isEmpty());
  }

  @Test
  @DisplayName("A screen change carries the screen before and after")
  void screenChangeCarriesBothScreens() {
    ToolkitEvent event =
        this.single(
            SnapshotDiffer.diff(
                this.walking(1L, 10.0, true),
                SnapshotFixtures.snapshot(
                    2L,
                    ConnectionMode.SINGLEPLAYER,
                    SnapshotFixtures.player(this.position(10.0), VITALS, this.movement(true)),
                    SnapshotFixtures.hotbar(),
                    SnapshotFixtures.titleScreen())));

    Assertions.assertEquals(EventFamily.SCREEN, event.family());
    Assertions.assertEquals(
        SnapshotFixtures.containerScreen().id(),
        event.data().getAsJsonObject("from").get("id").getAsString());
    Assertions.assertEquals(
        SnapshotFixtures.titleScreen().id(),
        event.data().getAsJsonObject("to").get("id").getAsString());
  }

  @Test
  @DisplayName("Only continued movement is coalescable")
  void onlyContinuedMovementIsCoalescable() {
    Assertions.assertFalse(
        this.single(
                SnapshotDiffer.diff(this.walking(1L, 10.0, false), this.walking(2L, 11.0, true)))
            .coalescable());
    Assertions.assertTrue(
        this.single(SnapshotDiffer.diff(this.walking(2L, 11.0, true), this.walking(3L, 12.0, true)))
            .coalescable());
  }

  @Test
  @DisplayName("A health change carries the vitals before and after")
  void healthChangeCarriesBothVitals() {
    ToolkitEvent event =
        this.single(
            SnapshotDiffer.diff(
                this.hurt(1L, new VitalsSnapshot(20.0f, 20.0f, 0.0f, 20, 4, 300, 300)),
                this.hurt(2L, new VitalsSnapshot(12.5f, 20.0f, 0.0f, 17, 4, 300, 300))));

    JsonObject data = event.data();
    Assertions.assertEquals(EventFamily.PLAYER_HEALTH, event.family());
    Assertions.assertEquals(20.0f, data.getAsJsonObject("from").get("health").getAsFloat());
    Assertions.assertEquals(12.5f, data.getAsJsonObject("to").get("health").getAsFloat());
    Assertions.assertEquals(17, data.getAsJsonObject("to").get("food").getAsInt());
  }

  @Test
  @DisplayName("A hotbar change names the selected slot and the changed slots")
  void hotbarChangeNamesChangedSlots() {
    ToolkitEvent event =
        this.single(
            SnapshotDiffer.diff(
                this.holding(1L, 2, "minecraft:stone_sword"),
                this.holding(2L, 3, "minecraft:iron_sword")));

    Assertions.assertEquals(EventFamily.HOTBAR, event.family());
    Assertions.assertEquals(3, event.data().get("selectedSlot").getAsInt());
    Assertions.assertEquals(1, event.data().getAsJsonArray("changedSlots").size());
    Assertions.assertEquals(0, event.data().getAsJsonArray("changedSlots").get(0).getAsInt());
  }

  @Test
  @DisplayName("An inventory change names the changed slots and the carried stack")
  void inventoryChangeNamesChangedSlots() {
    List<ItemStackSnapshot> slots = new ArrayList<>(SnapshotFixtures.inventory().slots());
    slots.set(13, ItemStackSnapshot.empty(13));
    InventorySnapshot carrying =
        new InventorySnapshot(
            2,
            slots,
            new ItemStackSnapshot(
                InventorySnapshot.CURSOR_SLOT, "minecraft:cobblestone", 42, "Cobblestone", 0, 0));

    ToolkitEvent event =
        this.single(
            SnapshotDiffer.diff(
                SnapshotFixtures.inWorld(),
                this.inWorld(carrying, SnapshotFixtures.blockTarget())));

    Assertions.assertEquals(EventFamily.INVENTORY, event.family());
    Assertions.assertEquals(2, event.data().get("selectedSlot").getAsInt());
    Assertions.assertEquals(
        List.of(13, InventorySnapshot.CURSOR_SLOT),
        event.data().getAsJsonArray("changedSlots").asList().stream()
            .map(slot -> slot.getAsInt())
            .toList());
    Assertions.assertEquals(
        "minecraft:cobblestone", event.data().getAsJsonObject("cursor").get("item").getAsString());
  }

  @Test
  @DisplayName("A capture without the inventory reports no inventory change")
  void captureWithoutTheInventoryReportsNoChange() {
    Assertions.assertTrue(
        SnapshotDiffer.diff(
                SnapshotFixtures.inWorld(), this.inWorld(null, SnapshotFixtures.blockTarget()))
            .isEmpty());
  }

  @Test
  @DisplayName("Only a target that stays the same block or entity is coalescable")
  void onlyContinuedTargetIsCoalescable() {
    TargetSnapshot closer =
        new TargetSnapshot.Block(
            "minecraft:stone", new BlockPositionSnapshot(10, 63, -3), BlockSide.UP, 2.4d);
    TargetSnapshot next =
        new TargetSnapshot.Block(
            "minecraft:stone", new BlockPositionSnapshot(11, 63, -3), BlockSide.UP, 2.4d);

    Assertions.assertTrue(
        this.single(
                SnapshotDiffer.diff(
                    SnapshotFixtures.inWorld(), this.inWorld(SnapshotFixtures.inventory(), closer)))
            .coalescable());
    Assertions.assertFalse(
        this.single(
                SnapshotDiffer.diff(
                    SnapshotFixtures.inWorld(), this.inWorld(SnapshotFixtures.inventory(), next)))
            .coalescable());
  }

  @Test
  @DisplayName("Losing the target reports a miss")
  void losingTargetReportsMiss() {
    ToolkitEvent event =
        this.single(
            SnapshotDiffer.diff(
                SnapshotFixtures.inWorld(),
                this.inWorld(SnapshotFixtures.inventory(), TargetSnapshot.MISS)));

    Assertions.assertEquals(EventFamily.TARGET, event.family());
    Assertions.assertFalse(event.coalescable());
    Assertions.assertEquals(
        "miss", event.data().getAsJsonObject("target").get("type").getAsString());
  }

  @Test
  @DisplayName("The time is reported once per game second")
  void timeIsReportedOncePerGameSecond() {
    Assertions.assertTrue(
        SnapshotDiffer.diff(SnapshotFixtures.inWorld(), this.atDayTime(6019L)).isEmpty());

    ToolkitEvent event =
        this.single(SnapshotDiffer.diff(SnapshotFixtures.inWorld(), this.atDayTime(6020L)));

    Assertions.assertEquals(EventFamily.WORLD, event.family());
    Assertions.assertEquals(EventName.WORLD_TIME_CHANGED, event.name());
    Assertions.assertEquals(6020L, event.data().get("dayTime").getAsLong());
  }

  @Test
  @DisplayName("Starting rain reports the world without waiting for the next second")
  void startingRainReportsTheWorld() {
    WorldSnapshot world = SnapshotFixtures.world();
    RuntimeSnapshot raining =
        SnapshotFixtures.inWorld()
            .withWorldState(
                SnapshotFixtures.inventory(),
                SnapshotFixtures.blockTarget(),
                new WorldSnapshot(
                    world.dimension(),
                    world.dayTime(),
                    world.gameTime(),
                    true,
                    false,
                    world.difficulty(),
                    world.hardcore(),
                    world.spawnPosition(),
                    world.levelId(),
                    world.chunksRendered()));

    ToolkitEvent event = this.single(SnapshotDiffer.diff(SnapshotFixtures.inWorld(), raining));

    Assertions.assertEquals(EventName.WORLD_CHANGED, event.name());
    Assertions.assertTrue(event.data().getAsJsonObject("world").get("raining").getAsBoolean());
  }

  private RuntimeSnapshot inWorld(InventorySnapshot inventory, TargetSnapshot target) {
    return SnapshotFixtures.inWorld().withWorldState(inventory, target, SnapshotFixtures.world());
  }

  private RuntimeSnapshot atDayTime(long dayTime) {
    WorldSnapshot world = SnapshotFixtures.world();
    return SnapshotFixtures.inWorld()
        .withWorldState(
            SnapshotFixtures.inventory(),
            SnapshotFixtures.blockTarget(),
            new WorldSnapshot(
                world.dimension(),
                dayTime,
                world.gameTime() + dayTime - world.dayTime(),
                world.raining(),
                world.thundering(),
                world.difficulty(),
                world.hardcore(),
                world.spawnPosition(),
                world.levelId(),
                world.chunksRendered()));
  }

  private ToolkitEvent single(List<ToolkitEvent> events) {
    Assertions.assertEquals(1, events.size(), () -> events.toString());
    return events.get(0);
  }

  private RuntimeSnapshot walking(long sequence, double x, boolean moving) {
    return SnapshotFixtures.snapshot(
        sequence,
        ConnectionMode.SINGLEPLAYER,
        SnapshotFixtures.player(this.position(x), VITALS, this.movement(moving)),
        SnapshotFixtures.hotbar(),
        SnapshotFixtures.containerScreen());
  }

  private RuntimeSnapshot hurt(long sequence, VitalsSnapshot vitals) {
    return SnapshotFixtures.snapshot(
        sequence,
        ConnectionMode.SINGLEPLAYER,
        SnapshotFixtures.player(this.position(10.0), vitals, this.movement(false)),
        SnapshotFixtures.hotbar(),
        SnapshotFixtures.containerScreen());
  }

  private RuntimeSnapshot holding(long sequence, int selectedSlot, String item) {
    List<ItemStackSnapshot> slots = new ArrayList<>(HotbarSnapshot.SLOT_COUNT);
    slots.add(new ItemStackSnapshot(0, item, 1, "Sword", 12, 131));
    for (int slot = 1; slot < HotbarSnapshot.SLOT_COUNT; slot++) {
      slots.add(ItemStackSnapshot.empty(slot));
    }

    return SnapshotFixtures.snapshot(
        sequence,
        ConnectionMode.SINGLEPLAYER,
        SnapshotFixtures.player(this.position(10.0), VITALS, this.movement(false)),
        new HotbarSnapshot(selectedSlot, slots),
        SnapshotFixtures.containerScreen());
  }

  private PositionSnapshot position(double x) {
    return new PositionSnapshot(x, 64.0, -7.25);
  }

  private MovementSnapshot movement(boolean moving) {
    return new MovementSnapshot(
        moving, false, false, false, true, false, false, false, PlayerPose.STANDING);
  }

  @Test
  @DisplayName("Losing only air is no health change")
  void losingOnlyAirIsNoHealthChange() {
    Assertions.assertTrue(
        VITALS.equalsIgnoringAir(new VitalsSnapshot(18.0f, 20.0f, 0.0f, 17, 4, 12, 300)));
    Assertions.assertFalse(
        VITALS.equalsIgnoringAir(new VitalsSnapshot(17.0f, 20.0f, 0.0f, 17, 4, 300, 300)));
  }
}
