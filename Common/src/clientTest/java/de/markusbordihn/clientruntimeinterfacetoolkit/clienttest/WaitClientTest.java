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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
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

class WaitClientTest {

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";
  private static final String CHAT_BINDING = "key.chat";
  private static final String RETURN_TO_GAME_TRANSLATION_KEY = "menu.returnToGame";
  private static final String UNREACHABLE_CONDITION = "{\"healthAtLeast\":1000}";
  private static final String UNREACHABLE_DIMENSION = "clientruntimeinterfacetoolkit:nowhere";
  private static final String LAST_STATE_MARKER = "last state";

  private static final double TELEPORT_OFFSET_BLOCKS = 1.0d;
  private static final double TELEPORT_RADIUS_BLOCKS = 0.6d;

  private static final long ELAPSED_TICKS = 5L;
  private static final long UNREACHABLE_TICKS = 1_000L;

  private static final long WAIT_TIMEOUT_MILLIS = 30_000L;
  private static final long UNREACHABLE_TIMEOUT_MILLIS = 2_000L;
  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long POLL_INTERVAL_MILLIS = 250L;
  private static final long RATE_LIMIT_BACKOFF_MILLIS = 100L;
  private static final int RATE_LIMIT_RETRY_COUNT = 20;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;
  private int nextRequestId;

  private static boolean isRateLimited(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.RATE_LIMITED
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  private static JsonObject acceptedResult(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    JsonObject result = message.getAsJsonObject("result");
    Assertions.assertTrue(result.get("accepted").getAsBoolean(), result.toString());

    return result;
  }

  private static JsonObject satisfiedResult(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    JsonObject result = message.getAsJsonObject("result");
    Assertions.assertTrue(result.get("satisfied").getAsBoolean(), result.toString());

    return result;
  }

  private static String errorCode(JsonObject message) {
    Assertions.assertEquals("error", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("error").get("code").getAsString();
  }

  private static String screenId(JsonObject screen) {
    if (!screen.has("id")) {
      return "";
    }

    return screen.get("id").getAsString();
  }

  private static JsonObject conditionParams(String condition, long timeoutMillis) {
    return conditionParams(JsonParser.parseString(condition).getAsJsonObject(), timeoutMillis);
  }

  private static JsonObject conditionParams(JsonObject condition, long timeoutMillis) {
    JsonArray conditions = new JsonArray();
    conditions.add(condition);
    JsonObject params = new JsonObject();
    params.add("all", conditions);
    params.addProperty("timeoutMillis", timeoutMillis);
    return params;
  }

  private static JsonObject positionCondition(JsonObject position) {
    JsonObject center = new JsonObject();
    center.addProperty("x", position.get("x").getAsDouble() + TELEPORT_OFFSET_BLOCKS);
    center.addProperty("y", position.get("y").getAsDouble());
    center.addProperty("z", position.get("z").getAsDouble());
    center.addProperty("radius", TELEPORT_RADIUS_BLOCKS);

    JsonObject condition = new JsonObject();
    condition.add("positionWithin", center);
    return condition;
  }

  private static JsonObject widgetCondition(String translationKey) {
    JsonObject widget = new JsonObject();
    widget.addProperty("translationKey", translationKey);

    JsonObject condition = new JsonObject();
    condition.add("widgetPresent", widget);
    return condition;
  }

  private static JsonObject screenCondition(String expectedScreenId) {
    JsonObject condition = new JsonObject();
    condition.addProperty("screen", expectedScreenId);
    return condition;
  }

  private static JsonObject dimensionCondition(String expectedDimension) {
    JsonObject condition = new JsonObject();
    condition.addProperty("dimension", expectedDimension);
    return condition;
  }

  private static JsonObject elapsedTicksCondition(long ticks) {
    JsonObject condition = new JsonObject();
    condition.addProperty("ticksElapsed", ticks);
    return condition;
  }

  private static JsonObject keyParams(String keyName) {
    JsonObject params = new JsonObject();
    params.addProperty("key", keyName);
    return params;
  }

  private static JsonObject bindingParams(String bindingName) {
    JsonObject params = new JsonObject();
    params.addProperty("binding", bindingName);
    return params;
  }

  private static JsonObject submittedTextParams(String text) {
    JsonObject params = new JsonObject();
    params.addProperty("text", text);
    params.addProperty("submit", true);
    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("A condition that already holds is answered right away")
  void conditionThatAlreadyHoldsIsAnsweredRightAway() throws IOException, InterruptedException {
    boolean worldLoaded = this.status().get("worldLoaded").getAsBoolean();

    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject result =
          satisfiedResult(
              this.exchange(
                  webSocket,
                  WaitCommandHandler.COMMAND,
                  conditionParams("{\"worldLoaded\":" + worldLoaded + "}", WAIT_TIMEOUT_MILLIS)));

      Assertions.assertTrue(result.get("sequence").getAsLong() > 0L, result.toString());
    }
  }

  @Test
  @DisplayName("A wait for elapsed ticks resolves once they passed")
  void waitForElapsedTicksResolvesOnceTheyPassed() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      long start = this.screenState(webSocket).get("sequence").getAsLong();
      JsonObject result =
          satisfiedResult(
              this.exchange(
                  webSocket,
                  WaitCommandHandler.COMMAND,
                  conditionParams(elapsedTicksCondition(ELAPSED_TICKS), WAIT_TIMEOUT_MILLIS)));

      Assertions.assertTrue(
          result.get("sequence").getAsLong() - start >= ELAPSED_TICKS - 1, result.toString());

      JsonObject message =
          this.exchange(
              webSocket,
              WaitCommandHandler.COMMAND,
              conditionParams(
                  elapsedTicksCondition(UNREACHABLE_TICKS), UNREACHABLE_TIMEOUT_MILLIS));

      Assertions.assertEquals(ApiErrorCode.TIMEOUT.name(), errorCode(message));
    }
  }

