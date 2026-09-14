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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InputClientTest {

  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String INVENTORY_KEY = "e";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";
  private static final String CHAT_BINDING = "key.chat";
  private static final String CHAT_BINDING_DEFAULT_KEY = "t";
  private static final String UNBOUND_BINDING = "key.doesnotexist";

  private static final int WALK_TICKS = 20;
  private static final int SELECTED_SLOT = 4;
  private static final int FILLED_SLOT = 0;
  private static final int FREE_SLOT = 1;
  private static final int INVENTORY_GUI_WIDTH = 176;
  private static final int INVENTORY_GUI_HEIGHT = 166;
  private static final double FIRST_SLOT_CENTER_X = 16.0d;
  private static final double HOTBAR_SLOT_CENTER_Y = 150.0d;
  private static final double SLOT_PITCH = 18.0d;
  private static final double ABSOLUTE_YAW_DEGREES = 90.0d;
  private static final double YAW_TOLERANCE_DEGREES = 0.5d;
  private static final double RELATIVE_MOUSE_DELTA = 200.0d;
  private static final double WALKED_DISTANCE_BLOCKS = 1.0d;
  private static final double TELEPORTED_DISTANCE_BLOCKS = 0.9d;
  private static final double STARTED_DISTANCE_BLOCKS = 0.2d;
  private static final double SETTLED_DISTANCE_BLOCKS = 0.05d;
  private static final double CURSOR_TOLERANCE_PIXELS = 0.5d;
  private static final double CLICK_X = 8.0d;
  private static final double CLICK_Y = 8.0d;
  private static final double OUT_OF_SCREEN_OFFSET = 500.0d;

  private static final long SCENARIO_TIMEOUT_MILLIS = 180_000L;
  private static final long OBSERVATION_TIMEOUT_MILLIS = 15_000L;
  private static final long SETTLE_TIMEOUT_MILLIS = 5_000L;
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

  private static boolean isTimedOut(JsonObject message) {
    return "error".equals(message.get("type").getAsString())
        && ApiErrorCode.TIMEOUT
            .name()
            .equals(message.getAsJsonObject("error").get("code").getAsString());
  }

  private static JsonObject acceptedResult(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    JsonObject result = message.getAsJsonObject("result");
    Assertions.assertTrue(result.get("accepted").getAsBoolean(), result.toString());
    Assertions.assertFalse(result.get("actionId").getAsString().isBlank(), result.toString());
    Assertions.assertTrue(result.get("sequenceAfter").getAsLong() > 0L, result.toString());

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

  private static double yaw(JsonObject player) {
    return player.getAsJsonObject("rotation").get("yaw").getAsDouble();
  }

  private static double yawOffsetDegrees(double yawDegrees, double otherYawDegrees) {
    double difference = (yawDegrees - otherYawDegrees) % 360.0d;
    if (difference > 180.0d) {
      difference -= 360.0d;
    }
    if (difference < -180.0d) {
      difference += 360.0d;
    }

    return Math.abs(difference);
  }

  private static double hotbarSlotCenterX(JsonObject window, int slot) {
    int guiWidth = window.get("guiWidth").getAsInt();

    return (guiWidth - INVENTORY_GUI_WIDTH) / 2 + FIRST_SLOT_CENTER_X + slot * SLOT_PITCH;
  }

  private static double hotbarSlotCenterY(JsonObject window) {
    int guiHeight = window.get("guiHeight").getAsInt();

    return (guiHeight - INVENTORY_GUI_HEIGHT) / 2 + HOTBAR_SLOT_CENTER_Y;
  }

  private static double positionX(JsonObject player) {
    return player.getAsJsonObject("position").get("x").getAsDouble();
  }

  private static double horizontalDistance(JsonObject player, JsonObject otherPlayer) {
    JsonObject position = player.getAsJsonObject("position");
    JsonObject otherPosition = otherPlayer.getAsJsonObject("position");
    double deltaX = position.get("x").getAsDouble() - otherPosition.get("x").getAsDouble();
    double deltaZ = position.get("z").getAsDouble() - otherPosition.get("z").getAsDouble();

    return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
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

  private static JsonObject textParams(String text) {
    JsonObject params = new JsonObject();
    params.addProperty("text", text);
    return params;
  }

  private static JsonObject submittedTextParams(String text) {
    JsonObject params = textParams(text);
    params.addProperty("submit", true);
    return params;
  }

  private static JsonObject mouseMoveParams(MoveMode mode, double x, double y) {
    JsonObject params = new JsonObject();
    params.addProperty("mode", mode.wireName());
    params.addProperty("x", x);
    params.addProperty("y", y);
    return params;
  }

  private static JsonObject mouseButtonParams(double x, double y) {
    JsonObject params = new JsonObject();
    params.addProperty("x", x);
    params.addProperty("y", y);
    return params;
  }

  private static JsonObject mouseScrollParams(double delta) {
    JsonObject params = new JsonObject();
    params.addProperty("delta", delta);
    return params;
  }

  private static JsonObject hotbarSelectParams(int slot) {
    JsonObject params = new JsonObject();
    params.addProperty("slot", slot);
    return params;
  }

  private static JsonObject walkForwardParams(int ticks) {
    JsonObject params = new JsonObject();
    params.addProperty("forward", 1);
    params.addProperty("ticks", ticks);
    return params;
  }

  private static JsonObject absoluteYawParams(double yawDegrees) {
    JsonObject params = new JsonObject();
    params.addProperty("mode", MoveMode.ABSOLUTE.wireName());
    params.addProperty("yaw", yawDegrees);
    return params;
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("The inventory key opens the inventory and escape closes it again")
  void keyInputOpensAndClosesTheInventory() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      JsonObject result =
          acceptedResult(
              this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(INVENTORY_KEY)));
      Assertions.assertFalse(result.get("executedAtTick").isJsonNull(), result.toString());

      JsonObject screen =
          this.awaitScreen(
              webSocket,
              reported -> INVENTORY_SCREEN_ID.equals(screenId(reported)),
              "the inventory open");
      Assertions.assertTrue(screen.get("isContainerScreen").getAsBoolean(), screen.toString());
      Assertions.assertFalse(screen.get("isPauseScreen").getAsBoolean(), screen.toString());

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A key binding opens the chat and the submitted command reaches the server")
  void keyBindingOpensTheChatAndSubmitsACommand() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      JsonObject start = this.playerState(webSocket);
      JsonObject result =
          acceptedResult(
              this.exchange(webSocket, KeyInputAction.COMMAND, bindingParams(CHAT_BINDING)));
      Assertions.assertEquals(
          CHAT_BINDING_DEFAULT_KEY, result.get("key").getAsString(), result.toString());
      this.awaitScreen(
          webSocket, screen -> CHAT_SCREEN_ID.equals(screenId(screen)), "the chat open");

      acceptedResult(
          this.exchange(
              webSocket,
              GuiTypeAction.COMMAND,
              submittedTextParams("/" + ClientScenarios.STEP_FORWARD_COMMAND)));
      this.awaitPlayer(
          webSocket,
          player -> positionX(player) - positionX(start) >= TELEPORTED_DISTANCE_BLOCKS,
          "a player that the command moved along x");

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A key binding no client knows is refused")
  void unboundKeyBindingIsRefused() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS.name(),
          errorCode(
              this.exchange(webSocket, KeyInputAction.COMMAND, bindingParams(UNBOUND_BINDING))));
    }
  }

  @Test
  @DisplayName(
      "An absolute mouse move and a click carry the virtual cursor without leaving the GUI")
  void mouseInputMovesTheVirtualCursor() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      JsonObject window = this.screenState(webSocket).getAsJsonObject("window");
      int guiWidth = window.get("guiWidth").getAsInt();
      int guiHeight = window.get("guiHeight").getAsInt();
      double centerX = guiWidth / 2.0d;
      double centerY = guiHeight / 2.0d;

      acceptedResult(
          this.exchange(
              webSocket,
              MouseMoveAction.COMMAND,
              mouseMoveParams(MoveMode.ABSOLUTE, centerX, centerY)));
      this.assertCursorAt(webSocket, centerX, centerY);

      acceptedResult(
          this.exchange(webSocket, MouseButtonAction.COMMAND, mouseButtonParams(CLICK_X, CLICK_Y)));
      this.assertCursorAt(webSocket, CLICK_X, CLICK_Y);

      acceptedResult(
          this.exchange(
              webSocket,
              MouseMoveAction.COMMAND,
              mouseMoveParams(
                  MoveMode.ABSOLUTE,
                  guiWidth + OUT_OF_SCREEN_OFFSET,
                  guiHeight + OUT_OF_SCREEN_OFFSET)));
      this.assertCursorAt(webSocket, guiWidth - 1.0d, guiHeight - 1.0d);

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName("A click in the open inventory carries an item into another hotbar slot")
  void mouseClickInTheInventoryMovesAnItem() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.openInventory(webSocket);

      JsonObject window = this.screenState(webSocket).getAsJsonObject("window");
      double sourceX = hotbarSlotCenterX(window, FILLED_SLOT);
      double targetX = hotbarSlotCenterX(window, FREE_SLOT);
      double slotY = hotbarSlotCenterY(window);
      String item = this.hotbarItem(webSocket, FILLED_SLOT);
      Assertions.assertNotEquals(ItemStackSnapshot.AIR_ITEM, item, "The source slot is empty.");
      this.awaitHotbarItem(webSocket, FREE_SLOT, ItemStackSnapshot.AIR_ITEM);

      this.clickAt(webSocket, sourceX, slotY);
      this.clickAt(webSocket, targetX, slotY);
      this.awaitHotbarItem(webSocket, FREE_SLOT, item);
      this.awaitHotbarItem(webSocket, FILLED_SLOT, ItemStackSnapshot.AIR_ITEM);

      this.clickAt(webSocket, targetX, slotY);
      this.clickAt(webSocket, sourceX, slotY);
      this.awaitHotbarItem(webSocket, FILLED_SLOT, item);
      this.awaitHotbarItem(webSocket, FREE_SLOT, ItemStackSnapshot.AIR_ITEM);

      this.closeOpenScreen(webSocket);
    }
  }

  @Test
  @DisplayName(
      "A relative mouse move in a world turns the camera and leaves the cursor where it is")
  void relativeMouseMoveTurnsTheCamera() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      JsonObject cursorBefore = this.screenState(webSocket).getAsJsonObject("cursor");
      double yawBefore = yaw(this.playerState(webSocket));

      acceptedResult(
          this.exchange(
              webSocket,
              MouseMoveAction.COMMAND,
              mouseMoveParams(MoveMode.RELATIVE, RELATIVE_MOUSE_DELTA, 0.0d)));
      this.awaitPlayer(
          webSocket,
          player -> yawOffsetDegrees(yaw(player), yawBefore) > YAW_TOLERANCE_DEGREES,
          "a camera that turned away from " + yawBefore + " degrees");

      JsonObject cursorAfter = this.screenState(webSocket).getAsJsonObject("cursor");
      Assertions.assertEquals(
          cursorBefore.get("x").getAsDouble(),
          cursorAfter.get("x").getAsDouble(),
          CURSOR_TOLERANCE_PIXELS,
          "Looking around moved the cursor instead of the camera.");
      Assertions.assertEquals(
          cursorBefore.get("y").getAsDouble(),
          cursorAfter.get("y").getAsDouble(),
          CURSOR_TOLERANCE_PIXELS,
          "Looking around moved the cursor instead of the camera.");
    }
  }

  @Test
  @DisplayName("An absolute camera look reaches the requested yaw")
  void cameraLookReachesTheAbsoluteYaw() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      acceptedResult(
          this.exchange(
              webSocket, CameraLookAction.COMMAND, absoluteYawParams(ABSOLUTE_YAW_DEGREES)));
      this.awaitPlayer(
          webSocket,
          player -> yawOffsetDegrees(yaw(player), ABSOLUTE_YAW_DEGREES) <= YAW_TOLERANCE_DEGREES,
          "a camera looking at " + ABSOLUTE_YAW_DEGREES + " degrees");
    }
  }

  @Test
  @DisplayName("A forward move walks the player and releases the control when the hold expires")
  void playerMoveWalksForwardAndReleasesTheControl() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      JsonObject start = this.playerState(webSocket);
      acceptedResult(
          this.exchange(webSocket, PlayerMoveAction.COMMAND, walkForwardParams(WALK_TICKS)));
      this.awaitPlayer(
          webSocket,
          player -> horizontalDistance(start, player) >= WALKED_DISTANCE_BLOCKS,
          "a player that walked " + WALKED_DISTANCE_BLOCKS + " blocks");
      this.awaitSettledPosition(webSocket);
    }
  }

  @Test
  @DisplayName("Closing a session releases the controls it still held")
  void closingASessionReleasesItsHeldControls() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket observer = this.openSession()) {
      this.closeOpenScreen(observer);

      JsonObject start = this.playerState(observer);
      ClientWebSocket holder = this.openSession();
      try {
        acceptedResult(
            this.exchange(
                holder, PlayerMoveAction.COMMAND, walkForwardParams(PlayerMoveAction.MAX_TICKS)));
        this.awaitPlayer(
            observer,
            player -> horizontalDistance(start, player) > STARTED_DISTANCE_BLOCKS,
            "a walking player");
      } finally {
        holder.close();
      }

      this.awaitSettledPosition(observer);
    }
  }

  @Test
  @DisplayName("A hotbar select and a mouse scroll change the selected slot")
  void hotbarSelectAndScrollChangeTheSelectedSlot() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      acceptedResult(
          this.exchange(webSocket, HotbarSelectAction.COMMAND, hotbarSelectParams(SELECTED_SLOT)));
      this.awaitSelectedSlot(webSocket, SELECTED_SLOT);

      acceptedResult(this.exchange(webSocket, MouseScrollAction.COMMAND, mouseScrollParams(1.0d)));
      this.awaitSelectedSlot(webSocket, SELECTED_SLOT - 1);
    }
  }

  @Test
  @DisplayName("Text input without an open screen is denied")
  void textInputNeedsAnOpenScreen() throws IOException, InterruptedException {
    this.assumeInputScenario();

    try (ClientWebSocket webSocket = this.openSession()) {
      this.closeOpenScreen(webSocket);

      Assertions.assertEquals(
          ApiErrorCode.POLICY_DENIED.name(),
          errorCode(this.exchange(webSocket, TextInputAction.COMMAND, textParams("hello"))));
    }
  }

  @Test
  @DisplayName("Releasing every held input is accepted wherever the client stands")
  void releaseAllIsAccepted() throws InterruptedException {
    try (ClientWebSocket webSocket = this.openSession()) {
      long deadline = System.currentTimeMillis() + SCENARIO_TIMEOUT_MILLIS;
      JsonObject message = this.exchange(webSocket, ReleaseAllAction.COMMAND);
      while (isTimedOut(message)) {
        Assertions.assertTrue(
            System.currentTimeMillis() < deadline,
            "The client kept its tick loop blocked, so no queued action ever ran.");
        Thread.sleep(POLL_INTERVAL_MILLIS);
        message = this.exchange(webSocket, ReleaseAllAction.COMMAND);
      }

      acceptedResult(message);
    }
  }

  @Test
  @DisplayName("On a multiplayer server control is denied while releasing inputs stays allowed")
  void multiplayerDeniesControl() throws IOException, InterruptedException {
    Assumptions.assumeTrue(
        ConnectionMode.MULTIPLAYER.name().equals(this.status().get("connectionMode").getAsString()),
        "The running client is not connected to a multiplayer server.");

    try (ClientWebSocket webSocket = this.openSession()) {
      Assertions.assertEquals(
          ApiErrorCode.POLICY_DENIED.name(),
          errorCode(
              this.exchange(webSocket, PlayerMoveAction.COMMAND, walkForwardParams(WALK_TICKS))));
      Assertions.assertEquals(
          ApiErrorCode.POLICY_DENIED.name(),
          errorCode(this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(INVENTORY_KEY))));
      acceptedResult(this.exchange(webSocket, ReleaseAllAction.COMMAND));
    }
  }

  private void assertCursorAt(ClientWebSocket webSocket, double x, double y)
      throws InterruptedException {
    JsonObject cursor = this.screenState(webSocket).getAsJsonObject("cursor");
    Assertions.assertEquals(x, cursor.get("x").getAsDouble(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(y, cursor.get("y").getAsDouble(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
    Assertions.assertEquals(CoordinateSpace.GUI.wireName(), cursor.get("space").getAsString());
  }

  private void clickAt(ClientWebSocket webSocket, double x, double y) throws InterruptedException {
    acceptedResult(this.exchange(webSocket, MouseButtonAction.COMMAND, mouseButtonParams(x, y)));
  }

  private void openInventory(ClientWebSocket webSocket) throws InterruptedException {
    this.closeOpenScreen(webSocket);
    acceptedResult(this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(INVENTORY_KEY)));
    this.awaitScreen(
        webSocket,
        reported -> INVENTORY_SCREEN_ID.equals(screenId(reported)),
        "the inventory open");
  }

  private void closeOpenScreen(ClientWebSocket webSocket) throws InterruptedException {
    if (!this.screenState(webSocket).getAsJsonObject("screen").get("open").getAsBoolean()) {
      return;
    }

    acceptedResult(
        this.exchange(webSocket, KeyInputAction.COMMAND, keyParams(KeyNames.KEY_ESCAPE)));
    this.awaitScreen(
        webSocket, reported -> !reported.get("open").getAsBoolean(), "every screen closed");
  }

  private <T> T awaitState(
      ClientWebSocket webSocket,
      StateSource<T> source,
      Predicate<T> matches,
      Function<T, String> failure)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + OBSERVATION_TIMEOUT_MILLIS;
    T state = source.read(webSocket);
    while (!matches.test(state)) {
      if (System.currentTimeMillis() > deadline) {
        return Assertions.fail(failure.apply(state));
      }

      Thread.sleep(POLL_INTERVAL_MILLIS);
      state = source.read(webSocket);
    }

    return state;
  }

  private JsonObject awaitScreen(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    return this.awaitState(
        webSocket,
        connection -> this.screenState(connection).getAsJsonObject("screen"),
        matches,
        screen -> "The client never reported " + expectation + ", last report " + screen);
  }

  private JsonObject awaitPlayer(
      ClientWebSocket webSocket, Predicate<JsonObject> matches, String expectation)
      throws InterruptedException {
    return this.awaitState(
        webSocket,
        this::playerState,
        matches,
        player -> "The client never reported " + expectation + ", last report " + player);
  }

  private void awaitSelectedSlot(ClientWebSocket webSocket, int expectedSlot)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        this::selectedSlot,
        selectedSlot -> selectedSlot == expectedSlot,
        selectedSlot ->
            "The client selected slot " + selectedSlot + " instead of slot " + expectedSlot + ".");
  }

  private void awaitSettledPosition(ClientWebSocket webSocket) throws InterruptedException {
    long deadline = System.currentTimeMillis() + SETTLE_TIMEOUT_MILLIS;
    JsonObject previous = this.playerState(webSocket);
    while (System.currentTimeMillis() < deadline) {
      Thread.sleep(POLL_INTERVAL_MILLIS);

      JsonObject current = this.playerState(webSocket);
      if (horizontalDistance(previous, current) < SETTLED_DISTANCE_BLOCKS) {
        return;
      }

      previous = current;
    }

    Assertions.fail("The player kept walking, so the movement control stayed held.");
  }

  private void awaitHotbarItem(ClientWebSocket webSocket, int slot, String expectedItem)
      throws InterruptedException {
    this.awaitState(
        webSocket,
        connection -> this.hotbarItem(connection, slot),
        expectedItem::equals,
        item -> "Slot " + slot + " carries " + item + " instead of " + expectedItem + ".");
  }

  private String hotbarItem(ClientWebSocket webSocket, int slot) throws InterruptedException {
    return this.hotbar(webSocket)
        .getAsJsonArray("slots")
        .get(slot)
        .getAsJsonObject()
        .get("item")
        .getAsString();
  }

  private int selectedSlot(ClientWebSocket webSocket) throws InterruptedException {
    return this.hotbar(webSocket).get("selectedSlot").getAsInt();
  }

  private JsonObject hotbar(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, HotbarStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("hotbar");
  }

  private JsonObject playerState(ClientWebSocket webSocket) throws InterruptedException {
    JsonObject result = this.result(webSocket, PlayerStateCommandHandler.COMMAND);
    Assertions.assertTrue(result.get("available").getAsBoolean(), result.toString());

    return result.getAsJsonObject("player");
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
          "The input client test scenario never simulated its player, so the chunk below it never"
              + " reached the client.");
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

  @FunctionalInterface
  private interface StateSource<T> {
    T read(ClientWebSocket webSocket) throws InterruptedException;
  }
}
