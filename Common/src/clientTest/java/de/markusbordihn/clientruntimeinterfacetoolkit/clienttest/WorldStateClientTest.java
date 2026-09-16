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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldStateClientTest {

  private static final String OVERWORLD_DIMENSION = "minecraft:overworld";
  private static final double DOWNWARD_PITCH_DEGREES = 90.0d;
  private static final double UPWARD_PITCH_DEGREES = -90.0d;
  private static final double MAXIMUM_REACH_BLOCKS = 6.0d;
  // The animal stands two blocks ahead and is 1.4 blocks tall, the eyes are 1.62 blocks up. A ray
  // this steep meets its body after 1.6 blocks and the flat ground only after 4.4, so the animal is
  // always the nearer hit.
  private static final double ANIMAL_PITCH_DEGREES = 20.0d;
  private static final String ANIMAL_ENTITY_ID = "minecraft:cow";
  private static final String ANIMAL_TAG = "clientruntimetargetanimal";
  private static final String SUMMON_ANIMAL_COMMAND =
      "summon " + ANIMAL_ENTITY_ID + " ~ ~ ~2 {NoAI:1b,Tags:[\"" + ANIMAL_TAG + "\"]}";
  private static final String KILL_ANIMAL_COMMAND = "kill @e[tag=" + ANIMAL_TAG + "]";
  private static final long NIGHT_DAY_TIME = 13000L;
  private static final long DAY_TIME_TOLERANCE_TICKS = 5L * WorldSnapshot.TICKS_PER_SECOND;

  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  private static JsonObject lookParams(double pitchDegrees) {
    JsonObject params = new JsonObject();
    params.addProperty("mode", MoveMode.ABSOLUTE.wireName());
    params.addProperty("yaw", 0.0d);
    params.addProperty("pitch", pitchDegrees);
    return params;
  }

  private static JsonObject gameCommandParams(String command) {
    JsonObject params = new JsonObject();
    params.addProperty("command", command);
    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("TC-012 Looking down reports the block under the player with its upper side")
  void looksAtTheBlockBelow() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.look(webSocket, DOWNWARD_PITCH_DEGREES);

      JsonObject target =
          this.awaitTarget(
              webSocket,
              reported -> TargetKind.BLOCK.wireName().equals(reported.get("type").getAsString()),
              "a block");

      Assertions.assertTrue(target.get("id").getAsString().contains(":"), target.toString());
      Assertions.assertEquals(
          BlockSide.UP.wireName(), target.get("side").getAsString(), target.toString());

      double distance = target.get("distance").getAsDouble();
      Assertions.assertTrue(distance > 0.0d && distance < MAXIMUM_REACH_BLOCKS, target.toString());

      double playerY =
          this.result(webSocket, PlayerStateCommandHandler.COMMAND)
              .getAsJsonObject("player")
              .getAsJsonObject("position")
              .get("y")
              .getAsDouble();
      Assertions.assertTrue(
          target.getAsJsonObject("position").get("y").getAsInt() < playerY, target.toString());
    }
  }

  @Test
  @DisplayName("TC-012 Looking into the sky reports a miss without any block or entity")
  void looksAtTheSkyAndMisses() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.look(webSocket, UPWARD_PITCH_DEGREES);

      JsonObject target =
          this.awaitTarget(
              webSocket,
              reported -> TargetKind.MISS.wireName().equals(reported.get("type").getAsString()),
              "a miss");

      Assertions.assertFalse(target.has("id"), target.toString());
      Assertions.assertFalse(target.has("position"), target.toString());
      Assertions.assertFalse(target.has("distance"), target.toString());
    }
  }

  @Test
  @DisplayName("TC-012 Looking at an animal reports it as an entity without any private detail")
  void looksAtAnAnimal() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);
      this.runGameCommand(webSocket, SUMMON_ANIMAL_COMMAND);
      try {
        this.look(webSocket, ANIMAL_PITCH_DEGREES);

        JsonObject target =
            this.awaitTarget(
                webSocket,
                reported -> TargetKind.ENTITY.wireName().equals(reported.get("type").getAsString()),
                "an animal");

        Assertions.assertEquals(ANIMAL_ENTITY_ID, target.get("id").getAsString());
        Assertions.assertTrue(target.getAsJsonObject("position").has("y"), target.toString());

        double distance = target.get("distance").getAsDouble();
        Assertions.assertTrue(
            distance > 0.0d && distance < MAXIMUM_REACH_BLOCKS, target.toString());

        Assertions.assertFalse(target.has("name"), target.toString());
        Assertions.assertFalse(target.has("uuid"), target.toString());
        Assertions.assertFalse(target.has("health"), target.toString());
        Assertions.assertFalse(target.has("side"), target.toString());
      } finally {
        this.runGameCommand(webSocket, KILL_ANIMAL_COMMAND);
      }
    }
  }

  @Test
  @DisplayName("TC-013 The world state describes the flat scenario level")
  void worldStateDescribesTheScenarioLevel() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject world = this.worldState(webSocket);

      Assertions.assertEquals(OVERWORLD_DIMENSION, world.get("dimension").getAsString());
      Assertions.assertEquals(
          Difficulty.PEACEFUL.wireName(), world.get("difficulty").getAsString());
      Assertions.assertFalse(world.get("hardcore").getAsBoolean(), world.toString());
      Assertions.assertTrue(world.get("gameTime").getAsLong() > 0L, world.toString());
      Assertions.assertTrue(
          world.get("dayTime").getAsLong() < WorldSnapshot.TICKS_PER_DAY, world.toString());
      Assertions.assertTrue(world.getAsJsonObject("spawnPosition").has("y"), world.toString());
    }
  }

  @Test
  @DisplayName("TC-013 A time command moves the reported day time with the level")
  void timeCommandMovesTheReportedDayTime() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.runGameCommand(webSocket, "time set " + NIGHT_DAY_TIME);
      this.awaitDayTime(webSocket, NIGHT_DAY_TIME);

      this.runGameCommand(webSocket, "time set 0");
      this.awaitDayTime(webSocket, 0L);
    }
  }

  private void look(ClientWebSocket webSocket, double pitchDegrees) throws InterruptedException {
    JsonObject result = this.result(webSocket, CameraLookAction.COMMAND, lookParams(pitchDegrees));
    Assertions.assertTrue(result.get("accepted").getAsBoolean(), result.toString());
  }

  private void runGameCommand(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    JsonObject result =
        this.result(webSocket, GameCommandRunHandler.COMMAND, gameCommandParams(command));
    Assertions.assertTrue(result.get("sent").getAsBoolean(), result.toString());
    Assertions.assertEquals(command, result.get("command").getAsString());
  }

  private void closeOpenScreen(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject screen =
        this.result(webSocket, ScreenStateCommandHandler.COMMAND).getAsJsonObject("screen");
    if (!screen.get("open").getAsBoolean()) {
      return;
    }

    JsonObject message = this.exchange(webSocket, GuiCloseAction.COMMAND, null);
    if ("error".equals(message.get("type").getAsString())) {
      Assertions.assertEquals(
          ApiErrorCode.POLICY_DENIED.name(),
          message.getAsJsonObject("error").get("code").getAsString());
    }
  }

  private void awaitDayTime(ClientWebSocket webSocket, long expectedDayTime)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    long dayTime = this.dayTime(webSocket);
    while (dayTime < expectedDayTime || dayTime > expectedDayTime + DAY_TIME_TOLERANCE_TICKS) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The day time stayed at " + dayTime + " instead of reaching " + expectedDayTime + ".");
      Thread.sleep(POLL_INTERVAL_MILLIS);
      dayTime = this.dayTime(webSocket);
    }
  }

  private long dayTime(ClientWebSocket webSocket) throws InterruptedException {
    return this.worldState(webSocket).get("dayTime").getAsLong();
  }

  private JsonObject awaitTarget(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    JsonObject target = this.targetState(webSocket);
    while (!matches.test(target)) {
      if (System.currentTimeMillis() > deadline) {
        return Assertions.fail(
            "The client never looked at " + expectation + ", last report " + target);
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      target = this.targetState(webSocket);
    }

    return target;
  }

  private JsonObject targetState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, TargetStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("target");
  }

  private JsonObject worldState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, WorldStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("world");
  }

  private JsonObject result(ClientWebSocket webSocket, String command) throws InterruptedException {
    return this.result(webSocket, command, null);
  }

  private JsonObject result(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    JsonObject message = this.exchange(webSocket, command, params);
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      if (params == null) {
        webSocket.sendRequest(command, command);
      } else {
        webSocket.sendRequest(command, command, params);
      }

      JsonObject message = webSocket.receive();
      if (isRateLimited(message)) {
        Thread.sleep(RATE_LIMIT_BACKOFF_MILLIS);
        continue;
      }

      return message;
    }

    return Assertions.fail("The command " + command + " stayed rate limited for every attempt.");
  }

  private ClientWebSocket openSession() throws InterruptedException {
    ClientWebSocket webSocket = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", webSocket.receive().get("type").getAsString());

    return webSocket;
  }

  private void assumeInputScenario() throws IOException, InterruptedException {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
    while (!this.playerIsInAWorld()) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The input client test scenario did not load its world in time.");
      Thread.sleep(POLL_INTERVAL_MILLIS);
    }
  }

  private boolean playerIsInAWorld() throws IOException, InterruptedException {
    JsonObject status = this.status();

    return status.get("worldLoaded").getAsBoolean() && status.get("playerAvailable").getAsBoolean();
  }

  private JsonObject status() throws IOException, InterruptedException {
    HttpResponse<String> response =
        this.httpClient.send(
            HttpRequest.newBuilder(this.client.statusUri())
                .header("Authorization", this.client.bearerHeader())
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString());
    Assertions.assertEquals(200, response.statusCode());

    return JsonParser.parseString(response.body()).getAsJsonObject();
  }
}
