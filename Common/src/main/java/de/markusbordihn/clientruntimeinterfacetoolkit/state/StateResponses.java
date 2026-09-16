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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.MovementSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.VitalsSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.Set;

public final class StateResponses {

  private StateResponses() {}

  public static JsonObject player(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.playerAvailable());
    result.add("player", describePlayer(snapshot.player()));
    return result;
  }

  public static JsonObject hotbar(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.hotbar() != null);
    result.add("hotbar", describeHotbar(snapshot.hotbar()));
    return result;
  }

  public static JsonObject inventory(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.inventory() != null);
    result.add("inventory", describeInventory(snapshot.inventory()));
    return result;
  }

  public static JsonObject target(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.target() != null);
    result.add("target", describeTarget(snapshot.target()));
    return result;
  }

  public static JsonObject world(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.world() != null);
    result.add("world", describeWorld(snapshot.world()));
    return result;
  }

  public static JsonObject screen(RuntimeSnapshot snapshot) {
    JsonObject result = envelope(snapshot, snapshot.sequence() > 0);
    result.add("screen", describeScreen(snapshot.screen()));
    result.add("window", describeWindow(snapshot.window()));
    result.add("cursor", describeCursor(snapshot.cursor()));
    return result;
  }

  public static JsonObject profile(ProfileSnapshot profile) {
    JsonObject result = new JsonObject();
    result.addProperty("available", profile != null);
    result.addProperty("scope", SubjectScope.SELF.name());
    if (profile != null && profile.texturesPending()) {
      result.addProperty("pending", true);
    }
    result.add("profile", describeProfile(profile));
    return result;
  }

  public static JsonObject bundle(
      Set<StateSection> sections, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    JsonObject state = new JsonObject();
    JsonArray unavailable = new JsonArray();
    for (StateSection section : sections) {
      addSection(state, section, snapshot, profile);
      if (!available(section, snapshot, profile)) {
        unavailable.add(section.wireName());
      }
    }

    JsonObject result = envelope(snapshot, unavailable.isEmpty());
    result.add("state", state);
    if (!unavailable.isEmpty()) {
      result.add("unavailable", unavailable);
    }

    return result;
  }

  private static void addSection(
      JsonObject state, StateSection section, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    switch (section) {
      case PLAYER -> state.add("player", describePlayer(snapshot.player()));
      case HOTBAR -> state.add("hotbar", describeHotbar(snapshot.hotbar()));
      case INVENTORY -> state.add("inventory", describeInventory(snapshot.inventory()));
      case TARGET -> state.add("target", describeTarget(snapshot.target()));
      case WORLD -> state.add("world", describeWorld(snapshot.world()));
      case SCREEN -> {
        state.add("screen", describeScreen(snapshot.screen()));
        state.add("window", describeWindow(snapshot.window()));
        state.add("cursor", describeCursor(snapshot.cursor()));
      }
      case PROFILE -> state.add("profile", describeProfile(profile));
    }
  }

  private static boolean available(
      StateSection section, RuntimeSnapshot snapshot, ProfileSnapshot profile) {
    return switch (section) {
      case PLAYER -> snapshot.playerAvailable();
      case HOTBAR -> snapshot.hotbar() != null;
      case INVENTORY -> snapshot.inventory() != null;
      case TARGET -> snapshot.target() != null;
      case WORLD -> snapshot.world() != null;
      case SCREEN -> snapshot.sequence() > 0;
      case PROFILE -> profile != null;
    };
  }

  private static JsonObject envelope(RuntimeSnapshot snapshot, boolean available) {
    JsonObject result = new JsonObject();
    result.addProperty("sequence", snapshot.sequence());
    result.addProperty("capturedAt", snapshot.capturedAt().toString());
    result.addProperty("gameTick", snapshot.gameTick());
    result.addProperty("available", available);
    result.addProperty("scope", SubjectScope.SELF.name());
    return result;
  }

  private static JsonObject describePlayer(PlayerSnapshot player) {
    if (player == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.add("position", describePosition(player.position()));
    described.add("rotation", describeRotation(player.rotation()));
    described.add("vitals", describeVitals(player.vitals()));
    described.add("movement", describeMovement(player.movement()));
    described.addProperty("dimension", player.dimension());
    described.addProperty(
        "gameMode", player.gameMode() == null ? null : player.gameMode().wireName());
    return described;
  }

  public static JsonObject describePosition(PositionSnapshot position) {
    JsonObject described = new JsonObject();
    described.addProperty("x", position.x());
    described.addProperty("y", position.y());
    described.addProperty("z", position.z());
    return described;
  }

  private static JsonObject describeRotation(RotationSnapshot rotation) {
    JsonObject described = new JsonObject();
    described.addProperty("yaw", rotation.yaw());
    described.addProperty("pitch", rotation.pitch());
    return described;
  }

  public static JsonObject describeVitals(VitalsSnapshot vitals) {
    JsonObject described = new JsonObject();
    described.addProperty("health", vitals.health());
    described.addProperty("maxHealth", vitals.maxHealth());
    described.addProperty("absorption", vitals.absorption());
    described.addProperty("food", vitals.food());
    described.addProperty("armor", vitals.armor());
    return described;
  }

  public static JsonObject describeMovement(MovementSnapshot movement) {
    JsonObject described = new JsonObject();
    described.addProperty("moving", movement.moving());
    described.addProperty("sprinting", movement.sprinting());
    described.addProperty("sneaking", movement.sneaking());
    described.addProperty("swimming", movement.swimming());
    described.addProperty("onGround", movement.onGround());
    return described;
  }

  private static JsonObject describeHotbar(HotbarSnapshot hotbar) {
    if (hotbar == null) {
      return null;
    }

    JsonArray slots = new JsonArray();
    for (ItemStackSnapshot slot : hotbar.slots()) {
      slots.add(describeItemStack(slot));
    }

    JsonObject described = new JsonObject();
    described.addProperty("selectedSlot", hotbar.selectedSlot());
    described.add("slots", slots);
    return described;
  }

  private static JsonObject describeInventory(InventorySnapshot inventory) {
    if (inventory == null) {
      return null;
    }

    JsonArray slots = new JsonArray();
    for (ItemStackSnapshot slot : inventory.slots()) {
      slots.add(describeItemStack(slot));
    }

    JsonObject described = new JsonObject();
    described.addProperty("selectedSlot", inventory.selectedSlot());
    described.add("slots", slots);
    described.add("cursor", describeItemStack(inventory.cursor()));
    return described;
  }

  public static JsonObject describeTarget(TargetSnapshot target) {
    if (target == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty("type", target.kind().wireName());
    if (target instanceof TargetSnapshot.Block block) {
      described.addProperty("id", block.id());
      described.add("position", describeBlockPosition(block.position()));
      described.addProperty("side", block.side().wireName());
      described.addProperty("distance", block.distance());
    } else if (target instanceof TargetSnapshot.Entity entity) {
      described.addProperty("id", entity.id());
      described.add("position", describePosition(entity.position()));
      described.addProperty("distance", entity.distance());
    }

    return described;
  }

  public static JsonObject describeWorld(WorldSnapshot world) {
    if (world == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty("dimension", world.dimension());
    described.addProperty("dayTime", world.dayTime());
    described.addProperty("gameTime", world.gameTime());
    described.addProperty("raining", world.raining());
    described.addProperty("thundering", world.thundering());
    described.addProperty("difficulty", world.difficulty().wireName());
    described.addProperty("hardcore", world.hardcore());
    described.add("spawnPosition", describeBlockPosition(world.spawnPosition()));
    return described;
  }

  public static JsonObject describeBlockPosition(BlockPositionSnapshot position) {
    if (position == null) {
      return null;
    }

    JsonObject described = new JsonObject();
    described.addProperty("x", position.x());
    described.addProperty("y", position.y());
    described.addProperty("z", position.z());
    return described;
  }

  public static JsonObject describeItemStack(ItemStackSnapshot slot) {
    JsonObject described = new JsonObject();
    described.addProperty("slot", slot.slot());
    described.addProperty("item", slot.item());
    described.addProperty("count", slot.count());
    described.addProperty("displayName", slot.displayName());
    described.addProperty("damage", slot.damage());
    described.addProperty("maxDamage", slot.maxDamage());
    return described;
  }

  public static JsonObject describeScreen(ScreenSnapshot screen) {
    JsonObject described = new JsonObject();
    described.addProperty("open", screen.open());
    if (!screen.open()) {
      return described;
    }

    described.addProperty("className", screen.className());
    described.addProperty("id", screen.id());
    described.addProperty("title", screen.title());
    described.addProperty("titleKey", screen.titleKey());
    described.addProperty("isPauseScreen", screen.pauseScreen());
    described.addProperty("isContainerScreen", screen.containerScreen());
    return described;
  }

  private static JsonObject describeWindow(WindowSnapshot window) {
    JsonObject described = new JsonObject();
    described.addProperty("width", window.width());
    described.addProperty("height", window.height());
    described.addProperty("guiScale", window.guiScale());
    described.addProperty("guiWidth", window.guiWidth());
    described.addProperty("guiHeight", window.guiHeight());
    described.addProperty("focused", window.focused());
    described.addProperty("minimized", window.minimized());
    described.addProperty("mouseGrabbed", window.mouseGrabbed());
    return described;
  }

  private static JsonObject describeCursor(CursorSnapshot cursor) {
    JsonObject described = new JsonObject();
    described.addProperty("x", cursor.x());
    described.addProperty("y", cursor.y());
    described.addProperty("space", cursor.space().wireName());
    return described;
  }

  private static JsonObject describeProfile(ProfileSnapshot profile) {
    if (profile == null) {
      return null;
    }

    JsonObject skin = new JsonObject();
    skin.addProperty("url", profile.skin().url());
    skin.addProperty("model", profile.skin().model().wireName());

    JsonObject cape = new JsonObject();
    cape.addProperty("url", profile.cape().url());

    JsonObject described = new JsonObject();
    described.addProperty("name", profile.name());
    described.addProperty("uuid", profile.uuid() == null ? null : profile.uuid().toString());
    described.add("skin", skin);
    described.add("cape", cape);
    return described;
  }
}
