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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiDragAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetMatch;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraAim;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CameraTurnSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorGlide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.WidgetResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class InputRouter {

  public static final int DEFAULT_WORLD_MOUSE_HOLD_TICKS = 100;

  private static final int NO_SCAN_CODE = 0;
  private static final int NO_MODIFIERS = 0;
  private static final int ESCAPE_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_ESCAPE);
  private static final int ENTER_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_ENTER);
  private static final int END_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_END);
  private static final int BACKSPACE_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_BACKSPACE);
  private static final int FULLSCREEN_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_FULLSCREEN);
  private static final int DEBUG_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG);
  private static final int DEBUG_QUICK_ACTION_KEY_CODE =
      KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION);
  private static final Set<KeyModifier> SLOT_MODIFIERS = Set.of(KeyModifier.SHIFT);
  private static final Set<Integer> KEYBOARD_HANDLER_KEY_CODES =
      Set.of(
          KeyNames.glfwCodeOf(KeyNames.KEY_HIDE_GUI),
          KeyNames.glfwCodeOf(KeyNames.KEY_SCREENSHOT),
          DEBUG_KEY_CODE);
  private static final Set<String> KEYBOARD_HANDLER_BINDINGS =
      Set.of("key.screenshot", "key.fullscreen");

  private InputRouter() {}

  public static InputPlan route(ClientAction action, InputContext context) {
    if (action instanceof KeyInputAction keyInput) {
      return routeKeyInput(keyInput, context);
    }

    if (action instanceof TextInputAction textInput) {
      return routeTextInput(textInput, context);
    }

    if (action instanceof MouseMoveAction mouseMove) {
      return routeMouseMove(mouseMove, context);
    }

    if (action instanceof MouseButtonAction mouseButton) {
      return routeMouseButton(mouseButton, context);
    }

    if (action instanceof MouseScrollAction mouseScroll) {
      return routeMouseScroll(mouseScroll, context);
    }

    if (action instanceof CameraLookAction cameraLook) {
      return routeCameraLook(cameraLook, context);
    }

    if (action instanceof CameraTrackAction cameraTrack) {
      return routeCameraTrack(cameraTrack, context);
    }

    if (action instanceof PlayerMoveAction playerMove) {
      return routePlayerMove(playerMove, context);
    }

    if (action instanceof PlayerWalkAction) {
      return routePlayerWalk(context);
    }

    if (action instanceof HotbarSelectAction hotbarSelect) {
      return routeHotbarSelect(hotbarSelect, context);
    }

    if (action instanceof ReleaseAllAction) {
      return InputPlan.of(new InputDelivery.ReleaseAllBindings());
    }

    if (action instanceof GuiAction guiAction) {
      return routeGuiAction(guiAction, context);
    }

    return InputPlan.refusedWith(ApiError.unknownCommand(action.command()));
  }

  private static InputPlan routeKeyInput(KeyInputAction action, InputContext context) {
    if (action.keyCode() == KeyNames.UNKNOWN_GLFW_KEY_CODE) {
      if (action.keySource() == KeySource.BINDING) {
        return InputPlan.refusedWith(
            ApiError.invalidParams("Unknown or unbound key binding: " + action.keyName()));
      }

      return InputPlan.refusedWith(ApiError.invalidParams("Unknown key name: " + action.keyName()));
    }

    if (action.keyCode() == FULLSCREEN_KEY_CODE) {
      return InputPlan.refusedWith(
          ApiError.policyDenied(
              "Toggling fullscreen recreates the window and is not available as synthetic input."));
    }
    if (action.keyCode() == DEBUG_QUICK_ACTION_KEY_CODE
        && context.holds(HeldInputKey.boundKey(DEBUG_KEY_CODE))) {
      return InputPlan.refusedWith(
          ApiError.policyDenied("F4 while F3 is held would close the game and is denied."));
    }
    if (context.environment().screenOpen()) {
      return screenKeyPlan(action);
    }

    if (readByKeyboardHandlerOnly(action)) {
      return InputPlan.refusedWith(
          ApiError.policyDenied(
              "Key "
                  + action.keyName()
                  + " is read by the game's keyboard handler only and has no effect as synthetic"
                  + " input. Use render.profile hud or capture.screenshot instead."));
    }

    return boundKeyPlan(action);
  }

  private static boolean readByKeyboardHandlerOnly(KeyInputAction action) {
    if (action.keySource() == KeySource.BINDING) {
      return KEYBOARD_HANDLER_BINDINGS.contains(action.keyName());
    }

    return KEYBOARD_HANDLER_KEY_CODES.contains(action.keyCode());
  }

  private static InputPlan screenKeyPlan(KeyInputAction action) {
    int keyCode = action.keyCode();
    int modifiers = action.glfwModifiers();
    InputDelivery press = new InputDelivery.ScreenKey(keyCode, NO_SCAN_CODE, modifiers, true);
    InputDelivery release = new InputDelivery.ScreenKey(keyCode, NO_SCAN_CODE, modifiers, false);
    List<InputDelivery> deliveries = new ArrayList<>();
    switch (action.keyAction()) {
      case PRESS -> deliveries.add(press);
      case RELEASE -> deliveries.add(release);
      case TAP -> {
        deliveries.add(press);
        deliveries.add(release);
      }
    }
    InputPlan plan = InputPlan.of(deliveries);
    if (action.keyAction() == KeyAction.PRESS && action.holdTicks() > 0) {
      return plan.withHolds(
          List.of(new HeldInput(HeldInputKey.screenKey(keyCode), action.holdTicks(), release)));
    }

    return plan;
  }

  private static InputPlan boundKeyPlan(KeyInputAction action) {
    KeyAction keyAction = action.keyAction();
    if (action.keyCode() == ESCAPE_KEY_CODE) {
      if (keyAction == KeyAction.RELEASE) {
        return InputPlan.EMPTY;
      }

      return InputPlan.of(new InputDelivery.PauseGame());
    }

    boolean holding = keyAction == KeyAction.PRESS && action.holdTicks() > 0;
    List<InputDelivery> deliveries = new ArrayList<>();
    List<HeldInput> holds = new ArrayList<>();
    if (keyAction != KeyAction.RELEASE) {
      for (KeyModifier modifier : action.modifiers()) {
        int modifierKeyCode = KeyNames.glfwCodeOf(modifier);
        deliveries.add(new InputDelivery.BoundKey(modifierKeyCode, true));
        if (holding) {
          holds.add(heldBoundKey(modifierKeyCode, action.holdTicks()));
        }
      }
    }
    if (keyAction == KeyAction.RELEASE) {
      deliveries.add(new InputDelivery.BoundKey(action.keyCode(), false));
    } else {
      deliveries.add(new InputDelivery.BoundKey(action.keyCode(), true));
      deliveries.add(new InputDelivery.BoundKeyClick(action.keyCode()));
      if (holding) {
        holds.add(heldBoundKey(action.keyCode(), action.holdTicks()));
      }
      if (keyAction == KeyAction.TAP) {
        deliveries.add(new InputDelivery.BoundKey(action.keyCode(), false));
      }
    }
    if (keyAction != KeyAction.PRESS) {
      for (KeyModifier modifier : action.modifiers()) {
        deliveries.add(new InputDelivery.BoundKey(KeyNames.glfwCodeOf(modifier), false));
      }
    }

    return InputPlan.of(deliveries).withHolds(holds);
  }

  private static HeldInput heldBoundKey(int keyCode, int holdTicks) {
    return new HeldInput(
        HeldInputKey.boundKey(keyCode), holdTicks, new InputDelivery.BoundKey(keyCode, false));
  }

  private static InputPlan routeTextInput(TextInputAction action, InputContext context) {
    if (!context.environment().screenOpen()) {
      return InputPlan.refusedWith(
          ApiError.policyDenied("Text input needs an open screen to receive the characters."));
    }
    List<InputDelivery> deliveries = new ArrayList<>();
    addTypedText(deliveries, action.text(), action.submit());

    return InputPlan.of(deliveries);
  }

  private static InputPlan routeMouseMove(MouseMoveAction action, InputContext context) {
    InputEnvironment environment = context.environment();
    if (action.mode() == MoveMode.ABSOLUTE) {
      if (!environment.screenOpen()) {
        return InputPlan.refusedWith(
            ApiError.invalidParams(
                "Absolute mouse movement needs an open screen, use relative movement to look"
                    + " around."));
      }

      return cursorMovePlan(action.x(), action.y(), action.motion(), context);
    }

    if (environment.screenOpen()) {
      return cursorMovePlan(
          context.cursor().x() + action.x(),
          context.cursor().y() + action.y(),
          action.motion(),
          context);
    }
    if (action.motion().glides() && action.motion().durationRequested()) {
      return InputPlan.refusedWith(
          ApiError.invalidParams(
              "A gliding mouse movement needs an open screen, use camera.look with ticks to turn"
                  + " smoothly."));
    }
    if (!environment.playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    double sensitivity = environment.mouseSensitivity();

    return InputPlan.of(
        new InputDelivery.TurnPlayer(
            CameraTurn.turnUnitsForMouseDelta(action.x(), sensitivity),
            CameraTurn.turnUnitsForMouseDelta(action.y(), sensitivity)));
  }

  private static InputPlan cursorMovePlan(
      double x, double y, CursorMotion motion, InputContext context) {
    InputEnvironment environment = context.environment();
    double clampedX = clampedToGui(x, environment.guiWidth());
    double clampedY = clampedToGui(y, environment.guiHeight());
    CursorSnapshot cursor = new CursorSnapshot(clampedX, clampedY, CoordinateSpace.GUI);
    if (motion.glides()) {
      return InputPlan.EMPTY.withGlide(new CursorGlide(cursor, motion, List.of()));
    }

    List<InputDelivery> deliveries = new ArrayList<>();
    addScreenCursorMove(deliveries, clampedX, clampedY, context);

    return InputPlan.of(deliveries).withCursor(cursor);
  }

  // Mirrors MouseHandler.onMove: mouseMoved first, then mouseDragged for the last pressed button.
  private static void addScreenCursorMove(
      List<InputDelivery> deliveries, double x, double y, InputContext context) {
    deliveries.add(new InputDelivery.ScreenMouseMove(x, y));
    if (context.dragsOnScreen()) {
      deliveries.add(
          new InputDelivery.ScreenMouseDrag(
              x,
              y,
              context.pressedScreenButton(),
              x - context.cursor().x(),
              y - context.cursor().y()));
    }
  }

  private static double clampedToGui(double value, int guiSize) {
    if (guiSize <= 0) {
      return Math.max(0.0d, value);
    }

    return Math.max(0.0d, Math.min(guiSize - 1.0d, value));
  }

  private static InputPlan routeMouseButton(MouseButtonAction action, InputContext context) {
    if (context.environment().screenOpen()) {
      return screenMouseButtonPlan(action, context);
    }

    if (action.hasPosition()) {
      return InputPlan.refusedWith(
          ApiError.invalidParams(
              "Mouse button coordinates need an open screen, the world uses the crosshair."));
    }

    return boundMouseButtonPlan(action);
  }

  private static InputPlan screenMouseButtonPlan(MouseButtonAction action, InputContext context) {
    InputEnvironment environment = context.environment();
    double x = context.cursor().x();
    double y = context.cursor().y();
    List<InputDelivery> deliveries = new ArrayList<>();
    CursorSnapshot cursor = null;
    if (action.hasPosition()) {
      x = clampedToGui(action.x(), environment.guiWidth());
      y = clampedToGui(action.y(), environment.guiHeight());
      addScreenCursorMove(deliveries, x, y, context);
      cursor = new CursorSnapshot(x, y, CoordinateSpace.GUI);
    }
    int button = action.button().code();
    InputDelivery press = new InputDelivery.ScreenMouseButton(x, y, button, true);
    InputDelivery release = new InputDelivery.ScreenMouseButton(x, y, button, false);
    switch (action.mouseAction()) {
      case PRESS -> deliveries.add(press);
      case RELEASE -> deliveries.add(release);
      case CLICK -> {
        deliveries.add(press);
        deliveries.add(release);
      }
    }
    InputPlan plan = InputPlan.of(deliveries);
    if (action.mouseAction() == MouseAction.PRESS && action.holdTicks() > 0) {
      plan =
          plan.withHolds(
              List.of(
                  new HeldInput(
                      HeldInputKey.mouseButton(action.button()), action.holdTicks(), release)));
    }
    if (cursor != null) {
      plan = plan.withCursor(cursor);
    }

    return plan;
  }

  private static InputPlan boundMouseButtonPlan(MouseButtonAction action) {
    int button = action.button().code();
    InputDelivery release = new InputDelivery.BoundMouseButton(button, false);
    List<InputDelivery> deliveries = new ArrayList<>();
    switch (action.mouseAction()) {
      case PRESS -> {
        deliveries.add(new InputDelivery.BoundMouseButton(button, true));
        deliveries.add(new InputDelivery.BoundMouseButtonClick(button));
      }
      case RELEASE -> deliveries.add(release);
      case CLICK -> {
        deliveries.add(new InputDelivery.BoundMouseButton(button, true));
        deliveries.add(new InputDelivery.BoundMouseButtonClick(button));
        deliveries.add(release);
      }
    }
    InputPlan plan = InputPlan.of(deliveries);
    if (action.mouseAction() == MouseAction.PRESS) {
      int holdTicks = action.holdTicks() > 0 ? action.holdTicks() : DEFAULT_WORLD_MOUSE_HOLD_TICKS;
      return plan.withHolds(
          List.of(new HeldInput(HeldInputKey.mouseButton(action.button()), holdTicks, release)));
    }

    return plan;
  }

  private static InputPlan routeMouseScroll(MouseScrollAction action, InputContext context) {
    if (context.environment().screenOpen()) {
      return InputPlan.of(
          new InputDelivery.ScreenMouseScroll(
              context.cursor().x(), context.cursor().y(), action.delta()));
    }
    if (!context.environment().playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    return InputPlan.of(new InputDelivery.SwapHotbarPaint(action.delta()));
  }

  private static InputPlan routeCameraLook(CameraLookAction action, InputContext context) {
    InputEnvironment environment = context.environment();
    if (!environment.playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    if (action.looksAtPoint()) {
      PositionSnapshot eyePosition = environment.playerEyePosition();
      return turnTowards(
          CameraTurn.yawDegreesTowards(eyePosition, action.lookAt()),
          CameraTurn.pitchDegreesTowards(eyePosition, action.lookAt()),
          environment,
          action);
    }
    if (action.mode() == MoveMode.ABSOLUTE) {
      return turnTowards(action.yawDegrees(), action.pitchDegrees(), environment, action);
    }

    return turnBy(action.yawDegrees(), action.pitchDegrees(), environment, action);
  }

  private static InputPlan turnTowards(
      double yawDegrees,
      double pitchDegrees,
      InputEnvironment environment,
      CameraLookAction action) {
    return turnBy(
        CameraTurn.normalizedDegrees(yawDegrees - environment.playerYawDegrees()),
        CameraTurn.clampedPitchDegrees(pitchDegrees) - environment.playerPitchDegrees(),
        environment,
        action);
  }

  private static InputPlan turnBy(
      double yawDelta, double pitchDelta, InputEnvironment environment, CameraLookAction action) {
    CameraAim aim =
        new CameraAim(
            environment.playerEyePosition(),
            environment.playerYawDegrees() + yawDelta,
            CameraTurn.clampedPitchDegrees(environment.playerPitchDegrees() + pitchDelta));
    double yawTurnUnits = CameraTurn.turnUnitsForDegrees(yawDelta);
    double pitchTurnUnits = CameraTurn.turnUnitsForDegrees(pitchDelta);
    if (action.ticks() <= 1) {
      return InputPlan.of(new InputDelivery.TurnPlayer(yawTurnUnits, pitchTurnUnits)).withAim(aim);
    }

    return InputPlan.EMPTY
        .withTurn(
            new CameraTurnSchedule(
                action.ticks(),
                yawTurnUnits,
                pitchTurnUnits,
                environment.playerPitchDegrees(),
                action.easing(),
                action.path()))
        .withAim(aim);
  }

  private static InputPlan routeCameraTrack(CameraTrackAction action, InputContext context) {
    if (!action.stop() && !context.environment().playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    return InputPlan.EMPTY;
  }

  private static InputPlan routePlayerWalk(InputContext context) {
    if (!context.environment().playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }
    if (context.environment().screenOpen()) {
      return InputPlan.refusedWith(
          ApiError.policyDenied("The player cannot walk while a screen is open."));
    }

    return InputPlan.EMPTY;
  }

  private static InputPlan routePlayerMove(PlayerMoveAction action, InputContext context) {
    if (!context.environment().playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    List<InputDelivery> deliveries = new ArrayList<>();
    List<HeldInput> holds = new ArrayList<>();
    addPlayerControl(
        deliveries, holds, PlayerControl.FORWARD, action.forward() > 0, action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.BACK, action.forward() < 0, action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.RIGHT, action.strafe() > 0, action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.LEFT, action.strafe() < 0, action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.JUMP, action.jump(), action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.SNEAK, action.sneak(), action.ticks());
    addPlayerControl(deliveries, holds, PlayerControl.SPRINT, action.sprint(), action.ticks());

    return InputPlan.of(deliveries).withHolds(holds);
  }

  private static void addPlayerControl(
      List<InputDelivery> deliveries,
      List<HeldInput> holds,
      PlayerControl control,
      boolean pressed,
      int ticks) {
    deliveries.add(new InputDelivery.PlayerControlState(control, pressed));
    if (pressed && ticks > 0) {
      holds.add(
          new HeldInput(
              HeldInputKey.playerControl(control),
              ticks,
              new InputDelivery.PlayerControlState(control, false)));
    }
  }

  private static InputPlan routeHotbarSelect(HotbarSelectAction action, InputContext context) {
    if (!context.environment().playerAvailable()) {
      return InputPlan.refusedWith(ApiError.playerUnavailable());
    }

    return InputPlan.of(new InputDelivery.SelectHotbarSlot(action.slot()));
  }

  private static InputPlan routeGuiAction(GuiAction action, InputContext context) {
    GuiSnapshot gui = context.gui();
    if (gui == null || !gui.open()) {
      return InputPlan.refusedWith(
          ApiError.policyDenied("A GUI action needs an open screen to act on."));
    }
    if (action instanceof GuiClickAction guiClick) {
      return routeGuiClick(guiClick, gui, context.environment());
    }

    if (action instanceof GuiHoverAction guiHover) {
      return routeGuiHover(guiHover, gui, context);
    }

    if (action instanceof GuiDragAction guiDrag) {
      return routeGuiDrag(guiDrag, gui, context.environment());
    }

    if (action instanceof GuiTypeAction guiType) {
      return routeGuiType(guiType, gui, context.environment());
    }

    if (!gui.closeOnEscape()) {
      return InputPlan.refusedWith(
          ApiError.policyDenied("The open screen does not close on escape."));
    }

    return InputPlan.of(screenKey(ESCAPE_KEY_CODE, true), screenKey(ESCAPE_KEY_CODE, false));
  }

  private static InputPlan routeGuiClick(
      GuiClickAction action, GuiSnapshot gui, InputEnvironment environment) {
    WidgetMatch match = WidgetResolver.resolve(gui, action.target(), true);
    if (match.isRefused()) {
      return InputPlan.refusedWith(match.refusal());
    }

    GuiTarget target = match.target();
    if (target.isSlot()) {
      return routeSlotClick(action, target, environment);
    }

    CursorSnapshot cursor = targetCenter(target, environment);
    double x = cursor.x();
    double y = cursor.y();
    int modifiers = action.glfwModifiers();
    List<InputDelivery> clickDeliveries = new ArrayList<>();
    for (KeyModifier modifier : action.modifiers()) {
      clickDeliveries.add(
          new InputDelivery.ScreenKey(
              KeyNames.glfwCodeOf(modifier), NO_SCAN_CODE, modifiers, true));
    }
    clickDeliveries.add(new InputDelivery.ScreenMouseButton(x, y, action.button().code(), true));
    clickDeliveries.add(new InputDelivery.ScreenMouseButton(x, y, action.button().code(), false));
    for (KeyModifier modifier : action.modifiers()) {
      clickDeliveries.add(
          new InputDelivery.ScreenKey(
              KeyNames.glfwCodeOf(modifier), NO_SCAN_CODE, modifiers, false));
    }
    if (action.motion().glides()) {
      return InputPlan.EMPTY
          .withGlide(new CursorGlide(cursor, action.motion(), clickDeliveries))
          .withTarget(target);
    }

    List<InputDelivery> deliveries = new ArrayList<>();
    deliveries.add(new InputDelivery.ScreenMouseMove(x, y));
    deliveries.addAll(clickDeliveries);

    return InputPlan.of(deliveries).withCursor(cursor).withTarget(target);
  }

  private static InputPlan routeSlotClick(
      GuiClickAction action, GuiTarget target, InputEnvironment environment) {
    if (!SLOT_MODIFIERS.containsAll(action.modifiers())) {
      return InputPlan.refusedWith(
          ApiError.invalidParams("A container slot click only accepts the shift modifier."));
    }

    InputDelivery slotClick =
        new InputDelivery.ContainerSlotClick(
            target.slotIndex(),
            action.button().code(),
            action.modifiers().contains(KeyModifier.SHIFT));
    CursorSnapshot slotCenter = targetCenter(target, environment);
    if (action.motion().glides()) {
      return InputPlan.EMPTY
          .withGlide(new CursorGlide(slotCenter, action.motion(), List.of(slotClick)))
          .withTarget(target);
    }

    return InputPlan.of(slotClick).withCursor(slotCenter).withTarget(target);
  }

  private static CursorSnapshot targetCenter(GuiTarget target, InputEnvironment environment) {
    return new CursorSnapshot(
        clampedToGui(target.bounds().centerX(), environment.guiWidth()),
        clampedToGui(target.bounds().centerY(), environment.guiHeight()),
        CoordinateSpace.GUI);
  }

  private static InputPlan routeGuiHover(
      GuiHoverAction action, GuiSnapshot gui, InputContext context) {
    WidgetMatch match = WidgetResolver.resolve(gui, action.target(), false);
    if (match.isRefused()) {
      return InputPlan.refusedWith(match.refusal());
    }

    GuiTarget target = match.target();
    if (target.isSlot() && !target.enabled()) {
      return InputPlan.refusedWith(
          ApiError.invalidParams("An inactive container slot is not drawn and cannot be hovered."));
    }

    return cursorMovePlan(
            target.bounds().centerX(), target.bounds().centerY(), action.motion(), context)
        .withTarget(target);
  }

  // Screen events over slots too: AbstractContainerScreen.mouseDragged spreads the carried stack.
  private static InputPlan routeGuiDrag(
      GuiDragAction action, GuiSnapshot gui, InputEnvironment environment) {
    WidgetMatch fromMatch = WidgetResolver.resolve(gui, action.from(), true);
    if (fromMatch.isRefused()) {
      return InputPlan.refusedWith(fromMatch.refusal());
    }
    WidgetMatch toMatch = WidgetResolver.resolve(gui, action.to(), false);
    if (toMatch.isRefused()) {
      return InputPlan.refusedWith(toMatch.refusal());
    }

    GuiTarget target = fromMatch.target();
    CursorSnapshot from = targetCenter(target, environment);
    CursorSnapshot to = targetCenter(toMatch.target(), environment);
    int button = action.button().code();
    InputDelivery release = new InputDelivery.ScreenMouseButton(to.x(), to.y(), button, false);
    List<InputDelivery> grab =
        List.of(
            new InputDelivery.ScreenMouseMove(from.x(), from.y()),
            new InputDelivery.ScreenMouseButton(from.x(), from.y(), button, true));
    if (action.motion().glides()) {
      return InputPlan.of(grab)
          .withCursor(from)
          .withGlide(new CursorGlide(to, action.motion(), List.of(release)))
          .withTarget(target);
    }

    List<InputDelivery> deliveries = new ArrayList<>(grab);
    deliveries.add(new InputDelivery.ScreenMouseMove(to.x(), to.y()));
    deliveries.add(
        new InputDelivery.ScreenMouseDrag(
            to.x(), to.y(), button, to.x() - from.x(), to.y() - from.y()));
    deliveries.add(release);

    return InputPlan.of(deliveries).withCursor(to).withTarget(target);
  }

  private static InputPlan routeGuiType(
      GuiTypeAction action, GuiSnapshot gui, InputEnvironment environment) {
    WidgetMatch match =
        action.target() == null
            ? WidgetResolver.resolveFocusedEditBox(gui)
            : WidgetResolver.resolve(gui, action.target(), true);
    if (match.isRefused()) {
      return InputPlan.refusedWith(match.refusal());
    }

    WidgetDescriptor widget = match.widget();
    if (widget == null || widget.role() != WidgetRole.EDIT_BOX) {
      return InputPlan.refusedWith(
          ApiError.invalidParams("The target is not a text field and cannot receive text."));
    }
    GuiTarget target = match.target();
    List<InputDelivery> deliveries = new ArrayList<>();
    CursorSnapshot cursor = null;
    if (!widget.focused()) {
      double x = clampedToGui(target.bounds().centerX(), environment.guiWidth());
      double y = clampedToGui(target.bounds().centerY(), environment.guiHeight());
      deliveries.add(new InputDelivery.ScreenMouseMove(x, y));
      deliveries.add(new InputDelivery.ScreenMouseButton(x, y, MouseButton.LEFT.code(), true));
      deliveries.add(new InputDelivery.ScreenMouseButton(x, y, MouseButton.LEFT.code(), false));
      cursor = new CursorSnapshot(x, y, CoordinateSpace.GUI);
    }
    if (action.clear()) {
      addClearedText(deliveries, widget.value());
    }
    addTypedText(deliveries, action.text(), action.submit());
    InputPlan plan = InputPlan.of(deliveries).withTarget(target);
    if (cursor != null) {
      return plan.withCursor(cursor);
    }

    return plan;
  }

  private static void addClearedText(List<InputDelivery> deliveries, String value) {
    if (value == null || value.isEmpty()) {
      return;
    }

    deliveries.add(screenKey(END_KEY_CODE, true));
    deliveries.add(screenKey(END_KEY_CODE, false));
    int characters = value.codePointCount(0, value.length());
    for (int i = 0; i < characters; i++) {
      deliveries.add(screenKey(BACKSPACE_KEY_CODE, true));
      deliveries.add(screenKey(BACKSPACE_KEY_CODE, false));
    }
  }

  private static void addTypedText(List<InputDelivery> deliveries, String text, boolean submit) {
    text.codePoints()
        .forEach(
            codePoint ->
                deliveries.add(new InputDelivery.ScreenCharacter(codePoint, NO_MODIFIERS)));
    if (submit) {
      deliveries.add(screenKey(ENTER_KEY_CODE, true));
      deliveries.add(screenKey(ENTER_KEY_CODE, false));
    }
  }

  private static InputDelivery screenKey(int keyCode, boolean pressed) {
    return new InputDelivery.ScreenKey(keyCode, NO_SCAN_CODE, NO_MODIFIERS, pressed);
  }
}
