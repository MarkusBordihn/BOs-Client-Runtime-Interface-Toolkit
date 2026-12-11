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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorldAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class WorldOpenCommandHandler implements CommandHandler {

  public static final String COMMAND = "world.open";
  public static final String TASK_NAME = COMMAND;
  public static final String PARAM_LEVEL_ID = "levelId";
  public static final String PARAM_NAME = "name";
  public static final String FIELD_OPENING = "opening";
  public static final String FIELD_LEVEL_ID = "levelId";
  public static final String FIELD_LEVEL_NAME = "levelName";

  private static final int MAXIMUM_TEXT_LENGTH = 255;
  private static final int MAXIMUM_LISTED_WORLDS = 8;
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final ClientTaskExecutor clientTaskExecutor;
  private final WorldOpener worldOpener;

  public WorldOpenCommandHandler(ClientTaskExecutor clientTaskExecutor, WorldOpener worldOpener) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.worldOpener = worldOpener;
  }

  private static SavedWorld worldToOpen(
      List<SavedWorld> savedWorlds, String levelId, String levelName) {
    List<SavedWorld> matches =
        savedWorlds.stream()
            .filter(
                savedWorld ->
                    levelId == null
                        ? savedWorld.levelName().equals(levelName)
                        : savedWorld.levelId().equals(levelId))
            .toList();
    if (matches.isEmpty()) {
      throw new IllegalArgumentException(
          "No saved world has the "
              + (levelId == null ? PARAM_NAME + " " + levelName : "folder " + levelId)
              + ". Saved worlds: "
              + listingOf(savedWorlds)
              + ".");
    }

    if (matches.size() > 1) {
      throw new IllegalArgumentException(
          "Several saved worlds are named "
              + levelName
              + ", open one by "
              + PARAM_LEVEL_ID
              + ": "
              + listingOf(matches)
              + ".");
    }

    SavedWorld savedWorld = matches.get(0);
    if (savedWorld.availability() != SavedWorldAvailability.OPENABLE) {
      throw new IllegalStateException(
          "The saved world " + savedWorld.levelId() + " " + refusalOf(savedWorld) + ".");
    }

    return savedWorld;
  }

  private static String refusalOf(SavedWorld savedWorld) {
    return switch (savedWorld.availability()) {
      case LOCKED -> "is open in another game";
      case NEEDS_CONVERSION -> "needs a manual conversion in the world list first";
      case INCOMPATIBLE -> "was saved by the incompatible version " + savedWorld.versionName();
      case NEWER_VERSION ->
          "was saved by the newer version "
              + savedWorld.versionName()
              + "; open it once from the world list to confirm the downgrade";
      case OPENABLE -> "can be opened";
    };
  }

  private static String listingOf(List<SavedWorld> savedWorlds) {
    if (savedWorlds.isEmpty()) {
      return "none";
    }

    String listing =
        savedWorlds.stream()
            .limit(MAXIMUM_LISTED_WORLDS)
            .map(savedWorld -> savedWorld.levelId() + " (" + savedWorld.levelName() + ")")
            .collect(Collectors.joining(", "));
    if (savedWorlds.size() > MAXIMUM_LISTED_WORLDS) {
      return listing + ", ...";
    }

    return listing;
  }

  private static JsonObject openingResult(SavedWorld savedWorld) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_OPENING, true);
    result.addProperty(FIELD_LEVEL_ID, savedWorld.levelId());
    result.addProperty(FIELD_LEVEL_NAME, savedWorld.levelName());
    return result;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CLIENT_LIFECYCLE.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    if (this.worldOpener == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no world opener is installed"));
    }

    String levelId = Parameters.optionalText(params, PARAM_LEVEL_ID, MAXIMUM_TEXT_LENGTH);
    String levelName = Parameters.optionalText(params, PARAM_NAME, MAXIMUM_TEXT_LENGTH);
    if ((levelId == null) == (levelName == null)) {
      throw new InvalidParameterException(
          "Exactly one of " + PARAM_LEVEL_ID + " and " + PARAM_NAME + " is required.");
    }

    if (context.connectionMode().hasWorld()) {
      return CommandResult.failed(
          new ApiError(
              ApiErrorCode.CAPABILITY_UNAVAILABLE,
              "A world is loaded, leave it before opening another one."));
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                TASK_NAME,
                this.worldOpener::listSavedWorldsMostRecentFirst)
            .thenCompose(Function.identity())
            .thenCompose(
                savedWorlds -> {
                  SavedWorld savedWorld = worldToOpen(savedWorlds, levelId, levelName);
                  return this.clientTaskExecutor.submit(
                      ThreadAffinity.CLIENT_TICK,
                      TASK_NAME,
                      () -> this.startOpening(context, savedWorld));
                })
            .exceptionally(
                ClientTaskFailures.refusedOrFailedResult(
                    "Opening the world did not start before the deadline.",
                    "Opening a world failed."));

    return CommandResult.deferred(result);
  }

  private CommandResult startOpening(CommandContext context, SavedWorld savedWorld) {
    this.worldOpener.startOpening(savedWorld.levelId());
    log.info(
        "Session {} opens the world {} from the save folder {}.",
        context.session().id(),
        savedWorld.levelName(),
        savedWorld.levelId());

    return CommandResult.ok(openingResult(savedWorld));
  }
}