  @Test
  @DisplayName("A wait nothing satisfies ends in a timeout naming the last state")
  void waitNothingSatisfiesEndsInATimeout() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      JsonObject message =
          this.exchange(
              webSocket,
              WaitCommandHandler.COMMAND,
              conditionParams(UNREACHABLE_CONDITION, UNREACHABLE_TIMEOUT_MILLIS));

      Assertions.assertEquals(ApiErrorCode.TIMEOUT.name(), errorCode(message));
      String description = message.getAsJsonObject("error").get("message").getAsString();
      Assertions.assertTrue(description.contains(LAST_STATE_MARKER), description);
    }
  }

  @Test
  @DisplayName("A wait for the dimension of the player holds, another dimension times out")
  void waitForTheDimensionOfThePlayerHolds() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      String dimension = this.worldState(webSocket).get("dimension").getAsString();

      satisfiedResult(
          this.exchange(
              webSocket,
              WaitCommandHandler.COMMAND,
              conditionParams(dimensionCondition(dimension), WAIT_TIMEOUT_MILLIS)));

      JsonObject message =
          this.exchange(
              webSocket,
              WaitCommandHandler.COMMAND,
              conditionParams(
                  dimensionCondition(UNREACHABLE_DIMENSION), UNREACHABLE_TIMEOUT_MILLIS));
      Assertions.assertEquals(ApiErrorCode.TIMEOUT.name(), errorCode(message));
      String description = message.getAsJsonObject("error").get("message").getAsString();
      Assertions.assertTrue(description.contains(dimension), description);
    }
  }

  @Test
  @DisplayName("A wait for the pause screen resolves once the screen opens")
  void waitForThePauseScreenResolvesOnceTheScreenOpens() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket driver = this.openSession();
        ClientWebSocket waiter = this.openSession()) {
      this.closeOpenScreen(driver);

      String id =
          this.submitWait(
              waiter, conditionParams(screenCondition(PAUSE_SCREEN_ID), WAIT_TIMEOUT_MILLIS));
      this.openPauseScreen(driver);

      this.satisfiedAnswer(waiter, id);
      this.closeOpenScreen(driver);
    }
  }

  @Test
  @DisplayName("A wait for a widget of the pause screen resolves once the screen opens")
  void waitForAWidgetOfThePauseScreenResolves() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket driver = this.openSession();
        ClientWebSocket waiter = this.openSession()) {
      this.closeOpenScreen(driver);

      String id =
          this.submitWait(
              waiter,
              conditionParams(
                  widgetCondition(RETURN_TO_GAME_TRANSLATION_KEY), WAIT_TIMEOUT_MILLIS));
      this.openPauseScreen(driver);

      this.satisfiedAnswer(waiter, id);
      this.closeOpenScreen(driver);
    }
  }

  @Test
  @DisplayName("A wait for a position resolves once the player was teleported")
  void waitForAPositionResolvesOnceThePlayerWasTeleported()
      throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket driver = this.openSession();
        ClientWebSocket waiter = this.openSession()) {
      this.closeOpenScreen(driver);

      JsonObject start = this.playerState(driver).getAsJsonObject("position");
      String id =
          this.submitWait(waiter, conditionParams(positionCondition(start), WAIT_TIMEOUT_MILLIS));
      this.runChatCommand(driver, ClientScenarios.STEP_FORWARD_COMMAND);

      this.satisfiedAnswer(waiter, id);
      this.closeOpenScreen(driver);
    }
  }

  private String submitWait(ClientWebSocket waiter, JsonObject params) {
    String id = WaitCommandHandler.COMMAND + "-" + this.nextRequestId++;
    waiter.sendRequest(id, WaitCommandHandler.COMMAND, params);

    return id;
  }

  private JsonObject satisfiedAnswer(ClientWebSocket waiter, String id)
      throws InterruptedException {
    JsonObject message = waiter.receive();
    Assertions.assertEquals(id, message.get("id").getAsString(), message.toString());

    JsonObject result = satisfiedResult(message);
    Assertions.assertTrue(result.get("elapsedMillis").getAsLong() >= 0L, result.toString());

    return result;
  }

  private void runChatCommand(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    acceptedResult(this.exchange(webSocket, KeyInputAction.COMMAND, bindingParams(CHAT_BINDING)));
    this.awaitScreen(webSocket, screen -> CHAT_SCREEN_ID.equals(screenId(screen)), "the chat open");
    acceptedResult(
        this.exchange(webSocket, GuiTypeAction.COMMAND, submittedTextParams("/" + command)));
  }

  private void openPauseScreen(ClientWebSocket webSocket) throws InterruptedException {
    acceptedResult(
        this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(KeyNames.KEY_ESCAPE)));
    this.awaitScreen(
        webSocket, screen -> PAUSE_SCREEN_ID.equals(screenId(screen)), "the pause screen open");
  }

  private void closeOpenScreen(ClientWebSocket webSocket) throws InterruptedException {
    if (!this.screenState(webSocket).getAsJsonObject("screen").get("open").getAsBoolean()) {
      return;
    }

    JsonObject message = this.exchange(webSocket, GuiCloseAction.COMMAND);
    if (!"error".equals(message.get("type").getAsString())) {
      acceptedResult(message);
    } else {
      Assertions.assertEquals(ApiErrorCode.POLICY_DENIED.name(), errorCode(message));
    }

    this.awaitScreen(
        webSocket, screen -> !screen.get("open").getAsBoolean(), "every screen closed");
  }

  private void awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    JsonObject screen = this.screenState(webSocket).getAsJsonObject("screen");
    while (!matches.test(screen)) {
      if (System.currentTimeMillis() > deadline) {
        Assertions.fail("The client never reported " + expectation + ", last report " + screen);
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      screen = this.screenState(webSocket).getAsJsonObject("screen");
    }
  }

  private JsonObject playerState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, PlayerStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("player");
  }

  private JsonObject worldState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, WorldStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("world");
  }

  private JsonObject screenState(ClientWebSocket webSocket) throws InterruptedException {
    return this.result(webSocket, ScreenStateCommandHandler.COMMAND);
  }

  private JsonObject result(ClientWebSocket webSocket, String command) throws InterruptedException {
    JsonObject message = this.exchange(webSocket, command);
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command)
      throws InterruptedException {
    return this.exchangeWith(webSocket, command, () -> webSocket.sendRequest(command, command));
  }

  private JsonObject exchange(ClientWebSocket webSocket, String command, JsonObject params)
      throws InterruptedException {
    return this.exchangeWith(
        webSocket, command, () -> webSocket.sendRequest(command, command, params));
  }

  private JsonObject exchangeWith(ClientWebSocket webSocket, String command, Runnable sender)
      throws InterruptedException {
    for (int attempt = 0; attempt < RATE_LIMIT_RETRY_COUNT; attempt++) {
      sender.run();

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

    try (ClientWebSocket webSocket = this.openSession()) {
      this.awaitPlayerTickedByTheClient(webSocket, deadline);
    }
  }

  private void awaitPlayerTickedByTheClient(ClientWebSocket webSocket, long deadline)
      throws InterruptedException {
    while (!this.playerState(webSocket)
        .getAsJsonObject("movement")
        .get("onGround")
        .getAsBoolean()) {
      Assertions.assertTrue(
          System.currentTimeMillis() < deadline,
          "The input client test scenario never simulated its player.");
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
