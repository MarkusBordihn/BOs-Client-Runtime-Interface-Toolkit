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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import java.util.Map;
import java.util.Objects;

public final class EventContracts {

  private static final Map<EventName, String> SUMMARIES =
      Map.ofEntries(
          Map.entry(EventName.LIFECYCLE_WORLD_LOADED, "The client entered a world or a server."),
          Map.entry(EventName.LIFECYCLE_WORLD_UNLOADED, "The client left the world or server."),
          Map.entry(
              EventName.LIFECYCLE_RESOURCES_RELOADED,
              "The resource loading overlay closed, also after the first load at startup."),
          Map.entry(EventName.SCREEN_CHANGED, "Another screen opened or the last one closed."),
          Map.entry(
              EventName.PLAYER_MOVEMENT_CHANGED, "The player position or look direction changed."),
          Map.entry(EventName.PLAYER_HEALTH_CHANGED, "Health, food, air or absorption changed."),
          Map.entry(
              EventName.HOTBAR_CHANGED, "The selected hotbar slot or one of its items changed."),
          Map.entry(
              EventName.INVENTORY_CHANGED,
              "An inventory slot or the carried cursor stack changed."),
          Map.entry(EventName.TARGET_CHANGED, "The block or entity under the crosshair changed."),
          Map.entry(
              EventName.WORLD_CHANGED,
              "Dimension, weather, difficulty, hardcore or world spawn changed."),
          Map.entry(EventName.WORLD_TIME_CHANGED, "The world time advanced by a second."),
          Map.entry(
              EventName.COOPERATION_GRANT_CHANGED, "A server cooperation grant changed or ended."),
          Map.entry(
              EventName.RECORDING_STATE_CHANGED,
              "A recorder became active, idle or unavailable, also without a request."),
          Map.entry(
              EventName.CHAT_MESSAGE_RECEIVED,
              "A chat line or action bar message arrived, as plain text."),
          Map.entry(
              EventName.EXTENSION_EVENT,
              "An event an extension declares; the contract lists their names."),
          Map.entry(EventName.COMPANION_STATE, "The state feed of an active companion.subscribe."));

  private EventContracts() {}

  public static String summary(EventName event) {
    return Objects.requireNonNull(SUMMARIES.get(event), () -> "No summary for event " + event);
  }
}
