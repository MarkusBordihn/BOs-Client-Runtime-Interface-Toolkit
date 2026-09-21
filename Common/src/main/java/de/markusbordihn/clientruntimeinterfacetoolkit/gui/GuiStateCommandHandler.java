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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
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

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_GUI.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    GuiQuery query = this.parse(params);

    return this.guiInspectionService.request(query);
  }

  private GuiQuery parse(JsonObject params) {
    GuiQuery query = this.guiInspectionService.defaultQuery();

    return new GuiQuery(
        Parameters.optionalFlag(params, PARAM_INCLUDE_INVISIBLE, query.includeInvisible()),
        Parameters.optionalBoundedInt(
            params, PARAM_MAX_DEPTH, query.maxDepth(), 1, this.guiInspectionService.maxDepth()),
        Parameters.optionalBoundedInt(
            params,
            PARAM_MAX_WIDGETS,
            query.maxWidgets(),
            1,
            this.guiInspectionService.maxWidgets()));
  }
}
