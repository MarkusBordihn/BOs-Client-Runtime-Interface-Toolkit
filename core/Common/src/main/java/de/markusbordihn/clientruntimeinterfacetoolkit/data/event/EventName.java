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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.event;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum EventName implements WireNamed {
  LIFECYCLE_WORLD_LOADED(EventFamily.LIFECYCLE),
  LIFECYCLE_WORLD_UNLOADED(EventFamily.LIFECYCLE),
  LIFECYCLE_RESOURCES_RELOADED(EventFamily.LIFECYCLE),
  SCREEN_CHANGED(EventFamily.SCREEN),
  PLAYER_MOVEMENT_CHANGED(EventFamily.PLAYER_MOVEMENT),
  PLAYER_HEALTH_CHANGED(EventFamily.PLAYER_HEALTH),
  HOTBAR_CHANGED(EventFamily.HOTBAR),
  INVENTORY_CHANGED(EventFamily.INVENTORY),
  TARGET_CHANGED(EventFamily.TARGET),
  WORLD_CHANGED(EventFamily.WORLD),
  WORLD_TIME_CHANGED(EventFamily.WORLD),
  COOPERATION_GRANT_CHANGED(EventFamily.COOPERATION),
  RECORDING_STATE_CHANGED(EventFamily.RECORDING),
  CHAT_MESSAGE_RECEIVED(EventFamily.CHAT),
  EXTENSION_EVENT(EventFamily.EXTENSION),
  COMPANION_STATE(EventFamily.COMPANION);

  public static final List<EventName> SUBSCRIBABLE =
      Arrays.stream(values()).filter(name -> name.family != EventFamily.COMPANION).toList();

  private final String wireName = this.name().toLowerCase(Locale.ROOT).replace('_', '.');
  private final EventFamily family;

  EventName(EventFamily family) {
    this.family = family;
  }

  public static Set<EventName> of(EventFamily family) {
    EnumSet<EventName> names = EnumSet.noneOf(EventName.class);
    for (EventName name : values()) {
      if (name.family == family) {
        names.add(name);
      }
    }

    return Collections.unmodifiableSet(names);
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  public EventFamily family() {
    return this.family;
  }
}
