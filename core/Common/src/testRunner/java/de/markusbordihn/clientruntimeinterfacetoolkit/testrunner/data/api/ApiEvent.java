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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api;

import java.util.Optional;

public enum ApiEvent {
  LIFECYCLE_WORLD_LOADED("lifecycle.world.loaded"),
  LIFECYCLE_WORLD_UNLOADED("lifecycle.world.unloaded"),
  LIFECYCLE_RESOURCES_RELOADED("lifecycle.resources.reloaded"),
  SCREEN_CHANGED("screen.changed"),
  PLAYER_MOVEMENT_CHANGED("player.movement.changed"),
  PLAYER_HEALTH_CHANGED("player.health.changed"),
  HOTBAR_CHANGED("hotbar.changed"),
  INVENTORY_CHANGED("inventory.changed"),
  TARGET_CHANGED("target.changed"),
  WORLD_CHANGED("world.changed"),
  WORLD_TIME_CHANGED("world.time.changed"),
  COOPERATION_GRANT_CHANGED("cooperation.grant.changed"),
  RECORDING_STATE_CHANGED("recording.state.changed"),
  CHAT_MESSAGE_RECEIVED("chat.message.received"),
  EXTENSION_EVENT("extension.event"),
  COMPANION_STATE("companion.state");

  private final String wireName;

  ApiEvent(String wireName) {
    this.wireName = wireName;
  }

  public static Optional<ApiEvent> from(String wireName) {
    for (ApiEvent value : values()) {
      if (value.wireName.equals(wireName)) {
        return Optional.of(value);
      }
    }

    return Optional.empty();
  }

  public String wireName() {
    return this.wireName;
  }

  @Override
  public String toString() {
    return this.wireName;
  }
}
