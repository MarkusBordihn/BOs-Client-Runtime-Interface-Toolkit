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

package de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldLeaveCommandHandler implements CommandHandler {

  public static final String COMMAND = "world.leave";
  public static final String TASK_NAME = COMMAND;
  public static final String FIELD_LEFT = "left";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final WorldLeaver worldLeaver;
  private final boolean allowMultiplayerControl;
  private final BooleanSupplier coopControlGranted;

  public WorldLeaveCommandHandler(
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      WorldLeaver worldLeaver,
      BooleanSupplier coopControlGranted) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.worldLeaver = worldLeaver;
    this.allowMultiplayerControl = config.allowMultiplayerControl();
    this.coopControlGranted = Objects.requireNonNull(coopControlGranted, "coopControlGranted");
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }
    if (cause instanceof TimeoutException) {
      return ApiError.timeout("Leaving the world did not start before the deadline.");
    }

    log.error("Leaving the world failed.", cause);
    return ApiError.internal();
  }

  private static CommandResult leftResult(boolean left) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_LEFT, left);
    return CommandResult.ok(result);
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CLIENT_LIFECYCLE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (this.worldLeaver == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no world leaver is installed"));
    }
    if (context.connectionMode() == ConnectionMode.MULTIPLAYER
        && !this.allowMultiplayerControl
        && !this.coopControlGranted.getAsBoolean()) {
      return CommandResult.failed(
          ApiError.policyDenied(
              "Leaving the world is denied on multiplayer servers, enable"
                  + " allow_multiplayer_control to change this."));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.leave(context))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  private CommandResult leave(CommandContext context) {
    boolean left = this.worldLeaver.leaveToTitleScreen();
    if (left) {
      log.info("Session {} left the world.", context.session().id());
    }

    return leftResult(left);
  }
}
