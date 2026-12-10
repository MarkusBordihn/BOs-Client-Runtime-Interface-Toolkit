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

package de.markusbordihn.clientruntimeinterfacetoolkit.render;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import java.util.Objects;

public final class RenderSettingsSetCommandHandler implements CommandHandler {

  private final RenderSettingsService renderSettingsService;

  public RenderSettingsSetCommandHandler(RenderSettingsService renderSettingsService) {
    this.renderSettingsService =
        Objects.requireNonNull(renderSettingsService, "renderSettingsService");
  }

  public static RenderSettings settingsOf(JsonObject params) {
    for (String name : params.keySet()) {
      if (WireNamed.fromWireName(RenderSettingKey.class, name) == null) {
        throw new InvalidParameterException(
            "Parameter "
                + name
                + " is not a render setting, use one of "
                + WireNamed.wireNames(RenderSettingKey.class)
                + ".");
      }
    }

    Boolean gui = flagOf(params, RenderSettingKey.GUI);
    Boolean hud = flagOf(params, RenderSettingKey.HUD);
    Boolean crosshair = flagOf(params, RenderSettingKey.CROSSHAIR);
    Boolean hand = flagOf(params, RenderSettingKey.HAND);
    Boolean chat = flagOf(params, RenderSettingKey.CHAT);
    Boolean nameTags = flagOf(params, RenderSettingKey.NAME_TAGS);
    Long dayTime = Parameters.boxedWholeNumber(params, RenderSettingKey.DAY_TIME.wireName());
    Boolean daylightCycle = flagOf(params, RenderSettingKey.DAYLIGHT_CYCLE);
    WeatherKind weather = enumOf(params, RenderSettingKey.WEATHER, WeatherKind.class);
    Boolean weatherCycle = flagOf(params, RenderSettingKey.WEATHER_CYCLE);
    ParticleLevel particles = enumOf(params, RenderSettingKey.PARTICLES, ParticleLevel.class);
    CloudMode clouds = enumOf(params, RenderSettingKey.CLOUDS, CloudMode.class);
    Boolean toasts = flagOf(params, RenderSettingKey.TOASTS);
    Boolean autosaveIndicator = flagOf(params, RenderSettingKey.AUTOSAVE_INDICATOR);
    Boolean fog = flagOf(params, RenderSettingKey.FOG);
    CameraPerspective perspective =
        enumOf(params, RenderSettingKey.PERSPECTIVE, CameraPerspective.class);
    Boolean pointer = flagOf(params, RenderSettingKey.POINTER);
    Boolean actionBar = flagOf(params, RenderSettingKey.ACTION_BAR);
    Boolean scoreboard = flagOf(params, RenderSettingKey.SCOREBOARD);
    Integer brightness = percentOf(params, RenderSettingKey.BRIGHTNESS);
    Integer renderDistance =
        distanceOf(params, RenderSettingKey.RENDER_DISTANCE, RenderSettings.MINIMUM_RENDER_DISTANCE);
    Integer simulationDistance =
        distanceOf(
            params, RenderSettingKey.SIMULATION_DISTANCE, RenderSettings.MINIMUM_SIMULATION_DISTANCE);
    Integer soundVolume = percentOf(params, RenderSettingKey.SOUND_VOLUME);
    Boolean systemCursor = flagOf(params, RenderSettingKey.SYSTEM_CURSOR);
    Integer guiScale =
        Parameters.boxedBoundedInt(
            params, RenderSettingKey.GUI_SCALE.wireName(), 0, RenderSettings.MAXIMUM_GUI_SCALE);
    Boolean recipeViewer = flagOf(params, RenderSettingKey.RECIPE_VIEWER);
    RenderSettings settings =
        InvalidParameterException.rejecting(
            () ->
                new RenderSettings(
                    gui,
                    hud,
                    crosshair,
                    hand,
                    chat,
                    nameTags,
                    dayTime,
                    daylightCycle,
                    weather,
                    weatherCycle,
                    particles,
                    clouds,
                    toasts,
                    autosaveIndicator,
                    fog,
                    perspective,
                    pointer,
                    actionBar,
                    scoreboard,
                    brightness,
                    renderDistance,
                    simulationDistance,
                    soundVolume,
                    systemCursor,
                    guiScale,
                    recipeViewer));
    if (settings.isEmpty()) {
      throw new InvalidParameterException(
          "Name at least one of " + WireNamed.wireNames(RenderSettingKey.class) + ".");
    }

    return settings;
  }

  private static Boolean flagOf(JsonObject params, RenderSettingKey key) {
    return Parameters.boxedFlag(params, key.wireName());
  }

  private static Integer percentOf(JsonObject params, RenderSettingKey key) {
    return Parameters.boxedBoundedInt(params, key.wireName(), 0, RenderSettings.MAXIMUM_PERCENT);
  }

  private static Integer distanceOf(JsonObject params, RenderSettingKey key, int minimum) {
    return Parameters.boxedBoundedInt(
        params, key.wireName(), minimum, RenderSettings.MAXIMUM_DISTANCE);
  }

  private static <E extends Enum<E> & WireNamed> E enumOf(
      JsonObject params, RenderSettingKey key, Class<E> enumType) {
    return Parameters.boxedEnum(params, key.wireName(), enumType);
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RENDER_PROFILE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    RenderSettings settings = settingsOf(params);

    return this.renderSettingsService.set(context.session().id(), settings);
  }
}
