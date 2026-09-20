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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import java.util.Objects;

public final class RenderProfileCommandHandler implements CommandHandler {

  public static final String COMMAND = "render.profile";
  public static final String PARAM_PRESET = "preset";
  public static final String PARAM_DAY_TIME = "dayTime";
  public static final String PARAM_WEATHER = "weather";

  private final RenderProfileService renderProfileService;

  public RenderProfileCommandHandler(RenderProfileService renderProfileService) {
    this.renderProfileService =
        Objects.requireNonNull(renderProfileService, "renderProfileService");
  }

  private static String text(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (value == null || value.isJsonNull()) {
      return null;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a string.");
    }

    return value.getAsString();
  }

  private static RenderProfilePreset preset(JsonObject params) {
    String wireName = text(params, PARAM_PRESET);
    if (wireName == null) {
      return RenderProfilePreset.DETERMINISTIC;
    }
    RenderProfilePreset preset = RenderProfilePreset.fromWireName(wireName);
    if (preset == null) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_PRESET + " must name a known preset but was " + wireName + ".");
    }

    return preset;
  }

  private static WeatherKind weather(JsonObject params) {
    String wireName = text(params, PARAM_WEATHER);
    if (wireName == null) {
      return null;
    }
    WeatherKind weather = WeatherKind.fromWireName(wireName);
    if (weather == null) {
      throw new IllegalArgumentException(
          "Parameter " + PARAM_WEATHER + " must name a known weather but was " + wireName + ".");
    }

    return weather;
  }

  private static Long dayTime(JsonObject params) {
    JsonElement value = params.get(PARAM_DAY_TIME);
    if (value == null || value.isJsonNull()) {
      return null;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Parameter " + PARAM_DAY_TIME + " must be a number.");
    }

    return value.getAsLong();
  }

  private static RenderProfile profileOf(JsonObject params) {
    RenderProfilePreset preset = preset(params);
    Long dayTime = dayTime(params);
    WeatherKind weather = weather(params);
    if (preset == RenderProfilePreset.VANILLA) {
      if (dayTime != null || weather != null) {
        throw new IllegalArgumentException(
            "Parameter "
                + PARAM_PRESET
                + " vanilla puts every value back and takes no "
                + PARAM_DAY_TIME
                + " or "
                + PARAM_WEATHER
                + ".");
      }

      return RenderProfile.VANILLA;
    }

    RenderProfile profile = RenderProfile.DETERMINISTIC;
    if (dayTime != null) {
      profile = profile.withDayTime(dayTime);
    }
    if (weather != null) {
      profile = profile.withWeather(weather);
    }

    return profile;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.RENDER_PROFILE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    RenderProfile profile;
    try {
      profile = profileOf(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return this.renderProfileService.request(context.session().id(), profile);
  }
}
