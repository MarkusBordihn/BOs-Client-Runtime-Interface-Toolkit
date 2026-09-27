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

package de.markusbordihn.clientruntimeinterfacetoolkit.render;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class RenderProfileService {

  public static final String TASK_NAME = RenderProfileCommandHandler.COMMAND;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final RenderProfileController renderProfileController;
  private final AtomicReference<String> owningSessionId = new AtomicReference<>();

  public RenderProfileService(
      ClientTaskExecutor clientTaskExecutor, RenderProfileController renderProfileController) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.renderProfileController = renderProfileController;
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The render profile was not applied before the deadline.");
    }

    log.error("Applying the render profile failed.", cause);
    return ApiError.internal();
  }

  public CommandResult request(String sessionId, RenderProfile profile) {
    if (this.renderProfileController == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(
              RenderProfileCommandHandler.COMMAND + ", no render profile controller is installed"));
    }

    if (profile.deterministic()) {
      this.owningSessionId.set(sessionId);
    } else {
      this.owningSessionId.set(null);
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                TASK_NAME,
                () -> this.renderProfileController.apply(profile))
            .thenApply(status -> CommandResult.ok(RenderResponses.profile(status)))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  public void sessionClosed(String sessionId) {
    if (this.renderProfileController == null
        || !this.owningSessionId.compareAndSet(sessionId, null)) {
      return;
    }

    this.clientTaskExecutor
        .submit(ThreadAffinity.CLIENT_TICK, TASK_NAME, this.renderProfileController::restore)
        .exceptionally(
            throwable -> {
              log.warn("Unable to restore the render profile of session {}.", sessionId, throwable);
              return null;
            });
  }

  public void stop() {
    this.owningSessionId.set(null);
  }
}
