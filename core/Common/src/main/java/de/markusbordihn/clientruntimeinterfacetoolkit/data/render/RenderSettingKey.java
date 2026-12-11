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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.render;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import java.util.EnumSet;
import java.util.Set;

public enum RenderSettingKey implements WireNamed {
  GUI(false),
  HUD(false),
  CROSSHAIR(false),
  HAND(false),
  CHAT(false),
  NAME_TAGS(false),
  DAY_TIME(true),
  DAYLIGHT_CYCLE(true),
  WEATHER(true),
  WEATHER_CYCLE(true),
  PARTICLES(false),
  CLOUDS(false),
  TOASTS(false),
  AUTOSAVE_INDICATOR(false),
  FOG(false),
  PERSPECTIVE(false),
  POINTER(false),
  ACTION_BAR(false),
  SCOREBOARD(false),
  BRIGHTNESS(false),
  RENDER_DISTANCE(false),
  SIMULATION_DISTANCE(false),
  SOUND_VOLUME(false),
  SYSTEM_CURSOR(false),
  GUI_SCALE(false),
  RECIPE_VIEWER(false);

  private final String wireName = WireNamed.camelCaseOf(this.name());
  private final boolean world;

  RenderSettingKey(boolean world) {
    this.world = world;
  }

  public static Set<RenderSettingKey> profileBound() {
    return EnumSet.complementOf(EnumSet.of(GUI_SCALE, RECIPE_VIEWER));
  }

  @Override
  public String wireName() {
    return this.wireName;
  }

  public boolean world() {
    return this.world;
  }
}
