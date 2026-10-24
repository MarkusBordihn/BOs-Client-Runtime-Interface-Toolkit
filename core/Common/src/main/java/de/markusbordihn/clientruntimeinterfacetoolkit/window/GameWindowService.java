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

package de.markusbordihn.clientruntimeinterfacetoolkit.window;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class GameWindowService {

  public static final String SET_COMMAND = "window.set";
  public static final String RESET_COMMAND = "window.reset";
  public static final String PARAM_STATE = "state";

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final GameWindowController gameWindowController;
  private final AtomicReference<String> owningSessionId = new AtomicReference<>();

  public GameWindowService(
      ClientTaskExecutor clientTaskExecutor, GameWindowController gameWindowController) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.gameWindowController = gameWindowController;
  }

  private static CommandResult unavailable(String command) {
    return CommandResult.failed(
        ApiError.capabilityUnavailable(command + ", no game window controller is installed"));
  }

  private static JsonObject heldState(WindowState state) {
    JsonObject result = new JsonObject();
    result.add(
        PARAM_STATE, state == null ? JsonNull.INSTANCE : new JsonPrimitive(state.wireName()));
    return result;
  }

  private static CommandResult refusedWhileBusy(
      Throwable throwable, String timeoutMessage, String failureMessage) {
    Throwable cause = ClientTaskFailures.causeOf(throwable);
    if (cause instanceof GameWindowBusyException) {
      return CommandResult.failed(ApiError.policyDenied(cause.getMessage()));
    }

    return CommandResult.failed(
        ClientTaskFailures.apiErrorOf(cause, timeoutMessage, failureMessage));
  }

  public CommandResult set(String sessionId, WindowState state) {
    if (this.gameWindowController == null) {
      return unavailable(SET_COMMAND);
    }

    this.owningSessionId.set(sessionId);
    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                SET_COMMAND,
                () -> {
                  this.gameWindowController.apply(state);
                  return CommandResult.ok(heldState(state));
                })
            .exceptionally(
                throwable ->
                    refusedWhileBusy(
                        throwable,
                        "The game window state was not changed before the deadline.",
                        "Changing the game window state failed."));

    return CommandResult.deferred(result);
  }

  public CommandResult reset() {
    if (this.gameWindowController == null) {
      return unavailable(RESET_COMMAND);
    }

    this.owningSessionId.set(null);
    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                RESET_COMMAND,
                () -> {
                  this.gameWindowController.reset();
                  return CommandResult.ok(heldState(null));
                })
            .exceptionally(
                throwable ->
                    refusedWhileBusy(
                        throwable,
                        "The game window was not restored before the deadline.",
                        "Restoring the game window failed."));

    return CommandResult.deferred(result);
  }

  public void sessionClosed(String sessionId) {
    if (this.gameWindowController == null
        || !this.owningSessionId.compareAndSet(sessionId, null)) {
      return;
    }

    this.clientTaskExecutor
        .submit(
            ThreadAffinity.CLIENT_TICK,
            RESET_COMMAND,
            () -> {
              this.gameWindowController.reset();
              return null;
            })
        .exceptionally(
            throwable -> {
              log.warn("Unable to restore the game window of session {}.", sessionId, throwable);
              return null;
            });
  }

  public void stop() {
    this.owningSessionId.set(null);
  }
}
