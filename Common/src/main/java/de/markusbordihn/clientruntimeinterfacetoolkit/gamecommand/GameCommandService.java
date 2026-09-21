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

package de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GameCommandService {

  public static final String TASK_NAME = GameCommandRunCommandHandler.COMMAND;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final RuntimeStateService runtimeStateService;
  private final GameCommandPolicy policy;
  private final GameCommandSender sender;

  public GameCommandService(
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      RuntimeStateService runtimeStateService,
      GameCommandSender sender,
      GameCommandGrants grants,
      BooleanSupplier coopControlGranted) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.policy = new GameCommandPolicy(config, grants, coopControlGranted);
    this.sender = sender;
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }
    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The command was not sent before the deadline.");
    }
    if (cause instanceof IllegalStateException) {
      return ApiError.playerUnavailable();
    }

    log.error("Sending a game command failed.", cause);
    return ApiError.internal();
  }

  public GameCommandPolicy policy() {
    return this.policy;
  }

  public CommandResult request(CommandContext context, GameCommandRequest request) {
    if (this.sender == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("command.run, no command sender is installed"));
    }

    Optional<ApiError> refusal = this.policy.refusalFor(request, context.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.send(context, request))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  private CommandResult send(CommandContext context, GameCommandRequest request) {
    RuntimeSnapshot snapshot = this.runtimeStateService.latest();
    Optional<ApiError> refusal = this.policy.refusalFor(request, snapshot.connectionMode());
    if (refusal.isPresent()) {
      return CommandResult.failed(refusal.get());
    }

    String releasedBy = this.policy.releasedBy(request).orElseThrow();
    log.info(
        "Session {} runs the game command /{} released by {}.",
        context.session().id(),
        request.command(),
        releasedBy);
    this.sender.send(request.command());

    return CommandResult.ok(GameCommandResponses.sent(request, releasedBy, snapshot.sequence()));
  }
}
