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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldCreation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldCreateCommandHandlerTest {

  private static final String LEVEL_ID = "Toolkit World (1)";

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final List<WorldCreation> creations = new ArrayList<>();
  private final WorldCreateCommandHandler handler =
      new WorldCreateCommandHandler(
          this.clientTaskExecutor,
          creation -> {
            this.creations.add(creation);
            return LEVEL_ID;
          });

  @Test
  @DisplayName("Without parameters a creative, peaceful flat world with cheats is created")
  void defaultsCreateACreativeFlatWorld() {
    JsonObject result = this.createdWith(new JsonObject());

    WorldCreation creation = this.creations.get(0);
    Assertions.assertEquals(WorldCreateCommandHandler.DEFAULT_NAME, creation.levelName());
    Assertions.assertEquals(WorldType.FLAT, creation.worldType());
    Assertions.assertEquals(GameMode.CREATIVE, creation.gameMode());
    Assertions.assertEquals(Difficulty.PEACEFUL, creation.difficulty());
    Assertions.assertTrue(creation.allowCheats());
    Assertions.assertTrue(result.get("creating").getAsBoolean());
    Assertions.assertEquals(LEVEL_ID, result.get("levelId").getAsString());
    Assertions.assertEquals(creation.seed(), result.get("seed").getAsLong());
    Assertions.assertTrue(Math.abs(creation.seed()) <= WorldCreateCommandHandler.MAXIMUM_SEED);
  }

  @Test
  @DisplayName("Every parameter reaches the world creator")
  void everyParameterReachesTheCreator() {
    JsonObject params = new JsonObject();
    params.addProperty("name", "Void Test");
    params.addProperty("type", "void");
    params.addProperty("gameMode", "survival");
    params.addProperty("difficulty", "hard");
    params.addProperty("seed", -42);
    params.addProperty("cheats", false);
    JsonObject gameRules = new JsonObject();
    gameRules.addProperty("advance_time", false);
    gameRules.addProperty("random_tick_speed", 0);
    params.add("gameRules", gameRules);

    this.createdWith(params);

    Assertions.assertEquals(
        new WorldCreation(
            "Void Test",
            WorldType.VOID,
            GameMode.SURVIVAL,
            Difficulty.HARD,
            -42,
            false,
            Map.of("advance_time", "false", "random_tick_speed", "0")),
        this.creations.get(0));
  }

  @Test
  @DisplayName("Nothing is created before the client tick drains the queue")
  void nothingIsCreatedBeforeTheClientTick() {
    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        CommandFixtures.handled(
            this.handler, CommandFixtures.context(ConnectionMode.MENU), new JsonObject()));

    Assertions.assertEquals(List.of(), this.creations);
  }

  @Test
  @DisplayName("A loaded world refuses the creation")
  void loadedWorldRefusesTheCreation() {
    CommandResult result =
        CommandFixtures.handled(
            this.handler, CommandFixtures.context(ConnectionMode.SINGLEPLAYER), new JsonObject());

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  @Test
  @DisplayName("A fractional game rule value or a seed beyond 2^53 is an invalid parameter")
  void malformedValuesAreInvalid() {
    JsonObject gameRules = new JsonObject();
    gameRules.addProperty("random_tick_speed", 1.5);
    JsonObject fractionalRule = new JsonObject();
    fractionalRule.add("gameRules", gameRules);
    JsonObject hugeSeed = new JsonObject();
    hugeSeed.addProperty("seed", Long.MAX_VALUE);

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorOf(fractionalRule));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorOf(hugeSeed));
  }

  @Test
  @DisplayName("A game rule the client rejects is an invalid parameter")
  void rejectedGameRuleIsInvalid() {
    WorldCreateCommandHandler rejecting =
        new WorldCreateCommandHandler(
            this.clientTaskExecutor,
            creation -> {
              throw new IllegalArgumentException("Unknown game rule doesNotExist.");
            });

    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(
                rejecting, CommandFixtures.context(ConnectionMode.MENU), new JsonObject()));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(CommandResult.Failed.class, deferred.future().getNow(null))
            .error()
            .code());
  }

  @Test
  @DisplayName("A client without a world creator answers capability unavailable")
  void clientWithoutACreatorAnswersCapabilityUnavailable() {
    CommandResult result =
        CommandFixtures.handled(
            new WorldCreateCommandHandler(this.clientTaskExecutor, null),
            CommandFixtures.context(ConnectionMode.MENU),
            new JsonObject());

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  private JsonObject createdWith(JsonObject params) {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            CommandFixtures.handled(
                this.handler, CommandFixtures.context(ConnectionMode.MENU), params));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    return CommandFixtures.resultOf(deferred.future().getNow(null));
  }

  private ApiErrorCode errorOf(JsonObject params) {
    CommandResult result =
        CommandFixtures.handled(this.handler, CommandFixtures.context(ConnectionMode.MENU), params);

    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }
}
