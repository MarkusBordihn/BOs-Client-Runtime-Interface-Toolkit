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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.CameraApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.ControlApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.GuiApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.InputApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Cursor;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Hotbar;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Presentation;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Screen;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StateHotbarGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Window;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class InputClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String INVENTORY_KEY = "e";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";
  private static final String CHAT_BINDING = "key.chat";
  private static final String CHAT_BINDING_DEFAULT_KEY = "t";
  private static final String UNBOUND_BINDING = "key.doesnotexist";

  private static final String PARAMETER_KEY = "key";
  private static final String PARAMETER_BINDING = "binding";
  private static final String PARAMETER_TEXT = "text";
  private static final String PARAMETER_SUBMIT = "submit";
  private static final String PARAMETER_MODE = "mode";
  private static final String PARAMETER_X = "x";
  private static final String PARAMETER_Y = "y";
  private static final String PARAMETER_YAW = "yaw";
  private static final String PARAMETER_DELTA = "delta";
  private static final String PARAMETER_SLOT = "slot";
  private static final String PARAMETER_FORWARD = "forward";
  private static final String PARAMETER_TICKS = "ticks";

  private static final String FIELD_ACTION_ID = "actionId";
  private static final String FIELD_ACCEPTED = "accepted";
  private static final String FIELD_EXECUTED_AT_TICK = "executedAtTick";
  private static final String FIELD_SEQUENCE_AFTER = "sequenceAfter";

  private static final int WALK_TICKS = 20;
  private static final int SELECTED_SLOT = 4;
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
  private static final double SCROLL_DELTA = 1.0d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SETTLE_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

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

  private static double hotbarSlotCenterX(Window window, int slot) {
    return (window.guiWidth() - INVENTORY_GUI_WIDTH) / 2 + FIRST_SLOT_CENTER_X + slot * SLOT_PITCH;
  }

  private static double hotbarSlotCenterY(Window window) {
    return (window.guiHeight() - INVENTORY_GUI_HEIGHT) / 2 + HOTBAR_SLOT_CENTER_Y;
  }

  private static double horizontalDistance(Position position, Position otherPosition) {
    double deltaX = position.x() - otherPosition.x();
    double deltaZ = position.z() - otherPosition.z();

    return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
  }

  private static Parameters keyParameters(String keyName) {
    return Parameters.of(PARAMETER_KEY, keyName);
  }

  private static Parameters bindingParameters(String bindingName) {
    return Parameters.of(PARAMETER_BINDING, bindingName);
  }

  private static Parameters textParameters(String text) {
    return Parameters.of(PARAMETER_TEXT, text);
  }

  private static Parameters submittedTextParameters(String text) {
    return textParameters(text).with(PARAMETER_SUBMIT, true);
  }

  private static Parameters mouseMoveParameters(MoveMode mode, double x, double y) {
    return Parameters.of(PARAMETER_MODE, mode.wireName()).with(PARAMETER_X, x).with(PARAMETER_Y, y);
  }

  private static Parameters mouseButtonParameters(double x, double y) {
    return Parameters.of().with(PARAMETER_X, x).with(PARAMETER_Y, y);
  }

  private static Parameters absoluteYawParameters(double yawDegrees) {
    return Parameters.of(PARAMETER_MODE, MoveMode.ABSOLUTE.wireName())
        .with(PARAMETER_YAW, yawDegrees);
  }

  private static Parameters walkForwardParameters(int ticks) {
    return Parameters.of().with(PARAMETER_FORWARD, 1L).with(PARAMETER_TICKS, ticks);
  }

  private static JsonValue assertAccepted(JsonValue result) {
    Assertions.assertTrue(result.flag(FIELD_ACCEPTED), result.toString());
    Assertions.assertFalse(result.string(FIELD_ACTION_ID).isBlank(), result.toString());
    Assertions.assertTrue(result.integer(FIELD_SEQUENCE_AFTER) > 0L, result.toString());

    return result;
  }

  private static JsonValue acceptedResult(String command) {
    return assertAccepted(CLIENT.run(command));
  }

  private static JsonValue acceptedResult(String command, Parameters parameters) {
    return assertAccepted(CLIENT.run(command, parameters));
  }

  private static CommandFailedException refusedCommand(String command, Parameters parameters) {
    return Assertions.assertThrows(
        CommandFailedException.class, () -> CLIENT.run(command, parameters));
  }

  private static Player player() {
    StatePlayerGetResult state = CLIENT.state().playerGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.player().orElseThrow();
  }

  private static Screen screen() {
    return CLIENT.state().screenGet().screen();
  }

  private static Window window() {
    return CLIENT.state().screenGet().window();
  }

  private static Cursor cursor() {
    return CLIENT.state().screenGet().cursor();
  }

  private static Hotbar hotbar() {
    StateHotbarGetResult state = CLIENT.state().hotbarGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.hotbar().orElseThrow();
  }

  private static int hotbarSlotMatching(Hotbar hotbar, Predicate<String> matches, String missing) {
    for (int slot = 0; slot < hotbar.slots().size(); slot++) {
      if (matches.test(hotbar.slots().get(slot).item())) {
        return slot;
      }
    }

    return Assertions.fail(missing + " " + hotbar);
  }

  private static Player awaitPlayer(Predicate<Player> matches, String expectation) {
    return awaitPlayer(OBSERVATION_TIMEOUT, matches, expectation);
  }

  private static Player awaitPlayer(
      Duration timeout, Predicate<Player> matches, String expectation) {
    long deadline = System.nanoTime() + timeout.toNanos();
    Player state = player();
    while (!matches.test(state)) {
      if (System.nanoTime() > deadline) {
        return Assertions.fail(
            "The client never reported " + expectation + ", last report " + state);
      }

      sleep(POLL_INTERVAL);
      state = player();
    }

    return state;
  }

  private static void awaitSettledPosition() {
    long deadline = System.nanoTime() + SETTLE_TIMEOUT.toNanos();
    Position previous = player().position();
    while (System.nanoTime() < deadline) {
      sleep(POLL_INTERVAL);

      Position current = player().position();
      if (horizontalDistance(previous, current) < SETTLED_DISTANCE_BLOCKS) {
        return;
      }

      previous = current;
    }

    Assertions.fail("The player kept walking, so the movement control stayed held.");
  }

  private static void assertCursorAt(double x, double y) {
    Cursor cursor = cursor();
    Assertions.assertEquals(x, cursor.x(), CURSOR_TOLERANCE_PIXELS, "Cursor x");
    Assertions.assertEquals(y, cursor.y(), CURSOR_TOLERANCE_PIXELS, "Cursor y");
    Assertions.assertEquals(CoordinateSpace.GUI.wireName(), cursor.space());
  }

  private static void clickAt(double x, double y) {
    acceptedResult(InputApi.COMMAND_MOUSE_BUTTON, mouseButtonParameters(x, y));
  }

  private static void openInventory() {
    closeOpenScreen();
    acceptedResult(InputApi.COMMAND_KEY, keyParameters(INVENTORY_KEY));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(INVENTORY_SCREEN_ID));
  }

  private static void closeOpenScreen() {
    if (!screen().open()) {
      return;
    }

    acceptedResult(InputApi.COMMAND_KEY, keyParameters(KeyNames.KEY_ESCAPE));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static void awaitPlayerOnTheGround() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    awaitPlayer(
        SCENARIO_TIMEOUT,
        player -> player.movement().onGround(),
        "a player standing on the ground, so the chunk below it never reached the client");
  }

  private static void sleep(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for the client.", e);
    }
  }

  @AfterEach
  void leaveEveryScreenClosed() {
    if (!ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      return;
    }

    closeOpenScreen();
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The inventory key opens the inventory and escape closes it again")
  void keyInputOpensAndClosesTheInventory() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    JsonValue result = acceptedResult(InputApi.COMMAND_KEY, keyParameters(INVENTORY_KEY));
    Assertions.assertTrue(result.find(FIELD_EXECUTED_AT_TICK).isPresent(), result.toString());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(INVENTORY_SCREEN_ID));

    Screen screen = screen();
    Assertions.assertEquals(Optional.of(true), screen.isContainerScreen(), screen.toString());
    Assertions.assertEquals(Optional.of(false), screen.isPauseScreen(), screen.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A key binding opens the chat and the submitted command reaches the server")
  void keyBindingOpensTheChatAndSubmitsACommand() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    Position start = player().position();
    JsonValue result = acceptedResult(InputApi.COMMAND_KEY, bindingParameters(CHAT_BINDING));
    Assertions.assertEquals(
        CHAT_BINDING_DEFAULT_KEY, result.string(PARAMETER_KEY), result.toString());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(CHAT_SCREEN_ID));

    acceptedResult(
        GuiApi.COMMAND_TYPE, submittedTextParameters("/" + ClientScenarios.STEP_FORWARD_COMMAND));
    awaitPlayer(
        player -> player.position().x() - start.x() >= TELEPORTED_DISTANCE_BLOCKS,
        "a player that the command moved along x");
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A key binding no client knows is refused")
  void unboundKeyBindingIsRefused() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    CommandFailedException refused =
        refusedCommand(InputApi.COMMAND_KEY, bindingParameters(UNBOUND_BINDING));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName(
      "An absolute mouse move and a click carry the virtual cursor without leaving the GUI")
  void mouseInputMovesTheVirtualCursor() {
    awaitPlayerOnTheGround();
    openInventory();

    Window window = window();
    double guiWidth = window.guiWidth();
    double guiHeight = window.guiHeight();

    acceptedResult(
        InputApi.COMMAND_MOUSE_MOVE,
        mouseMoveParameters(MoveMode.ABSOLUTE, guiWidth / 2.0d, guiHeight / 2.0d));
    assertCursorAt(guiWidth / 2.0d, guiHeight / 2.0d);

    acceptedResult(InputApi.COMMAND_MOUSE_BUTTON, mouseButtonParameters(CLICK_X, CLICK_Y));
    assertCursorAt(CLICK_X, CLICK_Y);

    acceptedResult(
        InputApi.COMMAND_MOUSE_MOVE,
        mouseMoveParameters(
            MoveMode.ABSOLUTE, guiWidth + OUT_OF_SCREEN_OFFSET, guiHeight + OUT_OF_SCREEN_OFFSET));
    assertCursorAt(guiWidth - 1.0d, guiHeight - 1.0d);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A click in the open inventory carries an item into another hotbar slot")
  void mouseClickInTheInventoryMovesAnItem() {
    awaitPlayerOnTheGround();
    openInventory();

    Window window = window();
    Hotbar hotbar = hotbar();
    int sourceSlot =
        hotbarSlotMatching(
            hotbar,
            carried -> !ItemStackSnapshot.AIR_ITEM.equals(carried),
            "No hotbar slot carries an item.");
    int targetSlot =
        hotbarSlotMatching(
            hotbar, ItemStackSnapshot.AIR_ITEM::equals, "The hotbar has no free slot.");
    double sourceX = hotbarSlotCenterX(window, sourceSlot);
    double targetX = hotbarSlotCenterX(window, targetSlot);
    double slotY = hotbarSlotCenterY(window);
    String item = hotbar.slots().get(sourceSlot).item();

    clickAt(sourceX, slotY);
    clickAt(targetX, slotY);
    CLIENT.await(
        OBSERVATION_TIMEOUT,
        Until.itemInSlot(targetSlot, item),
        Until.itemInSlot(sourceSlot, ItemStackSnapshot.AIR_ITEM));

    clickAt(targetX, slotY);
    clickAt(sourceX, slotY);
    CLIENT.await(
        OBSERVATION_TIMEOUT,
        Until.itemInSlot(sourceSlot, item),
        Until.itemInSlot(targetSlot, ItemStackSnapshot.AIR_ITEM));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName(
      "A relative mouse move in a world turns the camera and leaves the cursor where it is")
  void relativeMouseMoveTurnsTheCamera() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    Cursor cursorBefore = cursor();
    double yawBefore = player().rotation().yaw();

    acceptedResult(
        InputApi.COMMAND_MOUSE_MOVE,
        mouseMoveParameters(MoveMode.RELATIVE, RELATIVE_MOUSE_DELTA, 0.0d));
    awaitPlayer(
        player -> yawOffsetDegrees(player.rotation().yaw(), yawBefore) > YAW_TOLERANCE_DEGREES,
        "a camera that turned away from " + yawBefore + " degrees");

    Cursor cursorAfter = cursor();
    Assertions.assertEquals(
        cursorBefore.x(),
        cursorAfter.x(),
        CURSOR_TOLERANCE_PIXELS,
        "Looking around moved the cursor instead of the camera.");
    Assertions.assertEquals(
        cursorBefore.y(),
        cursorAfter.y(),
        CURSOR_TOLERANCE_PIXELS,
        "Looking around moved the cursor instead of the camera.");
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("An absolute camera look reaches the requested yaw")
  void cameraLookReachesTheAbsoluteYaw() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    acceptedResult(CameraApi.COMMAND_LOOK, absoluteYawParameters(ABSOLUTE_YAW_DEGREES));
    awaitPlayer(
        player ->
            yawOffsetDegrees(player.rotation().yaw(), ABSOLUTE_YAW_DEGREES)
                <= YAW_TOLERANCE_DEGREES,
        "a camera looking at " + ABSOLUTE_YAW_DEGREES + " degrees");
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A forward move walks the player and releases the control when the hold expires")
  void playerMoveWalksForwardAndReleasesTheControl() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    Position start = player().position();
    acceptedResult(ControlApi.COMMAND_PLAYER_MOVE, walkForwardParameters(WALK_TICKS));
    awaitPlayer(
        player -> horizontalDistance(start, player.position()) >= WALKED_DISTANCE_BLOCKS,
        "a player that walked " + WALKED_DISTANCE_BLOCKS + " blocks");
    awaitSettledPosition();
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Closing a session releases the controls it still held")
  void closingASessionReleasesItsHeldControls() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    Position start = player().position();
    try (GameClient holder = CLIENT.openSession()) {
      assertAccepted(
          holder.run(
              ControlApi.COMMAND_PLAYER_MOVE, walkForwardParameters(PlayerMoveAction.MAX_TICKS)));
      awaitPlayer(
          player -> horizontalDistance(start, player.position()) > STARTED_DISTANCE_BLOCKS,
          "a walking player");
    }

    awaitSettledPosition();
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A hotbar select and a mouse scroll change the selected slot")
  void hotbarSelectAndScrollChangeTheSelectedSlot() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    acceptedResult(
        ControlApi.COMMAND_HOTBAR_SELECT, Parameters.of().with(PARAMETER_SLOT, SELECTED_SLOT));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.hotbarSlot(SELECTED_SLOT));

    acceptedResult(
        InputApi.COMMAND_MOUSE_SCROLL, Parameters.of().with(PARAMETER_DELTA, SCROLL_DELTA));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.hotbarSlot(SELECTED_SLOT - 1));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Text input without an open screen is denied")
  void textInputNeedsAnOpenScreen() {
    awaitPlayerOnTheGround();
    closeOpenScreen();

    CommandFailedException denied = refusedCommand(InputApi.COMMAND_TEXT, textParameters("hello"));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), denied.errorCode(), denied.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A key only the keyboard handler reads is denied without a screen and hides nothing")
  void keyboardHandlerKeyIsDeniedWithoutAScreen() {
    awaitPlayerOnTheGround();
    closeOpenScreen();
    Presentation before = CLIENT.state().screenGet().presentation();

    CommandFailedException denied =
        refusedCommand(InputApi.COMMAND_KEY, keyParameters(KeyNames.KEY_HIDE_GUI));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), denied.errorCode(), denied.getMessage());
    Assertions.assertEquals(before, CLIENT.state().screenGet().presentation());
  }

  @Test
  @DisplayName("Releasing every held input is accepted wherever the client stands")
  void releaseAllIsAccepted() {
    long deadline = System.nanoTime() + SCENARIO_TIMEOUT.toNanos();
    while (true) {
      try {
        acceptedResult(ControlApi.COMMAND_RELEASE_ALL);
        return;
      } catch (CommandFailedException e) {
        Assertions.assertEquals(Optional.of(ApiErrorCode.TIMEOUT), e.errorCode(), e.getMessage());
        Assertions.assertTrue(
            System.nanoTime() < deadline,
            "The client kept its tick loop blocked, so no queued action ever ran.");
        sleep(POLL_INTERVAL);
      }
    }
  }

  @Test
  @DisplayName("On a multiplayer server control is denied while releasing inputs stays allowed")
  void multiplayerDeniesControl() {
    Assumptions.assumeTrue(
        ConnectionMode.MULTIPLAYER.name().equals(CLIENT.api().status().get().connectionMode()),
        "The running client is not connected to a multiplayer server.");

    CommandFailedException deniedMove =
        refusedCommand(ControlApi.COMMAND_PLAYER_MOVE, walkForwardParameters(WALK_TICKS));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), deniedMove.errorCode(), deniedMove.getMessage());

    CommandFailedException deniedKey =
        refusedCommand(InputApi.COMMAND_KEY, keyParameters(INVENTORY_KEY));
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), deniedKey.errorCode(), deniedKey.getMessage());

    acceptedResult(ControlApi.COMMAND_RELEASE_ALL);
  }
}
