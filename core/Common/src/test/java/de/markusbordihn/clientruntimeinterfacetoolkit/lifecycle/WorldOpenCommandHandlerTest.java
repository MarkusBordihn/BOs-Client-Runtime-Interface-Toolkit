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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorld;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.SavedWorldAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldOpenCommandHandlerTest {

  private static final SavedWorld SHOWCASE =
      savedWorld("Showcase", "Daily Rewards Showcase", SavedWorldAvailability.OPENABLE);
  private static final SavedWorld FIRST_TAKE =
      savedWorld("Take", "Take", SavedWorldAvailability.OPENABLE);
  private static final SavedWorld SECOND_TAKE =
      savedWorld("Take (1)", "Take", SavedWorldAvailability.OPENABLE);
  private static final SavedWorld LOCKED =
      savedWorld("Locked", "Locked", SavedWorldAvailability.LOCKED);

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RecordingWorldOpener worldOpener =
      new RecordingWorldOpener(List.of(SHOWCASE, FIRST_TAKE, SECOND_TAKE, LOCKED));

  private static SavedWorld savedWorld(
      String levelId, String levelName, SavedWorldAvailability availability) {
    return new SavedWorld(
        levelId, levelName, 0L, GameMode.CREATIVE, false, true, false, "1.20.1", availability);
  }

  @Test
  @DisplayName("A world named in the list is opened on the client tick after listing")
  void namedWorldOpensOnTheClientTick() {
    CommandResult.Deferred deferred =
        this.handled(
            CommandFixtures.params(WorldOpenCommandHandler.PARAM_NAME, "Daily Rewards Showcase"));

    this.drainTwice();

    Assertions.assertEquals(List.of("Showcase"), this.worldOpener.openedLevelIds);
    JsonObject result = CommandFixtures.resultOf(deferred.future().getNow(null));
    Assertions.assertTrue(result.get(WorldOpenCommandHandler.FIELD_OPENING).getAsBoolean());
    Assertions.assertEquals(
        "Showcase", result.get(WorldOpenCommandHandler.FIELD_LEVEL_ID).getAsString());
    Assertions.assertEquals(
        "Daily Rewards Showcase",
        result.get(WorldOpenCommandHandler.FIELD_LEVEL_NAME).getAsString());
  }

  @Test
  @DisplayName("A level id picks one of two worlds sharing a name")
  void levelIdPicksOneOfTwoWorldsSharingAName() {
    this.handled(CommandFixtures.params(WorldOpenCommandHandler.PARAM_LEVEL_ID, "Take (1)"));

    this.drainTwice();

    Assertions.assertEquals(List.of("Take (1)"), this.worldOpener.openedLevelIds);
  }

  @Test
  @DisplayName("A name two worlds share is refused and names both folders")
  void sharedNameIsRefused() {
    CommandResult.Deferred deferred =
        this.handled(CommandFixtures.params(WorldOpenCommandHandler.PARAM_NAME, "Take"));

    this.drainTwice();

    CommandResult result = deferred.future().getNow(null);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, CommandFixtures.errorCodeOf(result));
    String message = ((CommandResult.Failed) result).error().message();
    Assertions.assertTrue(
        message.contains("Take (Take)") && message.contains("Take (1) (Take)"), message);
    Assertions.assertTrue(this.worldOpener.openedLevelIds.isEmpty());
  }

  @Test
  @DisplayName("An unknown world is refused and lists the saved worlds")
  void unknownWorldIsRefused() {
    CommandResult.Deferred deferred =
        this.handled(CommandFixtures.params(WorldOpenCommandHandler.PARAM_LEVEL_ID, "Missing"));

    this.drainTwice();

    CommandResult result = deferred.future().getNow(null);
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, CommandFixtures.errorCodeOf(result));
    String message = ((CommandResult.Failed) result).error().message();
    Assertions.assertTrue(message.contains("Showcase (Daily Rewards Showcase)"), message);
    Assertions.assertTrue(this.worldOpener.openedLevelIds.isEmpty());
  }

  @Test
  @DisplayName("A world open in another game is refused without opening it")
  void lockedWorldIsRefused() {
    CommandResult.Deferred deferred =
        this.handled(CommandFixtures.params(WorldOpenCommandHandler.PARAM_LEVEL_ID, "Locked"));

    this.drainTwice();

    CommandResult result = deferred.future().getNow(null);
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, CommandFixtures.errorCodeOf(result));
    String message = ((CommandResult.Failed) result).error().message();
    Assertions.assertTrue(message.contains("another game"), message);
    Assertions.assertTrue(this.worldOpener.openedLevelIds.isEmpty());
  }

  @Test
  @DisplayName("Naming the world both by level id and name, or not at all, is refused")
  void exactlyOneSelectorIsRequired() {
    JsonObject both = CommandFixtures.params(WorldOpenCommandHandler.PARAM_LEVEL_ID, "Showcase");
    both.addProperty(WorldOpenCommandHandler.PARAM_NAME, "Daily Rewards Showcase");
    WorldOpenCommandHandler handler =
        new WorldOpenCommandHandler(this.clientTaskExecutor, this.worldOpener);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(handler, CommandFixtures.context(ConnectionMode.MENU), both)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                handler, CommandFixtures.context(ConnectionMode.MENU), new JsonObject())));
  }

  @Test
  @DisplayName("Opening is refused while a world is loaded")
  void openingIsRefusedInAWorld() {
    CommandResult result =
        CommandFixtures.handled(
            new WorldOpenCommandHandler(this.clientTaskExecutor, this.worldOpener),
            CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
            CommandFixtures.params(WorldOpenCommandHandler.PARAM_LEVEL_ID, "Showcase"));

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, CommandFixtures.errorCodeOf(result));
    this.drainTwice();
    Assertions.assertTrue(this.worldOpener.openedLevelIds.isEmpty());
  }

  @Test
  @DisplayName("The world list reports every saved world with its wire names")
  void worldListReportsSavedWorlds() {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(
                new WorldListCommandHandler(this.clientTaskExecutor, this.worldOpener),
                CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
                new JsonObject()));

    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    JsonObject result = CommandFixtures.resultOf(deferred.future().getNow(null));
    Assertions.assertEquals(4, result.getAsJsonArray(WorldListCommandHandler.FIELD_WORLDS).size());
    JsonObject locked =
        result.getAsJsonArray(WorldListCommandHandler.FIELD_WORLDS).get(3).getAsJsonObject();
    Assertions.assertEquals("Locked", locked.get("levelId").getAsString());
    Assertions.assertEquals("creative", locked.get("gameMode").getAsString());
    Assertions.assertEquals("locked", locked.get("availability").getAsString());
  }

  private CommandResult.Deferred handled(JsonObject params) {
    return Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        CommandFixtures.handled(
            new WorldOpenCommandHandler(this.clientTaskExecutor, this.worldOpener),
            CommandFixtures.context(ConnectionMode.MENU),
            params));
  }

  private void drainTwice() {
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
  }

  private static final class RecordingWorldOpener implements WorldOpener {

    private final List<SavedWorld> savedWorlds;
    private final List<String> openedLevelIds = new ArrayList<>();

    private RecordingWorldOpener(List<SavedWorld> savedWorlds) {
      this.savedWorlds = savedWorlds;
    }

    @Override
    public CompletableFuture<List<SavedWorld>> listSavedWorldsMostRecentFirst() {
      return CompletableFuture.completedFuture(this.savedWorlds);
    }

    @Override
    public void startOpening(String levelId) {
      this.openedLevelIds.add(levelId);
    }
  }
}
