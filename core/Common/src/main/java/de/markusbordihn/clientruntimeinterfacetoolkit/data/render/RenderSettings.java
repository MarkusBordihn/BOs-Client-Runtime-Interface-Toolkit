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

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public record RenderSettings(
    Boolean gui,
    Boolean hud,
    Boolean crosshair,
    Boolean hand,
    Boolean chat,
    Boolean nameTags,
    Long dayTime,
    Boolean daylightCycle,
    WeatherKind weather,
    Boolean weatherCycle,
    ParticleLevel particles,
    CloudMode clouds,
    Boolean toasts,
    Boolean autosaveIndicator,
    Boolean fog,
    CameraPerspective perspective,
    Boolean pointer,
    Boolean actionBar,
    Boolean scoreboard,
    Integer brightness,
    Integer renderDistance,
    Integer simulationDistance,
    Integer soundVolume,
    Boolean systemCursor,
    Integer guiScale,
    Boolean recipeViewer) {

  public static final int MAXIMUM_PERCENT = 100;
  public static final int MINIMUM_RENDER_DISTANCE = 2;
  public static final int MINIMUM_SIMULATION_DISTANCE = 5;
  public static final int MAXIMUM_DISTANCE = 32;
  public static final int MAXIMUM_GUI_SCALE = 8;

  public static final RenderSettings EMPTY =
      new RenderSettings(
          null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
          null, null, null, null, null, null, null, null, null, null, null);

  public RenderSettings {
    RenderProfile.requireDayTimeInRange(dayTime);
  }

  private static RenderSettings of(Map<RenderSettingKey, Object> values) {
    return new RenderSettings(
        (Boolean) values.get(RenderSettingKey.GUI),
        (Boolean) values.get(RenderSettingKey.HUD),
        (Boolean) values.get(RenderSettingKey.CROSSHAIR),
        (Boolean) values.get(RenderSettingKey.HAND),
        (Boolean) values.get(RenderSettingKey.CHAT),
        (Boolean) values.get(RenderSettingKey.NAME_TAGS),
        (Long) values.get(RenderSettingKey.DAY_TIME),
        (Boolean) values.get(RenderSettingKey.DAYLIGHT_CYCLE),
        (WeatherKind) values.get(RenderSettingKey.WEATHER),
        (Boolean) values.get(RenderSettingKey.WEATHER_CYCLE),
        (ParticleLevel) values.get(RenderSettingKey.PARTICLES),
        (CloudMode) values.get(RenderSettingKey.CLOUDS),
        (Boolean) values.get(RenderSettingKey.TOASTS),
        (Boolean) values.get(RenderSettingKey.AUTOSAVE_INDICATOR),
        (Boolean) values.get(RenderSettingKey.FOG),
        (CameraPerspective) values.get(RenderSettingKey.PERSPECTIVE),
        (Boolean) values.get(RenderSettingKey.POINTER),
        (Boolean) values.get(RenderSettingKey.ACTION_BAR),
        (Boolean) values.get(RenderSettingKey.SCOREBOARD),
        (Integer) values.get(RenderSettingKey.BRIGHTNESS),
        (Integer) values.get(RenderSettingKey.RENDER_DISTANCE),
        (Integer) values.get(RenderSettingKey.SIMULATION_DISTANCE),
        (Integer) values.get(RenderSettingKey.SOUND_VOLUME),
        (Boolean) values.get(RenderSettingKey.SYSTEM_CURSOR),
        (Integer) values.get(RenderSettingKey.GUI_SCALE),
        (Boolean) values.get(RenderSettingKey.RECIPE_VIEWER));
  }

  public Object value(RenderSettingKey key) {
    return switch (key) {
      case GUI -> this.gui;
      case HUD -> this.hud;
      case CROSSHAIR -> this.crosshair;
      case HAND -> this.hand;
      case CHAT -> this.chat;
      case NAME_TAGS -> this.nameTags;
      case DAY_TIME -> this.dayTime;
      case DAYLIGHT_CYCLE -> this.daylightCycle;
      case WEATHER -> this.weather;
      case WEATHER_CYCLE -> this.weatherCycle;
      case PARTICLES -> this.particles;
      case CLOUDS -> this.clouds;
      case TOASTS -> this.toasts;
      case AUTOSAVE_INDICATOR -> this.autosaveIndicator;
      case FOG -> this.fog;
      case PERSPECTIVE -> this.perspective;
      case POINTER -> this.pointer;
      case ACTION_BAR -> this.actionBar;
      case SCOREBOARD -> this.scoreboard;
      case BRIGHTNESS -> this.brightness;
      case RENDER_DISTANCE -> this.renderDistance;
      case SIMULATION_DISTANCE -> this.simulationDistance;
      case SOUND_VOLUME -> this.soundVolume;
      case SYSTEM_CURSOR -> this.systemCursor;
      case GUI_SCALE -> this.guiScale;
      case RECIPE_VIEWER -> this.recipeViewer;
    };
  }

  public Set<RenderSettingKey> keys() {
    Set<RenderSettingKey> keys = EnumSet.noneOf(RenderSettingKey.class);
    keys.addAll(this.values().keySet());
    return keys;
  }

  public boolean isEmpty() {
    return this.values().isEmpty();
  }

  public boolean pinsWorld() {
    return this.keys().stream().anyMatch(RenderSettingKey::world);
  }

  public RenderSettings merge(RenderSettings overrides) {
    Map<RenderSettingKey, Object> values = this.values();
    values.putAll(overrides.values());
    return of(values);
  }

  public RenderSettings only(Collection<RenderSettingKey> keys) {
    Map<RenderSettingKey, Object> values = this.values();
    values.keySet().retainAll(keys);
    return of(values);
  }

  public RenderSettings without(Collection<RenderSettingKey> keys) {
    Map<RenderSettingKey, Object> values = this.values();
    values.keySet().removeAll(keys);
    return of(values);
  }

  public RenderSettings withGui(Boolean gui) {
    return this.with(RenderSettingKey.GUI, gui);
  }

  public RenderSettings withHud(Boolean hud) {
    return this.with(RenderSettingKey.HUD, hud);
  }

  public RenderSettings withCrosshair(Boolean crosshair) {
    return this.with(RenderSettingKey.CROSSHAIR, crosshair);
  }

  public RenderSettings withHand(Boolean hand) {
    return this.with(RenderSettingKey.HAND, hand);
  }

  public RenderSettings withChat(Boolean chat) {
    return this.with(RenderSettingKey.CHAT, chat);
  }

  public RenderSettings withNameTags(Boolean nameTags) {
    return this.with(RenderSettingKey.NAME_TAGS, nameTags);
  }

  public RenderSettings withDayTime(Long dayTime) {
    return this.with(RenderSettingKey.DAY_TIME, dayTime);
  }

  public RenderSettings withDaylightCycle(Boolean daylightCycle) {
    return this.with(RenderSettingKey.DAYLIGHT_CYCLE, daylightCycle);
  }

  public RenderSettings withWeather(WeatherKind weather) {
    return this.with(RenderSettingKey.WEATHER, weather);
  }

  public RenderSettings withWeatherCycle(Boolean weatherCycle) {
    return this.with(RenderSettingKey.WEATHER_CYCLE, weatherCycle);
  }

  public RenderSettings withParticles(ParticleLevel particles) {
    return this.with(RenderSettingKey.PARTICLES, particles);
  }

  public RenderSettings withClouds(CloudMode clouds) {
    return this.with(RenderSettingKey.CLOUDS, clouds);
  }

  public RenderSettings withToasts(Boolean toasts) {
    return this.with(RenderSettingKey.TOASTS, toasts);
  }

  public RenderSettings withAutosaveIndicator(Boolean autosaveIndicator) {
    return this.with(RenderSettingKey.AUTOSAVE_INDICATOR, autosaveIndicator);
  }

  public RenderSettings withFog(Boolean fog) {
    return this.with(RenderSettingKey.FOG, fog);
  }

  public RenderSettings withPerspective(CameraPerspective perspective) {
    return this.with(RenderSettingKey.PERSPECTIVE, perspective);
  }

  public RenderSettings withPointer(Boolean pointer) {
    return this.with(RenderSettingKey.POINTER, pointer);
  }

  public RenderSettings withActionBar(Boolean actionBar) {
    return this.with(RenderSettingKey.ACTION_BAR, actionBar);
  }

  public RenderSettings withScoreboard(Boolean scoreboard) {
    return this.with(RenderSettingKey.SCOREBOARD, scoreboard);
  }

  public RenderSettings withBrightness(Integer brightness) {
    return this.with(RenderSettingKey.BRIGHTNESS, brightness);
  }

  public RenderSettings withRenderDistance(Integer renderDistance) {
    return this.with(RenderSettingKey.RENDER_DISTANCE, renderDistance);
  }

  public RenderSettings withSimulationDistance(Integer simulationDistance) {
    return this.with(RenderSettingKey.SIMULATION_DISTANCE, simulationDistance);
  }

  public RenderSettings withSoundVolume(Integer soundVolume) {
    return this.with(RenderSettingKey.SOUND_VOLUME, soundVolume);
  }

  public RenderSettings withSystemCursor(Boolean systemCursor) {
    return this.with(RenderSettingKey.SYSTEM_CURSOR, systemCursor);
  }

  public RenderSettings withGuiScale(Integer guiScale) {
    return this.with(RenderSettingKey.GUI_SCALE, guiScale);
  }

  public RenderSettings withRecipeViewer(Boolean recipeViewer) {
    return this.with(RenderSettingKey.RECIPE_VIEWER, recipeViewer);
  }

  private RenderSettings with(RenderSettingKey key, Object value) {
    Map<RenderSettingKey, Object> values = this.values();
    if (value == null) {
      values.remove(key);
    } else {
      values.put(key, value);
    }

    return of(values);
  }

  private Map<RenderSettingKey, Object> values() {
    Map<RenderSettingKey, Object> values = new EnumMap<>(RenderSettingKey.class);
    for (RenderSettingKey key : RenderSettingKey.values()) {
      Object value = this.value(key);
      if (value != null) {
        values.put(key, value);
      }
    }

    return values;
  }
}
