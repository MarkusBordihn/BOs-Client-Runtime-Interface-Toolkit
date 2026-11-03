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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopChangeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardObjectiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardObjectiveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardRenderType;
import java.util.Objects;

public final class CoopScoreboardObjectiveCommandHandler implements CommandHandler {

  public static final String COMMAND = "control.scoreboard.objective";
  public static final String PARAM_ACTION = "action";
  public static final String PARAM_NAME = "name";
  public static final String PARAM_CRITERION = "criterion";
  public static final String PARAM_DISPLAY_NAME = "displayName";
  public static final String PARAM_RENDER_TYPE = "renderType";

  private final CoopCommandService coopCommandService;

  public CoopScoreboardObjectiveCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WORLD_SETUP.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CoopScoreboardObjectiveRequest request =
        new CoopScoreboardObjectiveRequest(
            Parameters.requiredEnum(params, PARAM_ACTION, ScoreboardObjectiveAction.class),
            Parameters.requiredText(
                params, PARAM_NAME, CoopRequestValidator.MAX_SCOREBOARD_NAME_LENGTH),
            Parameters.optionalString(
                params, PARAM_CRITERION, CoopScoreboardObjectiveRequest.DEFAULT_CRITERION),
            Parameters.optionalText(
                params, PARAM_DISPLAY_NAME, CoopRequestValidator.MAX_SCOREBOARD_TEXT_LENGTH),
            Parameters.boxedEnum(params, PARAM_RENDER_TYPE, ScoreboardRenderType.class));

    return this.coopCommandService.dispatch(
        request, CoopChangeAcknowledgement.class, CoopResponses::changed);
  }
}
