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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldCreation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldCreateCommandHandler implements CommandHandler {

  public static final String COMMAND = "world.create";
  public static final String TASK_NAME = COMMAND;
  public static final String PARAM_NAME = "name";
  public static final String PARAM_TYPE = "type";
  public static final String PARAM_GAME_MODE = "gameMode";
  public static final String PARAM_DIFFICULTY = "difficulty";
  public static final String PARAM_SEED = "seed";
  public static final String PARAM_CHEATS = "cheats";
  public static final String PARAM_GAME_RULES = "gameRules";
  public static final String FIELD_CREATING = "creating";
  public static final String FIELD_LEVEL_NAME = "levelName";
  public static final String FIELD_LEVEL_ID = "levelId";
  public static final String FIELD_SEED = "seed";
  public static final String DEFAULT_NAME = "Toolkit World";
  public static final int MAXIMUM_NAME_LENGTH = 64;
  public static final int MAXIMUM_GAME_RULES = 64;

  // JSON numbers are IEEE 754 doubles, a seed beyond 2^53 would come back changed.
  public static final long MAXIMUM_SEED = (1L << 53) - 1;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final WorldCreator worldCreator;

  public WorldCreateCommandHandler(ClientTaskExecutor clientTaskExecutor, WorldCreator worldCreator) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.worldCreator = worldCreator;
  }

  static WorldCreation creationOf(JsonObject params) {
    String levelName = Parameters.optionalText(params, PARAM_NAME, MAXIMUM_NAME_LENGTH);
    return new WorldCreation(
        levelName == null ? DEFAULT_NAME : levelName,
        Parameters.optionalEnum(params, PARAM_TYPE, WorldType.FLAT),
        Parameters.optionalEnum(params, PARAM_GAME_MODE, GameMode.CREATIVE),
        Parameters.optionalEnum(params, PARAM_DIFFICULTY, Difficulty.PEACEFUL),
        seedOf(params),
        Parameters.optionalFlag(params, PARAM_CHEATS, true),
        gameRulesOf(Parameters.optionalObject(params, PARAM_GAME_RULES)));
  }

  private static long seedOf(JsonObject params) {
    Long seed = Parameters.boxedWholeNumber(params, PARAM_SEED);
    if (seed == null) {
      return ThreadLocalRandom.current().nextLong(-MAXIMUM_SEED, MAXIMUM_SEED + 1);
    }
    if (Math.abs(seed) > MAXIMUM_SEED) {
      throw new InvalidParameterException(
          "Parameter "
              + PARAM_SEED
              + " must be between "
              + -MAXIMUM_SEED
              + " and "
              + MAXIMUM_SEED
              + " but was "
              + seed
              + ".");
    }

    return seed;
  }

  private static Map<String, String> gameRulesOf(JsonObject gameRules) {
    if (gameRules == null) {
      return Map.of();
    }
    if (gameRules.size() > MAXIMUM_GAME_RULES) {
      throw new InvalidParameterException(
          "Parameter " + PARAM_GAME_RULES + " must hold at most " + MAXIMUM_GAME_RULES + " rules.");
    }

    Map<String, String> values = new LinkedHashMap<>();
    for (Map.Entry<String, JsonElement> gameRule : gameRules.entrySet()) {
      values.put(gameRule.getKey(), gameRuleValueOf(gameRule.getKey(), gameRule.getValue()));
    }

    return values;
  }

  private static String gameRuleValueOf(String name, JsonElement value) {
    if (value.isJsonPrimitive()) {
      JsonPrimitive primitive = value.getAsJsonPrimitive();
      if (primitive.isBoolean()) {
        return Boolean.toString(primitive.getAsBoolean());
      }
      if (primitive.isNumber()
          && primitive.getAsDouble() == Math.rint(primitive.getAsDouble())
          && Math.abs(primitive.getAsDouble()) <= Integer.MAX_VALUE) {
        return Integer.toString(primitive.getAsInt());
      }
    }

    throw new InvalidParameterException(
        "Parameter "
            + PARAM_GAME_RULES
            + " must map "
            + name
            + " to a boolean or a whole number.");
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }
    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The world creation did not start before the deadline.");
    }
    if (cause instanceof IllegalArgumentException) {
      return ApiError.invalidParams(cause.getMessage());
    }
    if (cause instanceof IllegalStateException) {
      return new ApiError(ApiErrorCode.CAPABILITY_UNAVAILABLE, cause.getMessage());
    }

    log.error("Creating a world failed.", cause);
    return ApiError.internal();
  }

  private static JsonObject creatingResult(WorldCreation creation, String levelId) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_CREATING, true);
    result.addProperty(FIELD_LEVEL_NAME, creation.levelName());
    result.addProperty(FIELD_LEVEL_ID, levelId);
    result.addProperty(FIELD_SEED, creation.seed());
    return result;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CLIENT_LIFECYCLE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (this.worldCreator == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no world creator is installed"));
    }

    WorldCreation creation = creationOf(params);
    if (context.connectionMode().hasWorld()) {
      return CommandResult.failed(
          new ApiError(
              ApiErrorCode.CAPABILITY_UNAVAILABLE,
              "A world is loaded, leave it before creating another one."));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK, TASK_NAME, () -> this.startCreating(context, creation))
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  private CommandResult startCreating(CommandContext context, WorldCreation creation) {
    String levelId = this.worldCreator.startCreatingInFreeFolder(creation);
    log.info(
        "Session {} creates the {} world {} in the save folder {}.",
        context.session().id(),
        creation.worldType().wireName(),
        creation.levelName(),
        levelId);

    return CommandResult.ok(creatingResult(creation, levelId));
  }
}
