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

package de.markusbordihn.clientruntimeinterfacetoolkit.input;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InputRouterTest {

  private static final double TOLERANCE = 1.0e-9d;
  private static final int ESCAPE = KeyNames.glfwCodeOf(KeyNames.KEY_ESCAPE);
  private static final int KEY_E = KeyNames.glfwCodeOf("e");
  private static final int LEFT_SHIFT = KeyNames.glfwCodeOf(KeyModifier.SHIFT);

  private static KeyInputAction key(String keyName, int keyCode, KeyAction keyAction) {
    return new KeyInputAction(keyName, keyCode, keyAction, List.of(), 0);
  }

  private static InputPlan route(ClientAction action, InputEnvironment environment) {
    return InputRouter.route(
        action, new InputContext(environment, environment.mouseCursor(), Set.of()));
  }

  @Test
  @DisplayName("Escape in the world opens the pause menu instead of pressing a binding")
  void escapeInWorldPausesTheGame() {
    InputPlan plan = route(key(KeyNames.KEY_ESCAPE, ESCAPE, KeyAction.TAP), InputFixtures.world());
    Assertions.assertEquals(List.of(new InputDelivery.PauseGame()), plan.deliveries());
  }

  @Test
  @DisplayName("Releasing escape in the world does nothing")
  void escapeReleaseInWorldDoesNothing() {
    InputPlan plan =
        route(key(KeyNames.KEY_ESCAPE, ESCAPE, KeyAction.RELEASE), InputFixtures.world());
    Assertions.assertTrue(plan.deliveries().isEmpty());
    Assertions.assertFalse(plan.isRefused());
  }

  @Test
  @DisplayName("Escape with an open screen goes to the screen itself")
  void escapeWithOpenScreenGoesToTheScreen() {
    InputPlan plan = route(key(KeyNames.KEY_ESCAPE, ESCAPE, KeyAction.TAP), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenKey(ESCAPE, 0, 0, true),
            new InputDelivery.ScreenKey(ESCAPE, 0, 0, false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Refuses the fullscreen key because it recreates the window")
  void refusesTheFullscreenKey() {
    InputPlan plan =
        route(
            key(
                KeyNames.KEY_FULLSCREEN,
                KeyNames.glfwCodeOf(KeyNames.KEY_FULLSCREEN),
                KeyAction.TAP),
            InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Refuses F4 while F3 is held because it would close the game")
  void refusesDebugQuickActionWhileDebugIsHeld() {
    InputContext context =
        new InputContext(
            InputFixtures.world(),
            CursorSnapshot.ORIGIN,
            Set.of(HeldInputKey.boundKey(KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG))));
    InputPlan plan =
        InputRouter.route(
            key(
                KeyNames.KEY_DEBUG_QUICK_ACTION,
                KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION),
                KeyAction.TAP),
            context);
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Allows F4 when F3 is not held")
  void allowsDebugQuickActionWithoutDebugHeld() {
    InputPlan plan =
        route(
            key(
                KeyNames.KEY_DEBUG_QUICK_ACTION,
                KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION),
                KeyAction.TAP),
            InputFixtures.world());
    Assertions.assertFalse(plan.isRefused());
  }

  @Test
  @DisplayName("Refuses a key name that is not in the table")
  void refusesAnUnknownKeyName() {
    InputPlan plan =
        route(
            key("nonexistent", KeyNames.UNKNOWN_GLFW_KEY_CODE, KeyAction.TAP),
            InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Taps a bound key as press, click and release in the world")
  void tapsABoundKeyInTheWorld() {
    InputPlan plan = route(key("e", KEY_E, KeyAction.TAP), InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.BoundKey(KEY_E, true),
            new InputDelivery.BoundKeyClick(KEY_E),
            new InputDelivery.BoundKey(KEY_E, false)),
        plan.deliveries());
    Assertions.assertTrue(plan.holds().isEmpty());
  }

  @Test
  @DisplayName("Wraps a bound key press into its modifier keys")
  void wrapsABoundKeyIntoItsModifiers() {
    KeyInputAction action =
        new KeyInputAction("e", KEY_E, KeyAction.TAP, List.of(KeyModifier.SHIFT), 0);
    InputPlan plan = route(action, InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.BoundKey(LEFT_SHIFT, true),
            new InputDelivery.BoundKey(KEY_E, true),
            new InputDelivery.BoundKeyClick(KEY_E),
            new InputDelivery.BoundKey(KEY_E, false),
            new InputDelivery.BoundKey(LEFT_SHIFT, false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Registers a release for a bound key press that is held")
  void registersAReleaseForAHeldBoundKey() {
    KeyInputAction action = new KeyInputAction("e", KEY_E, KeyAction.PRESS, List.of(), 5);
    InputPlan plan = route(action, InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new HeldInput(
                HeldInputKey.boundKey(KEY_E), 5, new InputDelivery.BoundKey(KEY_E, false))),
        plan.holds());
  }

  @Test
  @DisplayName("Registers a release for a screen key press that is held")
  void registersAReleaseForAHeldScreenKey() {
    KeyInputAction action = new KeyInputAction("e", KEY_E, KeyAction.PRESS, List.of(), 5);
    InputPlan plan = route(action, InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new HeldInput(
                HeldInputKey.screenKey(KEY_E), 5, new InputDelivery.ScreenKey(KEY_E, 0, 0, false))),
        plan.holds());
  }

  @Test
  @DisplayName("Refuses text input without an open screen")
  void refusesTextInputWithoutAScreen() {
    InputPlan plan = route(new TextInputAction("hi"), InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Types text as one character event per code point")
  void typesTextAsCharacterEvents() {
    InputPlan plan = route(new TextInputAction("hi"), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenCharacter('h', 0), new InputDelivery.ScreenCharacter('i', 0)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Keeps a surrogate pair as a single character event")
  void keepsASurrogatePairTogether() {
    InputPlan plan = route(new TextInputAction("😀"), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(new InputDelivery.ScreenCharacter(0x1F600, 0)), plan.deliveries());
  }

  @Test
  @DisplayName("Refuses absolute mouse movement without an open screen")
  void refusesAbsoluteMouseMovementWithoutAScreen() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.ABSOLUTE, 10.0d, 20.0d), InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Moves the virtual cursor to an absolute position on a screen")
  void movesTheVirtualCursorToAnAbsolutePosition() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.ABSOLUTE, 120.0d, 60.0d), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(new InputDelivery.ScreenMouseMove(120.0d, 60.0d)), plan.deliveries());
    Assertions.assertEquals(new CursorSnapshot(120.0d, 60.0d, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Clamps an absolute position to the scaled screen")
  void clampsAnAbsolutePositionToTheScreen() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.ABSOLUTE, 5000.0d, -20.0d), InputFixtures.screen());
    Assertions.assertEquals(
        new CursorSnapshot(InputFixtures.GUI_WIDTH - 1.0d, 0.0d, CoordinateSpace.GUI),
        plan.cursor());
  }

  @Test
  @DisplayName("Adds a relative movement to the current cursor on a screen")
  void addsRelativeMovementToTheCursor() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.RELATIVE, 5.0d, -4.0d), InputFixtures.screen());
    Assertions.assertEquals(new CursorSnapshot(15.0d, 16.0d, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Turns the player when a relative movement arrives in the world")
  void turnsThePlayerOnRelativeMovementInTheWorld() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.RELATIVE, 10.0d, 4.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
    Assertions.assertEquals(
        CameraTurn.turnUnitsForMouseDelta(10.0d, InputFixtures.SENSITIVITY),
        turn.yawTurnUnits(),
        TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForMouseDelta(4.0d, InputFixtures.SENSITIVITY),
        turn.pitchTurnUnits(),
        TOLERANCE);
  }

  @Test
  @DisplayName("Refuses a relative movement in the world without a player")
  void refusesRelativeMovementWithoutAPlayer() {
    InputPlan plan =
        route(
            new MouseMoveAction(MoveMode.RELATIVE, 10.0d, 4.0d),
            InputFixtures.worldWithoutPlayer());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, plan.refusal().code());
  }

  @Test
  @DisplayName("Clicks a bound mouse button in the world")
  void clicksABoundMouseButtonInTheWorld() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.CLICK, null, null, 0),
            InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), true),
            new InputDelivery.BoundMouseButtonClick(MouseButton.LEFT.code()),
            new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Refuses mouse button coordinates in the world")
  void refusesMouseButtonCoordinatesInTheWorld() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.CLICK, 10.0d, 20.0d, 0),
            InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Moves to the given position before clicking on a screen")
  void movesBeforeClickingOnAScreen() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.CLICK, 30.0d, 40.0d, 0),
            InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(30.0d, 40.0d),
            new InputDelivery.ScreenMouseButton(30.0d, 40.0d, MouseButton.LEFT.code(), true),
            new InputDelivery.ScreenMouseButton(30.0d, 40.0d, MouseButton.LEFT.code(), false)),
        plan.deliveries());
    Assertions.assertEquals(new CursorSnapshot(30.0d, 40.0d, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Clicks at the current cursor when no position is given on a screen")
  void clicksAtTheCurrentCursorOnAScreen() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.RIGHT, MouseAction.CLICK, null, null, 0),
            InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseButton(10.0d, 20.0d, MouseButton.RIGHT.code(), true),
            new InputDelivery.ScreenMouseButton(10.0d, 20.0d, MouseButton.RIGHT.code(), false)),
        plan.deliveries());
    Assertions.assertNull(plan.cursor());
  }

  @Test
  @DisplayName("Registers a release for a held mouse button")
  void registersAReleaseForAHeldMouseButton() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.PRESS, null, null, 12),
            InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new HeldInput(
                HeldInputKey.mouseButton(MouseButton.LEFT),
                12,
                new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), false))),
        plan.holds());
  }

  @Test
  @DisplayName("Scrolling in the world moves the hotbar selection")
  void scrollingInTheWorldMovesTheHotbar() {
    InputPlan plan = route(new MouseScrollAction(-1.0d), InputFixtures.world());
    Assertions.assertEquals(List.of(new InputDelivery.SwapHotbarPaint(-1.0d)), plan.deliveries());
  }

  @Test
  @DisplayName("Scrolling on a screen goes to the screen at the cursor")
  void scrollingOnAScreenGoesToTheScreen() {
    InputPlan plan = route(new MouseScrollAction(2.0d), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(new InputDelivery.ScreenMouseScroll(10.0d, 20.0d, 2.0d)), plan.deliveries());
  }

  @Test
  @DisplayName("Turns by the given degrees for a relative look")
  void turnsByTheGivenDegrees() {
    InputPlan plan =
        route(new CameraLookAction(MoveMode.RELATIVE, 30.0d, -15.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(30.0d), turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(-15.0d), turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Converts an absolute look into the turn that reaches it")
  void convertsAnAbsoluteLookIntoATurn() {
    InputEnvironment environment = InputFixtures.world(ConnectionMode.SINGLEPLAYER, 30.0d, 10.0d);
    InputPlan plan = route(new CameraLookAction(MoveMode.ABSOLUTE, 90.0d, 45.0d), environment);
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(60.0d), turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(35.0d), turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Takes the shorter way around for an absolute yaw")
  void takesTheShorterWayAroundForAnAbsoluteYaw() {
    InputEnvironment environment = InputFixtures.world(ConnectionMode.SINGLEPLAYER, 170.0d, 0.0d);
    InputPlan plan = route(new CameraLookAction(MoveMode.ABSOLUTE, -170.0d, 0.0d), environment);
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(20.0d), turn.yawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Clamps an absolute pitch before turning")
  void clampsAnAbsolutePitchBeforeTurning() {
    InputPlan plan =
        route(new CameraLookAction(MoveMode.ABSOLUTE, 0.0d, 200.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn =
        Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(CameraTurn.MAXIMUM_PITCH_DEGREES),
        turn.pitchTurnUnits(),
        TOLERANCE);
  }

  @Test
  @DisplayName("Refuses a camera look without a player")
  void refusesACameraLookWithoutAPlayer() {
    InputPlan plan =
        route(
            new CameraLookAction(MoveMode.RELATIVE, 30.0d, 0.0d),
            InputFixtures.worldWithoutPlayer());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, plan.refusal().code());
  }

  @Test
  @DisplayName("Presses the requested movement controls and releases the others")
  void pressesTheRequestedMovementControls() {
    InputPlan plan =
        route(new PlayerMoveAction(1, -1, true, false, false, 20), InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.PlayerControlState(PlayerControl.FORWARD, true),
            new InputDelivery.PlayerControlState(PlayerControl.BACK, false),
            new InputDelivery.PlayerControlState(PlayerControl.RIGHT, false),
            new InputDelivery.PlayerControlState(PlayerControl.LEFT, true),
            new InputDelivery.PlayerControlState(PlayerControl.JUMP, true),
            new InputDelivery.PlayerControlState(PlayerControl.SNEAK, false),
            new InputDelivery.PlayerControlState(PlayerControl.SPRINT, false)),
        plan.deliveries());
    Assertions.assertEquals(
        List.of(
            HeldInputKey.playerControl(PlayerControl.FORWARD),
            HeldInputKey.playerControl(PlayerControl.LEFT),
            HeldInputKey.playerControl(PlayerControl.JUMP)),
        plan.holds().stream().map(HeldInput::key).toList());
  }

  @Test
  @DisplayName("Refuses a movement without a player")
  void refusesAMovementWithoutAPlayer() {
    InputPlan plan =
        route(
            new PlayerMoveAction(1, 0, false, false, false, 1), InputFixtures.worldWithoutPlayer());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, plan.refusal().code());
  }

  @Test
  @DisplayName("Selects a hotbar slot when a player is available")
  void selectsAHotbarSlot() {
    InputPlan plan = route(new HotbarSelectAction(4), InputFixtures.world());
    Assertions.assertEquals(List.of(new InputDelivery.SelectHotbarSlot(4)), plan.deliveries());
  }

  @Test
  @DisplayName("Refuses a hotbar selection without a player")
  void refusesAHotbarSelectionWithoutAPlayer() {
    InputPlan plan = route(new HotbarSelectAction(4), InputFixtures.worldWithoutPlayer());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, plan.refusal().code());
  }

  @Test
  @DisplayName("Releases every binding at once")
  void releasesEveryBinding() {
    InputPlan plan = route(ReleaseAllAction.INSTANCE, InputFixtures.menu());
    Assertions.assertEquals(List.of(new InputDelivery.ReleaseAllBindings()), plan.deliveries());
  }
}
