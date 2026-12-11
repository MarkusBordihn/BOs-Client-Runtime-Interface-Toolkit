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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.util.Optional;

public record RenderSettings(
    Optional<Boolean> gui,
    Optional<Boolean> hud,
    Optional<Boolean> crosshair,
    Optional<Boolean> hand,
    Optional<Boolean> chat,
    Optional<Boolean> nameTags,
    Optional<Long> dayTime,
    Optional<Boolean> daylightCycle,
    Optional<String> weather,
    Optional<Boolean> weatherCycle,
    Optional<String> particles,
    Optional<String> clouds,
    Optional<Boolean> toasts,
    Optional<Boolean> autosaveIndicator,
    Optional<Boolean> fog,
    Optional<String> perspective,
    Optional<Boolean> pointer,
    Optional<Boolean> actionBar,
    Optional<Boolean> scoreboard,
    Optional<Long> brightness,
    Optional<Long> renderDistance,
    Optional<Long> simulationDistance,
    Optional<Long> soundVolume,
    Optional<Boolean> systemCursor,
    Optional<Long> guiScale,
    Optional<Boolean> recipeViewer) {

  public static RenderSettings from(JsonValue value) {
    return new RenderSettings(
        value.find("gui").map(JsonValue::asBoolean),
        value.find("hud").map(JsonValue::asBoolean),
        value.find("crosshair").map(JsonValue::asBoolean),
        value.find("hand").map(JsonValue::asBoolean),
        value.find("chat").map(JsonValue::asBoolean),
        value.find("nameTags").map(JsonValue::asBoolean),
        value.find("dayTime").map(JsonValue::asLong),
        value.find("daylightCycle").map(JsonValue::asBoolean),
        value.optionalString("weather"),
        value.find("weatherCycle").map(JsonValue::asBoolean),
        value.optionalString("particles"),
        value.optionalString("clouds"),
        value.find("toasts").map(JsonValue::asBoolean),
        value.find("autosaveIndicator").map(JsonValue::asBoolean),
        value.find("fog").map(JsonValue::asBoolean),
        value.optionalString("perspective"),
        value.find("pointer").map(JsonValue::asBoolean),
        value.find("actionBar").map(JsonValue::asBoolean),
        value.find("scoreboard").map(JsonValue::asBoolean),
        value.find("brightness").map(JsonValue::asLong),
        value.find("renderDistance").map(JsonValue::asLong),
        value.find("simulationDistance").map(JsonValue::asLong),
        value.find("soundVolume").map(JsonValue::asLong),
        value.find("systemCursor").map(JsonValue::asBoolean),
        value.find("guiScale").map(JsonValue::asLong),
        value.find("recipeViewer").map(JsonValue::asBoolean));
  }
}
