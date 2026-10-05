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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.HudVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import java.util.Objects;

public final class RenderProfileCommandHandler implements CommandHandler {

  public static final String COMMAND = "render.profile";
  public static final String PARAM_PRESET = "preset";
  public static final String PARAM_DAY_TIME = "dayTime";
  public static final String PARAM_WEATHER = "weather";
  public static final String PARAM_HUD = "hud";
  public static final String PARAM_PERSPECTIVE = "perspective";

  private final RenderSettingsService renderSettingsService;

  public RenderProfileCommandHandler(RenderSettingsService renderSettingsService) {
    this.renderSettingsService =
        Objects.requireNonNull(renderSettingsService, "renderSettingsService");
  }

  private static RenderProfile profileOf(JsonObject params) {
    RenderProfilePreset preset =
        Parameters.optionalEnum(params, PARAM_PRESET, RenderProfilePreset.DETERMINISTIC);
    Long dayTime = Parameters.boxedWholeNumber(params, PARAM_DAY_TIME);
    WeatherKind weather = Parameters.boxedEnum(params, PARAM_WEATHER, WeatherKind.class);
    HudVisibility hud = Parameters.boxedEnum(params, PARAM_HUD, HudVisibility.class);
    CameraPerspective perspective =
        Parameters.boxedEnum(params, PARAM_PERSPECTIVE, CameraPerspective.class);
    if (preset == RenderProfilePreset.VANILLA) {
      if (dayTime != null || weather != null || hud != null || perspective != null) {
        throw new InvalidParameterException(
            "Parameter "
                + PARAM_PRESET
                + " vanilla puts every value back and takes no "
                + PARAM_DAY_TIME
                + ", "
                + PARAM_WEATHER
                + ", "
                + PARAM_HUD
                + " or "
                + PARAM_PERSPECTIVE
                + ".");
      }

      return RenderProfile.VANILLA;
    }

    return InvalidParameterException.rejecting(
        () -> {
          RenderProfile profile = RenderProfile.DETERMINISTIC;
          if (dayTime != null) {
            profile = profile.withDayTime(dayTime);
          }
          if (weather != null) {
            profile = profile.withWeather(weather);
          }
          if (hud != null) {
            profile = profile.withHud(hud);
          }
          if (perspective != null) {
            profile = profile.withPerspective(perspective);
          }

          return profile;
        });
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RENDER_PROFILE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    RenderProfile profile = profileOf(params);

    return this.renderSettingsService.profile(context.session().id(), profile);
  }
}
