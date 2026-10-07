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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import java.util.Objects;

public final class CoopSpawnCommandHandler implements CommandHandler {

  public static final String COMMAND = "control.entity.spawn";
  public static final String PARAM_TYPE = "type";
  public static final String PARAM_X = "x";
  public static final String PARAM_Y = "y";
  public static final String PARAM_Z = "z";
  public static final String PARAM_YAW = "yaw";
  public static final String PARAM_PITCH = "pitch";
  public static final String PARAM_NBT = "nbt";
  public static final String PARAM_NO_AI = "noAi";

  private final CoopCommandService coopCommandService;

  public CoopSpawnCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WORLD_SETUP.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CoopSpawnRequest request =
        new CoopSpawnRequest(
            Parameters.requiredText(params, PARAM_TYPE, CoopProtocol.MAX_STRING_BYTES),
            Parameters.requiredNumber(params, PARAM_X),
            Parameters.requiredNumber(params, PARAM_Y),
            Parameters.requiredNumber(params, PARAM_Z),
            (float) Parameters.optionalNumber(params, PARAM_YAW, 0.0d),
            (float) Parameters.optionalNumber(params, PARAM_PITCH, 0.0d),
            Objects.requireNonNullElse(
                Parameters.optionalText(params, PARAM_NBT, CoopProtocol.MAX_NBT_BYTES),
                CoopSpawnRequest.NO_NBT),
            Parameters.optionalFlag(params, PARAM_NO_AI, false));

    return this.coopCommandService.dispatch(
        request, CoopEntityAcknowledgement.class, CoopResponses::spawned);
  }
}
