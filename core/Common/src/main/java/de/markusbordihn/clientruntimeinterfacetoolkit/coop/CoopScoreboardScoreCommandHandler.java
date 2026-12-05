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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardScoreRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import java.util.Objects;

public final class CoopScoreboardScoreCommandHandler implements CommandHandler {

  public static final String COMMAND = "control.scoreboard.score";
  public static final String PARAM_ACTION = "action";
  public static final String PARAM_OBJECTIVE = "objective";
  public static final String PARAM_TARGET = "target";
  public static final String PARAM_VALUE = "value";

  private final CoopCommandService coopCommandService;

  public CoopScoreboardScoreCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WORLD_SETUP.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ScoreboardScoreAction action =
        Parameters.requiredEnum(params, PARAM_ACTION, ScoreboardScoreAction.class);
    int value =
        action == ScoreboardScoreAction.RESET
            ? Parameters.optionalBoundedInt(
                params, PARAM_VALUE, 0, Integer.MIN_VALUE, Integer.MAX_VALUE)
            : Parameters.requiredBoundedInt(
                params, PARAM_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
    CoopScoreboardScoreRequest request =
        new CoopScoreboardScoreRequest(
            action,
            Parameters.optionalText(
                params, PARAM_OBJECTIVE, CoopRequestValidator.MAX_SCOREBOARD_NAME_LENGTH),
            Parameters.optionalText(
                params, PARAM_TARGET, CoopRequestValidator.MAX_SCORE_HOLDER_LENGTH),
            value);

    return this.coopCommandService.dispatch(
        request, CoopScoreAcknowledgement.class, CoopResponses::score);
  }
}
