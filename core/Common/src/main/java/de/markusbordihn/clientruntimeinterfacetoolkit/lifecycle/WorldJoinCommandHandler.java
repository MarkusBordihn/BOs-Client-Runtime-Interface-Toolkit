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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldJoinCommandHandler implements CommandHandler {

  public static final String COMMAND = "world.join";
  public static final String TASK_NAME = COMMAND;
  public static final String PARAM_ADDRESS = "address";
  public static final String FIELD_JOINING = "joining";
  public static final String FIELD_ADDRESS = "address";
  public static final int MAXIMUM_ADDRESS_LENGTH = 255;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final ServerJoiner serverJoiner;

  public WorldJoinCommandHandler(ClientTaskExecutor clientTaskExecutor, ServerJoiner serverJoiner) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.serverJoiner = serverJoiner;
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = ClientTaskFailures.causeOf(throwable);
    if (cause instanceof IllegalArgumentException) {
      return ApiError.invalidParams(cause.getMessage());
    }

    if (cause instanceof IllegalStateException) {
      return new ApiError(ApiErrorCode.CAPABILITY_UNAVAILABLE, cause.getMessage());
    }

    return ClientTaskFailures.apiErrorOf(
        cause,
        "Joining the server did not start before the deadline.",
        "Joining the server failed.");
  }

  private static JsonObject joiningResult(String address) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_JOINING, true);
    result.addProperty(FIELD_ADDRESS, address);
    return result;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CLIENT_LIFECYCLE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (this.serverJoiner == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no server joiner is installed"));
    }

    String address = Parameters.requiredText(params, PARAM_ADDRESS, MAXIMUM_ADDRESS_LENGTH).trim();
    if (context.connectionMode().hasWorld()) {
      return CommandResult.failed(
          new ApiError(
              ApiErrorCode.CAPABILITY_UNAVAILABLE,
              "A world is loaded, leave it before joining a server."));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.startJoining(context, address))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  private CommandResult startJoining(CommandContext context, String address) {
    this.serverJoiner.startJoining(address);
    log.info("Session {} joins the server {}.", context.session().id(), address);

    return CommandResult.ok(joiningResult(address));
  }
}
