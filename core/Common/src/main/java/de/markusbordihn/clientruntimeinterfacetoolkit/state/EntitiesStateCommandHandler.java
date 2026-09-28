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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class EntitiesStateCommandHandler implements CommandHandler {

  public static final String COMMAND = "state.entities.get";
  public static final String PARAM_RADIUS = "radius";
  public static final String PARAM_TYPE = "type";
  public static final String PARAM_UUID = "uuid";
  public static final String PARAM_MAX_RESULTS = "maxResults";

  private static final int MAXIMUM_TYPE_LENGTH = 128;
  private static final int UUID_LENGTH = 36;
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final RuntimeStateService runtimeStateService;
  private final ClientTaskExecutor clientTaskExecutor;
  private final EntityInspector entityInspector;

  public EntitiesStateCommandHandler(
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      EntityInspector entityInspector) {
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.entityInspector = entityInspector;
  }

  private static EntityQuery queryOf(JsonObject params) {
    return new EntityQuery(
        Parameters.optionalBoundedInt(
            params, PARAM_RADIUS, EntityQuery.DEFAULT_RADIUS, 1, EntityQuery.MAXIMUM_RADIUS),
        Parameters.optionalText(params, PARAM_TYPE, MAXIMUM_TYPE_LENGTH),
        uuidOf(params),
        Parameters.optionalBoundedInt(
            params,
            PARAM_MAX_RESULTS,
            EntityQuery.DEFAULT_RESULTS,
            1,
            EntityQuery.MAXIMUM_RESULTS));
  }

  private static String uuidOf(JsonObject params) {
    String uuid = Parameters.optionalText(params, PARAM_UUID, UUID_LENGTH);
    if (uuid == null) {
      return null;
    }

    try {
      return UUID.fromString(uuid).toString();
    } catch (IllegalArgumentException e) {
      throw new InvalidParameterException("Parameter " + PARAM_UUID + " must be a UUID.");
    }
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The entities were not read before the deadline.");
    }

    log.error("Reading the entities failed.", cause);
    return ApiError.internal();
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.STATE_ENTITIES.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    EntityQuery query = queryOf(params);
    if (this.entityInspector == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no entity inspector is installed"));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, COMMAND, () -> this.entityInspector.inspect(query))
            .thenApply(
                entities ->
                    CommandResult.ok(
                        StateResponses.entities(this.runtimeStateService.latest(), entities)))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }
}
