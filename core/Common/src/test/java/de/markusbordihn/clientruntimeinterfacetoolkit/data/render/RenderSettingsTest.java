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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RenderSettingsField;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RenderSettingsTest {

  private static final long NOON = 6000L;

  @Test
  @DisplayName("The deterministic preset maps to the settings it pinned before")
  void deterministicPresetMapsToItsSettings() {
    Assertions.assertEquals(
        RenderSettings.EMPTY
            .withDaylightCycle(false)
            .withWeather(WeatherKind.CLEAR)
            .withWeatherCycle(false)
            .withParticles(ParticleLevel.MINIMAL)
            .withClouds(CloudMode.OFF)
            .withToasts(false)
            .withFog(false),
        RenderProfile.DETERMINISTIC.settings());
  }

  @Test
  @DisplayName("The profile overrides map to day time, GUI and perspective")
  void profileOverridesMapToSettings() {
    RenderSettings settings =
        RenderProfile.DETERMINISTIC
            .withDayTime(NOON)
            .withHud(HudVisibility.HIDDEN)
            .withPerspective(CameraPerspective.FRONT)
            .settings();

    Assertions.assertEquals(NOON, settings.dayTime());
    Assertions.assertEquals(Boolean.FALSE, settings.gui());
    Assertions.assertNull(settings.hud());
    Assertions.assertEquals(CameraPerspective.FRONT, settings.perspective());
  }

  @Test
  @DisplayName("The vanilla preset maps to no settings")
  void vanillaPresetMapsToNoSettings() {
    Assertions.assertTrue(RenderProfile.VANILLA.settings().isEmpty());
  }

  @Test
  @DisplayName("Merging keeps untouched values and lets the given ones win")
  void mergingLetsGivenValuesWin() {
    RenderSettings merged =
        RenderSettings.EMPTY
            .withHud(false)
            .withClouds(CloudMode.FAST)
            .merge(RenderSettings.EMPTY.withClouds(CloudMode.OFF).withChat(false));

    Assertions.assertEquals(
        RenderSettings.EMPTY.withHud(false).withClouds(CloudMode.OFF).withChat(false), merged);
  }

  @Test
  @DisplayName("Removing keys leaves the other settings in place")
  void removingKeysLeavesOthers() {
    RenderSettings settings =
        RenderSettings.EMPTY.withHud(false).withDayTime(NOON).withDaylightCycle(false);
    Set<RenderSettingKey> worldKeys =
        EnumSet.of(RenderSettingKey.DAY_TIME, RenderSettingKey.DAYLIGHT_CYCLE);

    Assertions.assertEquals(RenderSettings.EMPTY.withHud(false), settings.without(worldKeys));
    Assertions.assertEquals(
        RenderSettings.EMPTY.withDayTime(NOON).withDaylightCycle(false), settings.only(worldKeys));
    Assertions.assertTrue(settings.pinsWorld());
    Assertions.assertFalse(settings.without(worldKeys).pinsWorld());
  }

  @Test
  @DisplayName("A day time out of range is refused")
  void dayTimeOutOfRangeIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> RenderSettings.EMPTY.withDayTime(RenderProfile.MAXIMUM_DAY_TIME + 1L));
  }

  @Test
  @DisplayName("Every setting key has a contract field of the same wire name")
  void everyKeyHasMatchingContractField() {
    for (RenderSettingKey key : RenderSettingKey.values()) {
      Assertions.assertEquals(
          key.wireName(), RenderSettingsField.valueOf(key.name()).wireName(), key.name());
    }
    Assertions.assertEquals(RenderSettingKey.values().length, RenderSettingsField.values().length);
  }
}
