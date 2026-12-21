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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopBlockBreakAnswer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopBlockBreakCheckRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import java.util.Objects;

public final class CoopBlockBreakCheckCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.server.player.canBreak";

  private final CoopCommandService coopCommandService;

  public CoopBlockBreakCheckCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  private static int coordinate(JsonObject params, BlockPositionField field) {
    return Parameters.requiredBoundedInt(
        params, field.wireName(), Integer.MIN_VALUE, Integer.MAX_VALUE);
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_SERVER_PLAYER.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CoopBlockBreakCheckRequest request =
        new CoopBlockBreakCheckRequest(
            new BlockPositionSnapshot(
                coordinate(params, BlockPositionField.X),
                coordinate(params, BlockPositionField.Y),
                coordinate(params, BlockPositionField.Z)));

    return this.coopCommandService.dispatch(
        request, CoopBlockBreakAnswer.class, CoopResponses::blockBreak);
  }
}
