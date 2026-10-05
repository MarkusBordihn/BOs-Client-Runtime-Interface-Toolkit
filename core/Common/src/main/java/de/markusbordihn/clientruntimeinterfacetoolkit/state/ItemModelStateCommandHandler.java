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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemModelSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class ItemModelStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.itemModel.get";
  public static final String PARAM_ITEM = "item";

  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final ItemModelInspector itemModelInspector;

  public ItemModelStateCommandHandler(
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      ItemModelInspector itemModelInspector) {
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.itemModelInspector = itemModelInspector;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_ITEM_MODEL.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    String item = Parameters.requiredString(params, PARAM_ITEM);
    if (this.itemModelInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no item model inspector is installed"));
    }

    if (!this.runtimeStateService.latest().connectionMode().hasWorld()) {
      return CommandResult.failed(ApiError.worldNotLoaded(COMMAND));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                COMMAND,
                () -> this.itemModelInspector.inspectRegisteredItem(item))
            .thenApply(itemModel -> this.resultOf(item, itemModel))
            .exceptionally(
                ClientTaskFailures.failedResult(
                    "The item model was not read before the deadline.",
                    "Reading the item model failed."));

    return CommandResult.deferred(result);
  }

  private CommandResult resultOf(String item, Optional<ItemModelSnapshot> itemModel) {
    if (itemModel.isEmpty()) {
      return CommandResult.failed(ApiError.invalidParams("Item " + item + " is not registered."));
    }

    return CommandResult.ok(
        StateResponses.itemModel(this.runtimeStateService.latest(), itemModel.get()));
  }
}
