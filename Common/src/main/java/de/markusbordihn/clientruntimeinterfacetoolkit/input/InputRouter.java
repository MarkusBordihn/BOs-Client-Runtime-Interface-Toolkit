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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.HeldInputKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputPlan;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import java.util.ArrayList;
import java.util.List;

public final class InputRouter {

  private static final int NO_SCAN_CODE = 0;
  private static final int NO_MODIFIERS = 0;
  private static final int ESCAPE_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_ESCAPE);
  private static final int FULLSCREEN_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_FULLSCREEN);
  private static final int DEBUG_KEY_CODE = KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG);
  private static final int DEBUG_QUICK_ACTION_KEY_CODE =
      KeyNames.glfwCodeOf(KeyNames.KEY_DEBUG_QUICK_ACTION);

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
    if (action instanceof PlayerMoveAction playerMove) {
      return routePlayerMove(playerMove, context);
    }
    if (action instanceof HotbarSelectAction hotbarSelect) {
      return routeHotbarSelect(hotbarSelect, context);
    }
    if (action instanceof ReleaseAllAction) {
      return InputPlan.of(new InputDelivery.ReleaseAllBindings());
    }

    return InputPlan.refusedWith(ApiError.unknownCommand(action.command()));
  }

  private static InputPlan routeKeyInput(KeyInputAction action, InputContext context) {
    if (action.keyCode() == KeyNames.UNKNOWN_GLFW_KEY_CODE) {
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

    return boundKeyPlan(action);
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
    action
        .text()
        .codePoints()
        .forEach(
            codePoint ->
                deliveries.add(new InputDelivery.ScreenCharacter(codePoint, NO_MODIFIERS)));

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

      return cursorMovePlan(action.x(), action.y(), environment);
    }
    if (environment.screenOpen()) {
      return cursorMovePlan(
          context.cursor().x() + action.x(), context.cursor().y() + action.y(), environment);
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

  private static InputPlan cursorMovePlan(double x, double y, InputEnvironment environment) {
    double clampedX = clampedToGui(x, environment.guiWidth());
    double clampedY = clampedToGui(y, environment.guiHeight());

    return InputPlan.of(new InputDelivery.ScreenMouseMove(clampedX, clampedY))
        .withCursor(new CursorSnapshot(clampedX, clampedY, CoordinateSpace.GUI));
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
      deliveries.add(new InputDelivery.ScreenMouseMove(x, y));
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
    if (action.mouseAction() == MouseAction.PRESS && action.holdTicks() > 0) {
      return plan.withHolds(
          List.of(
              new HeldInput(
                  HeldInputKey.mouseButton(action.button()), action.holdTicks(), release)));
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
    double yawDelta = action.yawDegrees();
    double pitchDelta = action.pitchDegrees();
    if (action.mode() == MoveMode.ABSOLUTE) {
      yawDelta = CameraTurn.normalizedDegrees(action.yawDegrees() - environment.playerYawDegrees());
      pitchDelta =
          CameraTurn.clampedPitchDegrees(action.pitchDegrees()) - environment.playerPitchDegrees();
    }

    return InputPlan.of(
        new InputDelivery.TurnPlayer(
            CameraTurn.turnUnitsForDegrees(yawDelta), CameraTurn.turnUnitsForDegrees(pitchDelta)));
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
}
