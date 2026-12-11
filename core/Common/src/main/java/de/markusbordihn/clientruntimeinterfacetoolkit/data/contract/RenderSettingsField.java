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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.contract;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;

public enum RenderSettingsField implements ShapeField {
  GUI(of(BOOLEAN).orNull()),
  HUD(of(BOOLEAN).orNull()),
  CROSSHAIR(of(BOOLEAN).orNull()),
  HAND(of(BOOLEAN).orNull()),
  CHAT(of(BOOLEAN).orNull()),
  NAME_TAGS(of(BOOLEAN).orNull()),
  DAY_TIME(of(INTEGER).orNull()),
  DAYLIGHT_CYCLE(of(BOOLEAN).orNull()),
  WEATHER(of(STRING).orNull().allowing(WeatherKind.class)),
  WEATHER_CYCLE(of(BOOLEAN).orNull()),
  PARTICLES(of(STRING).orNull().allowing(ParticleLevel.class)),
  CLOUDS(of(STRING).orNull().allowing(CloudMode.class)),
  TOASTS(of(BOOLEAN).orNull()),
  AUTOSAVE_INDICATOR(of(BOOLEAN).orNull()),
  FOG(of(BOOLEAN).orNull()),
  PERSPECTIVE(of(STRING).orNull().allowing(CameraPerspective.class)),
  POINTER(of(BOOLEAN).orNull()),
  ACTION_BAR(of(BOOLEAN).orNull()),
  SCOREBOARD(of(BOOLEAN).orNull()),
  BRIGHTNESS(of(INTEGER).orNull()),
  RENDER_DISTANCE(of(INTEGER).orNull()),
  SIMULATION_DISTANCE(of(INTEGER).orNull()),
  SOUND_VOLUME(of(INTEGER).orNull()),
  SYSTEM_CURSOR(of(BOOLEAN).orNull()),
  GUI_SCALE(of(INTEGER).orNull()),
  RECIPE_VIEWER(of(BOOLEAN).orNull());

  public static final ObjectShape SHAPE = ObjectShape.of(ShapeName.RENDER_SETTINGS, values());

  private final FieldContract contract;

  RenderSettingsField(FieldContract field) {
    this.contract = field.named(WireNamed.camelCaseOf(this.name()));
  }

  @Override
  public FieldContract contract() {
    return this.contract;
  }
}
