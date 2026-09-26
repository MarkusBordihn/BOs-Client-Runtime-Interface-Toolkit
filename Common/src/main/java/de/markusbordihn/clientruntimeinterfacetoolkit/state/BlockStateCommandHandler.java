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
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class BlockStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.block.get";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final BlockInspector blockInspector;

  public BlockStateCommandHandler(
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      BlockInspector blockInspector) {
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.blockInspector = blockInspector;
  }

  private static int coordinate(JsonObject params, BlockPositionField field) {
    return Parameters.requiredBoundedInt(
        params, field.wireName(), Integer.MIN_VALUE, Integer.MAX_VALUE);
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The block was not read before the deadline.");
    }

    log.error("Reading the block failed.", cause);
    return ApiError.internal();
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_BLOCK.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    BlockPositionSnapshot position =
        new BlockPositionSnapshot(
            coordinate(params, BlockPositionField.X),
            coordinate(params, BlockPositionField.Y),
            coordinate(params, BlockPositionField.Z));
    if (this.blockInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no block inspector is installed"));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK, COMMAND, () -> this.blockInspector.inspect(position))
            .thenApply(
                block ->
                    CommandResult.ok(
                        StateResponses.block(this.runtimeStateService.latest(), block)))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }
}
