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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class SnapshotDiffer {

  private SnapshotDiffer() {}

  public static List<ToolkitEvent> diff(RuntimeSnapshot previous, RuntimeSnapshot current) {
    List<ToolkitEvent> events = List.of();
    events = append(events, lifecycleEvent(previous, current));
    events = append(events, resourcesReloadedEvent(previous, current));
    events = append(events, screenEvent(previous, current));
    events = append(events, movementEvent(previous, current));
    events = append(events, healthEvent(previous, current));
    events = append(events, hotbarEvent(previous, current));
    events = append(events, inventoryEvent(previous, current));
    events = append(events, targetEvent(previous, current));
    events = append(events, worldEvent(previous, current));
    events = append(events, worldTimeEvent(previous, current));
    return events;
  }

  private static List<ToolkitEvent> append(List<ToolkitEvent> events, ToolkitEvent event) {
    if (event == null) {
      return events;
    }

    List<ToolkitEvent> collected = events.isEmpty() ? new ArrayList<>(4) : events;
    collected.add(event);
    return collected;
  }

  private static ToolkitEvent lifecycleEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    boolean hadWorld = previous.connectionMode().hasWorld();
    boolean hasWorld = current.connectionMode().hasWorld();
    if (hadWorld == hasWorld) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.addProperty("connectionMode", current.connectionMode().name());
    return event(
        hasWorld ? EventName.LIFECYCLE_WORLD_LOADED : EventName.LIFECYCLE_WORLD_UNLOADED,
        current,
        data);
  }

  private static ToolkitEvent resourcesReloadedEvent(
      RuntimeSnapshot previous, RuntimeSnapshot current) {
    if (!previous.screen().loadingOverlay() || current.screen().loadingOverlay()) {
      return null;
    }

    return event(EventName.LIFECYCLE_RESOURCES_RELOADED, current, new JsonObject());
  }

  private static ToolkitEvent screenEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    if (previous.screen().equals(current.screen())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.add("from", StateResponses.describeScreen(previous.screen()));
    data.add("to", StateResponses.describeScreen(current.screen()));
    return event(EventName.SCREEN_CHANGED, current, data);
  }

  private static ToolkitEvent movementEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    PlayerSnapshot player = current.player();
    if (player == null) {
      return null;
    }

    PlayerSnapshot before = previous.player();
    if (before != null
        && before.position().equals(player.position())
        && before.movement().equals(player.movement())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.addProperty("moving", player.movement().moving());
    data.add("position", StateResponses.describePosition(player.position()));
    data.add("movement", StateResponses.describeMovement(player.movement()));
    boolean continuesMovement =
        before != null && before.movement().moving() == player.movement().moving();
    return new ToolkitEvent(
        EventName.PLAYER_MOVEMENT_CHANGED,
        current.sequence(),
        current.gameTick(),
        data,
        continuesMovement);
  }

  private static ToolkitEvent healthEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    PlayerSnapshot player = current.player();
    if (player == null) {
      return null;
    }

    PlayerSnapshot before = previous.player();
    VitalsSnapshot vitalsBefore = before == null ? VitalsSnapshot.EMPTY : before.vitals();
    if (vitalsBefore.equalsIgnoringAir(player.vitals())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.add("from", StateResponses.describeVitals(vitalsBefore));
    data.add("to", StateResponses.describeVitals(player.vitals()));
    return event(EventName.PLAYER_HEALTH_CHANGED, current, data);
  }

  private static ToolkitEvent hotbarEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    HotbarSnapshot hotbar = current.hotbar();
    if (hotbar == null || hotbar.equals(previous.hotbar())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.addProperty("selectedSlot", hotbar.selectedSlot());
    data.add("changedSlots", changedSlots(previous.hotbar(), hotbar));
    return event(EventName.HOTBAR_CHANGED, current, data);
  }

  private static JsonArray changedSlots(HotbarSnapshot before, HotbarSnapshot hotbar) {
    JsonArray changed = new JsonArray();
    for (int index = 0; index < HotbarSnapshot.SLOT_COUNT; index++) {
      if (before == null || !Objects.equals(before.slots().get(index), hotbar.slots().get(index))) {
        changed.add(index);
      }
    }

    return changed;
  }

  private static ToolkitEvent inventoryEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    InventorySnapshot inventory = current.inventory();
    if (inventory == null || inventory.equals(previous.inventory())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.addProperty("selectedSlot", inventory.selectedSlot());
    data.add("changedSlots", changedInventorySlots(previous.inventory(), inventory));
    data.add("cursor", StateResponses.describeItemStack(inventory.cursor()));
    return event(EventName.INVENTORY_CHANGED, current, data);
  }

  private static JsonArray changedInventorySlots(
      InventorySnapshot before, InventorySnapshot inventory) {
    JsonArray changed = new JsonArray();
    for (int index = 0; index < InventorySnapshot.SLOT_COUNT; index++) {
      if (before == null
          || !Objects.equals(before.slots().get(index), inventory.slots().get(index))) {
        changed.add(index);
      }
    }
    if (before == null || !Objects.equals(before.cursor(), inventory.cursor())) {
      changed.add(InventorySnapshot.CURSOR_SLOT);
    }

    return changed;
  }

  private static ToolkitEvent targetEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    TargetSnapshot target = current.target();
    if (target == null || target.equals(previous.target())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.add("target", StateResponses.describeTarget(target));
    boolean continuesTarget = previous.target() != null && target.sameTarget(previous.target());
    return new ToolkitEvent(
        EventName.TARGET_CHANGED, current.sequence(), current.gameTick(), data, continuesTarget);
  }

  private static ToolkitEvent worldEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    WorldSnapshot world = current.world();
    if (world == null || world.sameEnvironment(previous.world())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.add("world", StateResponses.describeWorld(world));
    return event(EventName.WORLD_CHANGED, current, data);
  }

  private static ToolkitEvent worldTimeEvent(RuntimeSnapshot previous, RuntimeSnapshot current) {
    WorldSnapshot world = current.world();
    WorldSnapshot before = previous.world();
    if (world == null || (before != null && before.dayTimeSecond() == world.dayTimeSecond())) {
      return null;
    }

    JsonObject data = new JsonObject();
    data.addProperty("dayTime", world.dayTime());
    data.addProperty("gameTime", world.gameTime());
    return event(EventName.WORLD_TIME_CHANGED, current, data);
  }

  private static ToolkitEvent event(EventName name, RuntimeSnapshot current, JsonObject data) {
    return new ToolkitEvent(name, current.sequence(), current.gameTick(), data, false);
  }
}
