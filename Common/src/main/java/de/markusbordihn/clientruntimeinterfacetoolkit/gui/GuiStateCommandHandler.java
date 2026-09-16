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

package de.markusbordihn.clientruntimeinterfacetoolkit.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import java.util.Objects;

public final class GuiStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.gui.get";

  private static final String PARAM_INCLUDE_INVISIBLE = "includeInvisible";
  private static final String PARAM_MAX_DEPTH = "maxDepth";
  private static final String PARAM_MAX_WIDGETS = "maxWidgets";

  private final GuiInspectionService guiInspectionService;

  public GuiStateCommandHandler(GuiInspectionService guiInspectionService) {
    this.guiInspectionService =
        Objects.requireNonNull(guiInspectionService, "guiInspectionService");
  }

  private static boolean bool(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  private static int bounded(JsonObject params, String name, int maximum) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a number.");
    }

    int requested = value.getAsInt();
    if (requested < 1 || requested > maximum) {
      throw new IllegalArgumentException(
          "Parameter "
              + name
              + " must be between 1 and "
              + maximum
              + " but was "
              + requested
              + ".");
    }

    return requested;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_GUI.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    GuiQuery query;
    try {
      query = this.parse(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return this.guiInspectionService.request(query);
  }

  private GuiQuery parse(JsonObject params) {
    GuiQuery query = this.guiInspectionService.defaultQuery();
    if (params.has(PARAM_INCLUDE_INVISIBLE)) {
      query = query.withIncludeInvisible(bool(params, PARAM_INCLUDE_INVISIBLE));
    }
    if (params.has(PARAM_MAX_DEPTH)) {
      query =
          query.withMaxDepth(
              bounded(params, PARAM_MAX_DEPTH, this.guiInspectionService.maxDepth()));
    }
    if (params.has(PARAM_MAX_WIDGETS)) {
      query =
          query.withMaxWidgets(
              bounded(params, PARAM_MAX_WIDGETS, this.guiInspectionService.maxWidgets()));
    }

    return query;
  }
}
