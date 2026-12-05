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


package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import java.util.Objects;

public final class CoopWeatherCommandHandler implements CommandHandler {

  public static final String COMMAND = "control.world.weather";
  public static final String PARAM_WEATHER = "weather";
  public static final String PARAM_DURATION_TICKS = "durationTicks";

  private final CoopCommandService coopCommandService;

  public CoopWeatherCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WORLD_SETUP.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CoopWeatherRequest request =
        new CoopWeatherRequest(
            Parameters.requiredEnum(params, PARAM_WEATHER, WeatherKind.class),
            Parameters.optionalBoundedInt(
                params,
                PARAM_DURATION_TICKS,
                CoopWeatherRequest.DEFAULT_DURATION_TICKS,
                1,
                CoopWeatherRequest.MAX_DURATION_TICKS));

    return this.coopCommandService.dispatch(
        request, CoopWeatherAcknowledgement.class, CoopResponses::weather);
  }
}
