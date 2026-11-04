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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetRequest;
import java.util.Objects;

public final class CoopSceneResetCommandHandler implements CommandHandler {

  public static final String COMMAND = "control.world.reset";
  public static final String PARAM_RADIUS = "radius";
  public static final String PARAM_ENTITIES = "entities";
  public static final String PARAM_ENTITY_TYPES = "entityTypes";
  public static final String PARAM_KEEP_TAGS = "keepTags";
  public static final String PARAM_ITEMS = "items";
  public static final String PARAM_INVENTORY = "inventory";
  public static final String PARAM_EFFECTS = "effects";
  public static final String PARAM_FIRE = "fire";
  public static final String PARAM_HEALTH = "health";
  public static final String PARAM_FOOD = "food";
  public static final String PARAM_EXPERIENCE = "experience";

  private final CoopCommandService coopCommandService;

  public CoopSceneResetCommandHandler(CoopCommandService coopCommandService) {
    this.coopCommandService = Objects.requireNonNull(coopCommandService, "coopCommandService");
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.WORLD_SETUP.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CoopSceneResetRequest request =
        new CoopSceneResetRequest(
            Parameters.optionalBoundedInt(
                params,
                PARAM_RADIUS,
                CoopSceneResetRequest.DEFAULT_RADIUS,
                1,
                CoopSceneResetRequest.MAX_RADIUS),
            Parameters.optionalFlag(params, PARAM_ENTITIES, true),
            Parameters.optionalTexts(
                params,
                PARAM_ENTITY_TYPES,
                CoopSceneResetRequest.MAX_ENTRIES,
                CoopProtocol.MAX_STRING_BYTES),
            Parameters.optionalTexts(
                params,
                PARAM_KEEP_TAGS,
                CoopSceneResetRequest.MAX_ENTRIES,
                CoopProtocol.MAX_STRING_BYTES),
            Parameters.optionalFlag(params, PARAM_ITEMS, true),
            Parameters.optionalFlag(params, PARAM_INVENTORY, true),
            Parameters.optionalFlag(params, PARAM_EFFECTS, true),
            Parameters.optionalFlag(params, PARAM_FIRE, true),
            Parameters.optionalFlag(params, PARAM_HEALTH, true),
            Parameters.optionalFlag(params, PARAM_FOOD, true),
            Parameters.optionalFlag(params, PARAM_EXPERIENCE, false));

    return this.coopCommandService.dispatch(
        request, CoopSceneResetAcknowledgement.class, CoopResponses::sceneReset);
  }
}
