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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.SavedWorldField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class WorldListCommandHandler implements CommandHandler {

  public static final String COMMAND = "world.list";
  public static final String TASK_NAME = COMMAND;
  public static final String FIELD_WORLDS = "worlds";

  private final ClientTaskExecutor clientTaskExecutor;
  private final WorldOpener worldOpener;

  public WorldListCommandHandler(ClientTaskExecutor clientTaskExecutor, WorldOpener worldOpener) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.worldOpener = worldOpener;
  }

  private static JsonObject listedResult(List<SavedWorld> savedWorlds) {
    JsonArray worlds = new JsonArray();
    savedWorlds.forEach(savedWorld -> worlds.add(describe(savedWorld)));
    JsonObject result = new JsonObject();
    result.add(FIELD_WORLDS, worlds);
    return result;
  }

  private static JsonObject describe(SavedWorld savedWorld) {
    JsonObject described = new JsonObject();
    described.addProperty(SavedWorldField.LEVEL_ID.wireName(), savedWorld.levelId());
    described.addProperty(SavedWorldField.LEVEL_NAME.wireName(), savedWorld.levelName());
    described.addProperty(
        SavedWorldField.LAST_PLAYED_EPOCH_MILLIS.wireName(), savedWorld.lastPlayedEpochMillis());
    described.addProperty(SavedWorldField.GAME_MODE.wireName(), savedWorld.gameMode().wireName());
    described.addProperty(SavedWorldField.HARDCORE.wireName(), savedWorld.hardcore());
    described.addProperty(SavedWorldField.CHEATS.wireName(), savedWorld.cheats());
    described.addProperty(SavedWorldField.EXPERIMENTAL.wireName(), savedWorld.experimental());
    described.addProperty(SavedWorldField.VERSION_NAME.wireName(), savedWorld.versionName());
    described.addProperty(
        SavedWorldField.AVAILABILITY.wireName(), savedWorld.availability().wireName());
    return described;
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

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                TASK_NAME,
                this.worldOpener::listSavedWorldsMostRecentFirst)
            .thenCompose(Function.identity())
            .thenApply(savedWorlds -> CommandResult.ok(listedResult(savedWorlds)))
            .exceptionally(
                ClientTaskFailures.refusedOrFailedResult(
                    "The saved worlds were not listed before the deadline.",
                    "Listing worlds failed."));

    return CommandResult.deferred(result);
  }
}
