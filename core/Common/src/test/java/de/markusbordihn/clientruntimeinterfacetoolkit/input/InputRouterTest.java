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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiDragAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorGlide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class InputRouterTest {

  private static final double TOLERANCE = 1.0e-9d;
  private static final int ESCAPE = KeyNames.glfwCodeOf(KeyNames.KEY_ESCAPE);
  private static final int KEY_E = KeyNames.glfwCodeOf("e");
  private static final int LEFT_SHIFT = KeyNames.glfwCodeOf(KeyModifier.SHIFT);
  private static final int ENTER = KeyNames.glfwCodeOf(KeyNames.KEY_ENTER);
  private static final int END = KeyNames.glfwCodeOf(KeyNames.KEY_END);
  private static final int BACKSPACE = KeyNames.glfwCodeOf(KeyNames.KEY_BACKSPACE);
  private static final WidgetTarget DONE_BUTTON = new WidgetTarget.ById(GuiFixtures.BUTTON_ID);
  private static final WidgetTarget FILLED_SLOT = new WidgetTarget.BySlot(GuiFixtures.FILLED_SLOT);
  private static final double BUTTON_CENTER_X = GuiFixtures.BUTTON_BOUNDS.centerX();
  private static final double BUTTON_CENTER_Y = GuiFixtures.BUTTON_BOUNDS.centerY();

  private static KeyInputAction key(String keyName, int keyCode, KeyAction keyAction) {
    return new KeyInputAction(keyName, keyCode, KeySource.PHYSICAL, keyAction, List.of(), 0);
  }

  private static KeyInputAction binding(String bindingName, int keyCode) {
    return new KeyInputAction(bindingName, keyCode, KeySource.BINDING, KeyAction.TAP, List.of(), 0);
  }

  private static GuiClickAction click(WidgetTarget target, List<KeyModifier> modifiers) {
    return new GuiClickAction(
        target,
        MouseButton.LEFT,
        modifiers,
        0,
        GuiAction.ANY_SCREEN,
        GuiClickAction.NO_EXPECTED_SCREEN);
  }

  private static GuiTypeAction typeAction(
      WidgetTarget target, String text, boolean clear, boolean submit) {
    return new GuiTypeAction(target, text, clear, submit, 0, GuiAction.ANY_SCREEN);
  }

  private static CameraLookAction look(MoveMode mode, double yawDegrees, double pitchDegrees) {
    return new CameraLookAction(mode, yawDegrees, pitchDegrees, null, 1);
  }

  private static InputPlan route(ClientAction action, InputEnvironment environment) {
    return InputRouter.route(
        action, new InputContext(environment, environment.mouseCursor(), Set.of()));
  }

  private static InputPlan routeWithPressedButton(ClientAction action, MouseButton pressedButton) {
    InputEnvironment environment = InputFixtures.screen();

    return InputRouter.route(
        action,
        new InputContext(
            environment, environment.mouseCursor(), Set.of(), null, pressedButton.code()));
  }

  private static InputDelivery.TurnPlayer turnOf(InputPlan plan) {
    return Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
  }

  private static InputPlan routeGui(ClientAction action, GuiSnapshot gui) {
    InputEnvironment environment = InputFixtures.screen();

    return InputRouter.route(
        action, new InputContext(environment, environment.mouseCursor(), Set.of(), gui));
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

  @ParameterizedTest(name = "{0}")
  @MethodSource("keysDeniedInTheWorld")
  @DisplayName("Refuses keys in the world that would act outside the game view")
  void refusesKeysDeniedInTheWorld(KeyInputAction action) {
    InputPlan plan = route(action, InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  private static Stream<Named<KeyInputAction>> keysDeniedInTheWorld() {
    return Stream.of(
        Named.of(
            "the fullscreen key, because it recreates the window",
            key(
                KeyNames.KEY_FULLSCREEN,
                KeyNames.glfwCodeOf(KeyNames.KEY_FULLSCREEN),
                KeyAction.TAP)),
        Named.of(
            "the hide gui key, instead of answering a silent ok",
            key(KeyNames.KEY_HIDE_GUI, KeyNames.glfwCodeOf(KeyNames.KEY_HIDE_GUI), KeyAction.TAP)),
        Named.of(
            "the screenshot binding",
            binding("key.screenshot", KeyNames.glfwCodeOf(KeyNames.KEY_SCREENSHOT))));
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
  @DisplayName("Passes the hide gui key to an open screen")
  void passesTheHideGuiKeyToAnOpenScreen() {
    InputPlan plan =
        route(
            key(KeyNames.KEY_HIDE_GUI, KeyNames.glfwCodeOf(KeyNames.KEY_HIDE_GUI), KeyAction.TAP),
            InputFixtures.screen());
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
  @DisplayName("Refuses a key binding that stayed unresolved and names it")
  void refusesAnUnresolvedKeyBinding() {
    InputPlan plan =
        route(binding("key.chat", KeyNames.UNKNOWN_GLFW_KEY_CODE), InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
    Assertions.assertTrue(plan.refusal().message().contains("key.chat"));
  }

  @Test
  @DisplayName("Routes a resolved key binding like the physical key it resolved to")
  void routesAResolvedKeyBindingLikeThePhysicalKey() {
    InputPlan plan = route(binding("key.chat", KEY_E), InputFixtures.world());
    Assertions.assertEquals(
        route(key("e", KEY_E, KeyAction.TAP), InputFixtures.world()).deliveries(),
        plan.deliveries());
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
        new KeyInputAction(
            "e", KEY_E, KeySource.PHYSICAL, KeyAction.TAP, List.of(KeyModifier.SHIFT), 0);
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
    KeyInputAction action =
        new KeyInputAction("e", KEY_E, KeySource.PHYSICAL, KeyAction.PRESS, List.of(), 5);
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
    KeyInputAction action =
        new KeyInputAction("e", KEY_E, KeySource.PHYSICAL, KeyAction.PRESS, List.of(), 5);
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
    InputPlan plan = route(new TextInputAction("hi", false), InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Types text as one character event per code point")
  void typesTextAsCharacterEvents() {
    InputPlan plan = route(new TextInputAction("hi", false), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenCharacter('h', 0), new InputDelivery.ScreenCharacter('i', 0)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Presses enter after the text when the text input asks to submit")
  void submitsTypedTextWithEnter() {
    InputPlan plan = route(new TextInputAction("a", true), InputFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenCharacter('a', 0),
            new InputDelivery.ScreenKey(ENTER, 0, 0, true),
            new InputDelivery.ScreenKey(ENTER, 0, 0, false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Keeps a surrogate pair as a single character event")
  void keepsASurrogatePairTogether() {
    InputPlan plan = route(new TextInputAction("😀", false), InputFixtures.screen());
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
  @DisplayName("Plans a glide instead of moving at once when the move has a duration")
  void plansAGlideForAMoveWithADuration() {
    CursorMotion motion = new CursorMotion(10, Easing.LINEAR);
    InputPlan plan =
        route(
            new MouseMoveAction(MoveMode.ABSOLUTE, 120.0d, 60.0d, motion), InputFixtures.screen());

    Assertions.assertEquals(List.of(), plan.deliveries());
    Assertions.assertEquals(
        new CursorGlide(new CursorSnapshot(120.0d, 60.0d, CoordinateSpace.GUI), motion, List.of()),
        plan.glide());
  }

  @Test
  @DisplayName("Refuses a gliding relative move in the world")
  void refusesAGlidingRelativeMoveInTheWorld() {
    InputPlan plan =
        route(
            new MouseMoveAction(
                MoveMode.RELATIVE, 10.0d, 4.0d, new CursorMotion(10, Easing.LINEAR)),
            InputFixtures.world());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Turns the player for a relative move whose glide only comes from the profile")
  void turnsThePlayerForAProfileGlide() {
    CursorMotion profileGlide = new CursorMotion(8, Easing.EASE_IN_OUT, CursorPath.NATURAL, false);
    InputPlan plan =
        route(
            new MouseMoveAction(MoveMode.RELATIVE, 10.0d, 4.0d, profileGlide),
            InputFixtures.world());
    Assertions.assertInstanceOf(InputDelivery.TurnPlayer.class, plan.deliveries().get(0));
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
  @DisplayName("Drags with the pressed screen button while the cursor moves")
  void dragsWithThePressedScreenButton() {
    InputPlan plan =
        routeWithPressedButton(
            new MouseMoveAction(MoveMode.RELATIVE, 5.0d, -4.0d), MouseButton.LEFT);
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(15.0d, 16.0d),
            new InputDelivery.ScreenMouseDrag(15.0d, 16.0d, MouseButton.LEFT.code(), 5.0d, -4.0d)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Drags to the given position before releasing the pressed screen button there")
  void dragsBeforeReleasingAtAPosition() {
    InputPlan plan =
        routeWithPressedButton(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.RELEASE, 30.0d, 40.0d, 0),
            MouseButton.LEFT);
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(30.0d, 40.0d),
            new InputDelivery.ScreenMouseDrag(30.0d, 40.0d, MouseButton.LEFT.code(), 20.0d, 20.0d),
            new InputDelivery.ScreenMouseButton(30.0d, 40.0d, MouseButton.LEFT.code(), false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Turns the player when a relative movement arrives in the world")
  void turnsThePlayerOnRelativeMovementInTheWorld() {
    InputPlan plan =
        route(new MouseMoveAction(MoveMode.RELATIVE, 10.0d, 4.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForMouseDelta(10.0d, InputFixtures.SENSITIVITY),
        turn.yawTurnUnits(),
        TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForMouseDelta(4.0d, InputFixtures.SENSITIVITY),
        turn.pitchTurnUnits(),
        TOLERANCE);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("actionsNeedingAPlayer")
  @DisplayName("Refuses an action that needs a player while none is available")
  void refusesAnActionWithoutAPlayer(ClientAction action) {
    InputPlan plan = route(action, InputFixtures.worldWithoutPlayer());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, plan.refusal().code());
  }

  private static Stream<Named<ClientAction>> actionsNeedingAPlayer() {
    return Stream.of(
        Named.of("a relative mouse movement", new MouseMoveAction(MoveMode.RELATIVE, 10.0d, 4.0d)),
        Named.of("a camera look", look(MoveMode.RELATIVE, 30.0d, 0.0d)),
        Named.of("a player movement", new PlayerMoveAction(1, 0, false, false, false, 1)),
        Named.of("a hotbar selection", new HotbarSelectAction(4)));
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
  @DisplayName("A mouse button pressed in the world without hold ticks still gets released")
  void limitsAWorldMousePressWithoutHoldTicks() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.PRESS, null, null, 0),
            InputFixtures.world());
    Assertions.assertEquals(
        List.of(
            new HeldInput(
                HeldInputKey.mouseButton(MouseButton.LEFT),
                InputRouter.DEFAULT_WORLD_MOUSE_HOLD_TICKS,
                new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), false))),
        plan.holds());
  }

  @Test
  @DisplayName("A mouse button pressed on a screen without hold ticks stays pressed")
  void keepsAScreenMousePressWithoutHoldTicks() {
    InputPlan plan =
        route(
            new MouseButtonAction(MouseButton.LEFT, MouseAction.PRESS, null, null, 0),
            InputFixtures.screen());
    Assertions.assertTrue(plan.holds().isEmpty());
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
    InputPlan plan = route(look(MoveMode.RELATIVE, 30.0d, -15.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(30.0d), turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(-15.0d), turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Converts an absolute look into the turn that reaches it")
  void convertsAnAbsoluteLookIntoATurn() {
    InputEnvironment environment = InputFixtures.world(ConnectionMode.SINGLEPLAYER, 30.0d, 10.0d);
    InputPlan plan = route(look(MoveMode.ABSOLUTE, 90.0d, 45.0d), environment);
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(60.0d), turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(35.0d), turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Takes the shorter way around for an absolute yaw")
  void takesTheShorterWayAroundForAnAbsoluteYaw() {
    InputEnvironment environment = InputFixtures.world(ConnectionMode.SINGLEPLAYER, 170.0d, 0.0d);
    InputPlan plan = route(look(MoveMode.ABSOLUTE, -170.0d, 0.0d), environment);
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(20.0d), turn.yawTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Clamps an absolute pitch before turning")
  void clampsAnAbsolutePitchBeforeTurning() {
    InputPlan plan = route(look(MoveMode.ABSOLUTE, 0.0d, 200.0d), InputFixtures.world());
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(CameraTurn.MAXIMUM_PITCH_DEGREES),
        turn.pitchTurnUnits(),
        TOLERANCE);
  }

  @Test
  @DisplayName("Turns towards a point level with the eye")
  void turnsTowardsAPointLevelWithTheEye() {
    InputPlan plan =
        route(
            new CameraLookAction(
                MoveMode.ABSOLUTE, 0.0d, 0.0d, new PositionSnapshot(3.5d, 64.5d, 0.5d), 1),
            InputFixtures.world());
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(CameraTurn.turnUnitsForDegrees(-90.0d), turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(0.0d, turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Reports the eye position and the angles a turn ends at")
  void reportsTheAimOfATurn() {
    InputPlan plan =
        route(
            new CameraLookAction(
                MoveMode.ABSOLUTE, 0.0d, 0.0d, new PositionSnapshot(3.5d, 64.5d, 0.5d), 1),
            InputFixtures.world());
    Assertions.assertEquals(InputFixtures.EYE_POSITION, plan.aim().eye());
    Assertions.assertEquals(-90.0d, plan.aim().yawDegrees(), TOLERANCE);
    Assertions.assertEquals(0.0d, plan.aim().pitchDegrees(), TOLERANCE);
  }

  @Test
  @DisplayName("Turns down towards a point below the player")
  void turnsDownTowardsAPointBelowThePlayer() {
    InputPlan plan =
        route(
            new CameraLookAction(
                MoveMode.ABSOLUTE, 0.0d, 0.0d, new PositionSnapshot(0.5d, 63.5d, 1.5d), 1),
            InputFixtures.world());
    InputDelivery.TurnPlayer turn = turnOf(plan);
    Assertions.assertEquals(0.0d, turn.yawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(45.0d), turn.pitchTurnUnits(), TOLERANCE);
  }

  @Test
  @DisplayName("Plans a turn over several ticks instead of a single delivery")
  void plansATurnOverSeveralTicks() {
    InputPlan plan =
        route(
            new CameraLookAction(MoveMode.RELATIVE, 90.0d, 0.0d, null, 10), InputFixtures.world());

    Assertions.assertTrue(plan.deliveries().isEmpty());
    Assertions.assertEquals(10, plan.turn().ticks());
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(90.0d), plan.turn().totalYawTurnUnits(), TOLERANCE);
    Assertions.assertEquals(0.0d, plan.turn().totalPitchTurnUnits(), TOLERANCE);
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
  @DisplayName("Selects a hotbar slot when a player is available")
  void selectsAHotbarSlot() {
    InputPlan plan = route(new HotbarSelectAction(4), InputFixtures.world());
    Assertions.assertEquals(List.of(new InputDelivery.SelectHotbarSlot(4)), plan.deliveries());
  }

  @Test
  @DisplayName("Releases every binding at once")
  void releasesEveryBinding() {
    InputPlan plan = route(ReleaseAllAction.INSTANCE, InputFixtures.menu());
    Assertions.assertEquals(List.of(new InputDelivery.ReleaseAllBindings()), plan.deliveries());
  }

  @Test
  @DisplayName("Refuses a GUI action while no screen is open")
  void refusesAGuiActionWithoutAnOpenScreen() {
    InputPlan plan = routeGui(new GuiCloseAction(0), GuiFixtures.closed());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Closes an open screen with escape")
  void closesAnOpenScreenWithEscape() {
    InputPlan plan = routeGui(new GuiCloseAction(0), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenKey(ESCAPE, 0, 0, true),
            new InputDelivery.ScreenKey(ESCAPE, 0, 0, false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Refuses to close a screen that ignores escape")
  void refusesToCloseAScreenThatIgnoresEscape() {
    InputPlan plan = routeGui(new GuiCloseAction(0), GuiFixtures.unclosableScreen());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Clicks a widget at the center of its bounds")
  void clicksAWidgetAtItsCenter() {
    InputPlan plan = routeGui(click(DONE_BUTTON, List.of()), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(BUTTON_CENTER_X, BUTTON_CENTER_Y),
            new InputDelivery.ScreenMouseButton(
                BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), true),
            new InputDelivery.ScreenMouseButton(
                BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), false)),
        plan.deliveries());
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, plan.target().id());
    Assertions.assertEquals(
        new CursorSnapshot(BUTTON_CENTER_X, BUTTON_CENTER_Y, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Glides to a widget and clicks it only on arrival")
  void glidesToAWidgetBeforeClicking() {
    CursorMotion motion = new CursorMotion(8, Easing.EASE_IN_OUT);
    InputPlan plan =
        routeGui(
            new GuiClickAction(
                DONE_BUTTON,
                MouseButton.LEFT,
                List.of(),
                0,
                GuiAction.ANY_SCREEN,
                GuiClickAction.NO_EXPECTED_SCREEN,
                motion),
            GuiFixtures.screen());

    Assertions.assertEquals(List.of(), plan.deliveries());
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, plan.target().id());
    Assertions.assertEquals(
        new CursorGlide(
            new CursorSnapshot(BUTTON_CENTER_X, BUTTON_CENTER_Y, CoordinateSpace.GUI),
            motion,
            List.of(
                new InputDelivery.ScreenMouseButton(
                    BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), true),
                new InputDelivery.ScreenMouseButton(
                    BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), false))),
        plan.glide());
  }

  @Test
  @DisplayName("Drags from a widget to a position and releases there")
  void dragsFromAWidgetToAPosition() {
    InputPlan plan =
        routeGui(
            new GuiDragAction(
                DONE_BUTTON,
                new WidgetTarget.ByPosition(10.0d, 12.0d),
                MouseButton.LEFT,
                0,
                GuiAction.ANY_SCREEN,
                CursorMotion.JUMP),
            GuiFixtures.screen());

    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(BUTTON_CENTER_X, BUTTON_CENTER_Y),
            new InputDelivery.ScreenMouseButton(
                BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), true),
            new InputDelivery.ScreenMouseMove(10.0d, 12.0d),
            new InputDelivery.ScreenMouseDrag(
                10.0d,
                12.0d,
                MouseButton.LEFT.code(),
                10.0d - BUTTON_CENTER_X,
                12.0d - BUTTON_CENTER_Y),
            new InputDelivery.ScreenMouseButton(10.0d, 12.0d, MouseButton.LEFT.code(), false)),
        plan.deliveries());
    Assertions.assertEquals(new CursorSnapshot(10.0d, 12.0d, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Presses at once and glides to the release when the drag has a duration")
  void glidesADragToItsRelease() {
    CursorMotion motion = new CursorMotion(6, Easing.LINEAR);
    InputPlan plan =
        routeGui(
            new GuiDragAction(
                DONE_BUTTON,
                new WidgetTarget.ByPosition(10.0d, 12.0d),
                MouseButton.LEFT,
                0,
                GuiAction.ANY_SCREEN,
                motion),
            GuiFixtures.screen());

    Assertions.assertEquals(
        new InputDelivery.ScreenMouseButton(
            BUTTON_CENTER_X, BUTTON_CENTER_Y, MouseButton.LEFT.code(), true),
        plan.deliveries().get(1));
    Assertions.assertEquals(
        new CursorGlide(
            new CursorSnapshot(10.0d, 12.0d, CoordinateSpace.GUI),
            motion,
            List.of(
                new InputDelivery.ScreenMouseButton(10.0d, 12.0d, MouseButton.LEFT.code(), false))),
        plan.glide());
  }

  @Test
  @DisplayName("Holds the modifier keys down around a widget click")
  void holdsTheModifiersAroundAWidgetClick() {
    InputPlan plan = routeGui(click(DONE_BUTTON, List.of(KeyModifier.SHIFT)), GuiFixtures.screen());
    Assertions.assertEquals(
        new InputDelivery.ScreenKey(LEFT_SHIFT, 0, KeyModifier.SHIFT.glfwModifierBit(), true),
        plan.deliveries().get(1));
    Assertions.assertEquals(
        new InputDelivery.ScreenKey(LEFT_SHIFT, 0, KeyModifier.SHIFT.glfwModifierBit(), false),
        plan.deliveries().get(4));
  }

  @Test
  @DisplayName("Refuses a click on a disabled widget")
  void refusesAClickOnADisabledWidget() {
    InputPlan plan =
        routeGui(
            click(new WidgetTarget.ById(GuiFixtures.DISABLED_BUTTON_ID), List.of()),
            GuiFixtures.screen());
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, plan.refusal().code());
  }

  @Test
  @DisplayName("Sends a container slot click through the menu instead of the screen")
  void clicksAContainerSlotThroughTheMenu() {
    InputPlan plan = routeGui(click(FILLED_SLOT, List.of()), GuiFixtures.container());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ContainerSlotClick(
                GuiFixtures.FILLED_SLOT, MouseButton.LEFT.code(), false)),
        plan.deliveries());
    Assertions.assertEquals(
        new CursorSnapshot(
            GuiFixtures.FILLED_SLOT_BOUNDS.centerX(),
            GuiFixtures.FILLED_SLOT_BOUNDS.centerY(),
            CoordinateSpace.GUI),
        plan.cursor());
  }

  @Test
  @DisplayName("Turns a shift click on a container slot into a quick move")
  void quickMovesAContainerSlotOnShiftClick() {
    InputPlan plan =
        routeGui(click(FILLED_SLOT, List.of(KeyModifier.SHIFT)), GuiFixtures.container());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ContainerSlotClick(
                GuiFixtures.FILLED_SLOT, MouseButton.LEFT.code(), true)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Refuses a container slot click with a modifier other than shift")
  void refusesAnUnsupportedModifierOnASlotClick() {
    InputPlan plan =
        routeGui(click(FILLED_SLOT, List.of(KeyModifier.CONTROL)), GuiFixtures.container());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Hovers a widget by moving the cursor onto it")
  void hoversAWidgetByMovingTheCursor() {
    InputPlan plan =
        routeGui(new GuiHoverAction(DONE_BUTTON, 0, GuiAction.ANY_SCREEN), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(new InputDelivery.ScreenMouseMove(BUTTON_CENTER_X, BUTTON_CENTER_Y)),
        plan.deliveries());
    Assertions.assertEquals(GuiFixtures.BUTTON_ID, plan.target().id());
  }

  @Test
  @DisplayName("Hovers a container slot by moving the cursor to its center")
  void hoversAContainerSlot() {
    InputPlan plan =
        routeGui(new GuiHoverAction(FILLED_SLOT, 0, GuiAction.ANY_SCREEN), GuiFixtures.container());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(
                GuiFixtures.FILLED_SLOT_BOUNDS.centerX(),
                GuiFixtures.FILLED_SLOT_BOUNDS.centerY())),
        plan.deliveries());
    Assertions.assertEquals(GuiFixtures.FILLED_SLOT, plan.target().slotIndex());
  }

  @Test
  @DisplayName("Refuses to hover an inactive container slot")
  void refusesToHoverAnInactiveContainerSlot() {
    InputPlan plan =
        routeGui(
            new GuiHoverAction(
                new WidgetTarget.BySlot(GuiFixtures.INACTIVE_SLOT), 0, GuiAction.ANY_SCREEN),
            GuiFixtures.container());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }

  @Test
  @DisplayName("Types into the focused edit box when no target is given")
  void typesIntoTheFocusedEditBox() {
    InputPlan plan = routeGui(typeAction(null, "hi", false, false), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenCharacter('h', 0), new InputDelivery.ScreenCharacter('i', 0)),
        plan.deliveries());
    Assertions.assertEquals(GuiFixtures.FOCUSED_EDIT_BOX_ID, plan.target().id());
  }

  @Test
  @DisplayName("Clears an edit box with end and one backspace per character")
  void clearsAnEditBoxBeforeTyping() {
    WidgetTarget target = new WidgetTarget.ById(GuiFixtures.FOCUSED_EDIT_BOX_ID);
    InputPlan plan = routeGui(typeAction(target, "", true, false), GuiFixtures.screen());
    List<InputDelivery> expected = new ArrayList<>();
    expected.add(new InputDelivery.ScreenKey(END, 0, 0, true));
    expected.add(new InputDelivery.ScreenKey(END, 0, 0, false));
    for (int i = 0; i < GuiFixtures.FOCUSED_EDIT_BOX_VALUE.length(); i++) {
      expected.add(new InputDelivery.ScreenKey(BACKSPACE, 0, 0, true));
      expected.add(new InputDelivery.ScreenKey(BACKSPACE, 0, 0, false));
    }
    Assertions.assertEquals(expected, plan.deliveries());
  }

  @Test
  @DisplayName("Clicks an edit box that is not focused before typing into it")
  void clicksAnUnfocusedEditBoxBeforeTyping() {
    WidgetTarget target = new WidgetTarget.ById(GuiFixtures.EDIT_BOX_ID);
    double x = GuiFixtures.EDIT_BOX_BOUNDS.centerX();
    double y = GuiFixtures.EDIT_BOX_BOUNDS.centerY();
    InputPlan plan = routeGui(typeAction(target, "a", false, false), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenMouseMove(x, y),
            new InputDelivery.ScreenMouseButton(x, y, MouseButton.LEFT.code(), true),
            new InputDelivery.ScreenMouseButton(x, y, MouseButton.LEFT.code(), false),
            new InputDelivery.ScreenCharacter('a', 0)),
        plan.deliveries());
    Assertions.assertEquals(new CursorSnapshot(x, y, CoordinateSpace.GUI), plan.cursor());
  }

  @Test
  @DisplayName("Presses enter after the text when the action asks to submit")
  void submitsWithEnterAfterTyping() {
    InputPlan plan = routeGui(typeAction(null, "a", false, true), GuiFixtures.screen());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.ScreenCharacter('a', 0),
            new InputDelivery.ScreenKey(ENTER, 0, 0, true),
            new InputDelivery.ScreenKey(ENTER, 0, 0, false)),
        plan.deliveries());
  }

  @Test
  @DisplayName("Refuses to type into a widget that is not a text field")
  void refusesToTypeIntoANonTextWidget() {
    InputPlan plan = routeGui(typeAction(DONE_BUTTON, "a", false, false), GuiFixtures.screen());
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, plan.refusal().code());
  }
}
