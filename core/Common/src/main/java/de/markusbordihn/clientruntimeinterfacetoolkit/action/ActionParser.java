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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ActionParam;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorDefaults;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ActionParser {

  public static final int MAX_HOLD_TICKS = 600;

  private static final String WIDGET_TARGET_PARAMETERS =
      "id, text, translationKey, role, slot or x and y";
  private static final String EDIT_BOX_TARGET_PARAMETERS =
      "id, translationKey, role, slot or x and y";

  private ActionParser() {}

  public static ClientAction keyInput(JsonObject params) {
    boolean hasKey = !isAbsent(params, ActionParam.KEY);
    boolean hasBinding = !isAbsent(params, ActionParam.BINDING);
    if (hasKey == hasBinding) {
      throw new InvalidParameterException(
          "Exactly one of the parameters "
              + ActionParam.KEY
              + " or "
              + ActionParam.BINDING
              + " is required.");
    }
    KeyAction keyAction = enumParam(params, ActionParam.ACTION, KeyAction.TAP);
    if (hasBinding) {
      return new KeyInputAction(
          requiredString(params, ActionParam.BINDING),
          KeyNames.UNKNOWN_GLFW_KEY_CODE,
          KeySource.BINDING,
          keyAction,
          modifiers(params),
          holdTicks(params, keyAction == KeyAction.PRESS));
    }

    String keyName = requiredString(params, ActionParam.KEY).toLowerCase(Locale.ROOT);
    return new KeyInputAction(
        keyName,
        KeyNames.glfwCodeOf(keyName),
        KeySource.PHYSICAL,
        keyAction,
        modifiers(params),
        holdTicks(params, keyAction == KeyAction.PRESS));
  }

  public static ClientAction textInput(JsonObject params) {
    return new TextInputAction(
        typedText(requiredString(params, ActionParam.TEXT)),
        optionalBoolean(params, ActionParam.SUBMIT));
  }

  public static ClientAction mouseMove(JsonObject params, CursorDefaults cursorDefaults) {
    MoveMode mode = enumParam(params, ActionParam.MODE, MoveMode.ABSOLUTE);
    if (mode == MoveMode.RELATIVE) {
      return new MouseMoveAction(
          mode,
          axis(params, ActionParam.DELTA_X, ActionParam.X),
          axis(params, ActionParam.DELTA_Y, ActionParam.Y),
          cursorMotion(params, cursorDefaults));
    }

    return new MouseMoveAction(
        mode,
        requiredDouble(params, ActionParam.X),
        requiredDouble(params, ActionParam.Y),
        cursorMotion(params, cursorDefaults));
  }

  public static ClientAction mouseButton(JsonObject params) {
    MouseButton button = enumParam(params, ActionParam.BUTTON, MouseButton.LEFT);
    MouseAction mouseAction = enumParam(params, ActionParam.ACTION, MouseAction.CLICK);
    Double x = boxedDouble(params, ActionParam.X);
    Double y = boxedDouble(params, ActionParam.Y);
    if ((x == null) != (y == null)) {
      throw new InvalidParameterException("Parameters x and y must be given together.");
    }

    return new MouseButtonAction(
        button, mouseAction, x, y, holdTicks(params, mouseAction == MouseAction.PRESS));
  }

  public static ClientAction mouseScroll(JsonObject params) {
    return new MouseScrollAction(requiredDouble(params, ActionParam.DELTA));
  }

  public static ClientAction cameraLook(JsonObject params) {
    int ticks = optionalBoundedInt(params, ActionParam.TICKS, 1, 1, CameraLookAction.MAX_TICKS);
    Easing easing = enumParam(params, ActionParam.EASING, CameraLookAction.DEFAULT_EASING);
    TurnPath path = enumParam(params, ActionParam.PATH, TurnPath.STRAIGHT);
    boolean hasBlock = !isAbsent(params, ActionParam.LOOK_AT);
    boolean hasPoint = !isAbsent(params, ActionParam.LOOK_AT_POINT);
    if (!hasBlock && !isAbsent(params, ActionParam.FACE)) {
      throw new InvalidParameterException(
          "Parameter "
              + ActionParam.FACE
              + " is only valid together with "
              + ActionParam.LOOK_AT
              + ".");
    }
    if (!hasBlock && !hasPoint) {
      return new CameraLookAction(
          enumParam(params, ActionParam.MODE, MoveMode.RELATIVE),
          optionalDouble(params, ActionParam.YAW),
          optionalDouble(params, ActionParam.PITCH),
          null,
          ticks,
          easing,
          path);
    }
    if (hasBlock && hasPoint) {
      throw new InvalidParameterException(
          "Parameters "
              + ActionParam.LOOK_AT
              + " and "
              + ActionParam.LOOK_AT_POINT
              + " must not be combined.");
    }
    ActionParam aimParameter = hasBlock ? ActionParam.LOOK_AT : ActionParam.LOOK_AT_POINT;
    if (!isAbsent(params, ActionParam.MODE)
        || !isAbsent(params, ActionParam.YAW)
        || !isAbsent(params, ActionParam.PITCH)) {
      throw new InvalidParameterException(
          "Parameter "
              + aimParameter
              + " must not be combined with "
              + ActionParam.MODE
              + ", "
              + ActionParam.YAW
              + " or "
              + ActionParam.PITCH
              + ".");
    }
    return new CameraLookAction(
        MoveMode.ABSOLUTE, 0.0d, 0.0d, aimPointOf(params, hasPoint), ticks, easing, path);
  }

  public static ClientAction cameraTrack(JsonObject params) {
    if (optionalBoolean(params, ActionParam.STOP)) {
      return CameraTrackAction.stopping();
    }

    boolean hasBlock = !isAbsent(params, ActionParam.LOOK_AT);
    boolean hasPoint = !isAbsent(params, ActionParam.LOOK_AT_POINT);
    boolean hasEntity = !isAbsent(params, ActionParam.ENTITY);
    if ((hasBlock ? 1 : 0) + (hasPoint ? 1 : 0) + (hasEntity ? 1 : 0) != 1) {
      throw new InvalidParameterException(
          "Exactly one of "
              + ActionParam.LOOK_AT
              + ", "
              + ActionParam.LOOK_AT_POINT
              + " or "
              + ActionParam.ENTITY
              + " is required unless "
              + ActionParam.STOP
              + " is true.");
    }
    if (!hasBlock && !isAbsent(params, ActionParam.FACE)) {
      throw new InvalidParameterException(
          "Parameter "
              + ActionParam.FACE
              + " is only valid together with "
              + ActionParam.LOOK_AT
              + ".");
    }

    int smoothingTicks =
        optionalBoundedInt(
            params,
            ActionParam.SMOOTHING_TICKS,
            CameraTrackAction.DEFAULT_SMOOTHING_TICKS,
            0,
            CameraTrackAction.MAX_SMOOTHING_TICKS);
    int durationTicks =
        optionalBoundedInt(
            params, ActionParam.DURATION_TICKS, 0, 0, CameraTrackAction.MAX_DURATION_TICKS);
    if (hasEntity) {
      return new CameraTrackAction(
          null,
          Parameters.requiredUuid(params, ActionParam.ENTITY.wireName()),
          smoothingTicks,
          durationTicks,
          false);
    }

    return new CameraTrackAction(
        aimPointOf(params, hasPoint), null, smoothingTicks, durationTicks, false);
  }

  private static PositionSnapshot aimPointOf(JsonObject params, boolean hasPoint) {
    if (hasPoint) {
      return Parameters.positionOf(
          "Parameter " + ActionParam.LOOK_AT_POINT,
          params.get(ActionParam.LOOK_AT_POINT.wireName()));
    }

    return CameraTurn.aimPoint(
        Parameters.blockPositionOf(
            "Parameter " + ActionParam.LOOK_AT, params.get(ActionParam.LOOK_AT.wireName())),
        Parameters.boxedEnum(params, ActionParam.FACE.wireName(), BlockSide.class));
  }

  public static ClientAction playerMove(JsonObject params) {
    return new PlayerMoveAction(
        direction(params, ActionParam.FORWARD),
        direction(params, ActionParam.STRAFE),
        optionalBoolean(params, ActionParam.JUMP),
        optionalBoolean(params, ActionParam.SNEAK),
        optionalBoolean(params, ActionParam.SPRINT),
        optionalBoundedInt(params, ActionParam.TICKS, 1, 1, PlayerMoveAction.MAX_TICKS));
  }

  public static ClientAction playerWalk(JsonObject params) {
    JsonElement points = params.get(ActionParam.POINTS.wireName());
    if (points == null || !points.isJsonArray()) {
      throw new InvalidParameterException(
          "Parameter " + ActionParam.POINTS + " must be an array of positions.");
    }
    List<PositionSnapshot> route = new ArrayList<>();
    for (JsonElement point : points.getAsJsonArray()) {
      route.add(
          Parameters.positionOf(
              "Parameter " + ActionParam.POINTS + "[" + route.size() + "]", point));
    }

    return new PlayerWalkAction(
        route,
        Parameters.optionalNumber(
            params, ActionParam.RADIUS.wireName(), PlayerWalkAction.DEFAULT_RADIUS),
        optionalBoolean(params, ActionParam.SPRINT),
        optionalBoolean(params, ActionParam.SNEAK),
        Parameters.optionalFlag(params, ActionParam.JUMP.wireName(), true),
        optionalBoundedInt(
            params,
            ActionParam.TIMEOUT_TICKS,
            PlayerWalkAction.DEFAULT_TIMEOUT_TICKS,
            1,
            PlayerWalkAction.MAX_TIMEOUT_TICKS));
  }

  public static ClientAction hotbarSelect(JsonObject params) {
    return new HotbarSelectAction(
        boundedInt(
            params, ActionParam.SLOT, HotbarSelectAction.MIN_SLOT, HotbarSelectAction.MAX_SLOT));
  }

  public static ClientAction releaseAll(JsonObject params) {
    return ReleaseAllAction.INSTANCE;
  }

  public static ClientAction guiClick(JsonObject params, CursorDefaults cursorDefaults) {
    return new GuiClickAction(
        clickTarget(params),
        enumParam(params, ActionParam.BUTTON, MouseButton.LEFT),
        modifiers(params),
        waitTicks(params),
        screenOf(params, ActionParam.ON_SCREEN, GuiAction.ANY_SCREEN),
        screenOf(params, ActionParam.EXPECT_SCREEN, GuiClickAction.NO_EXPECTED_SCREEN),
        cursorMotion(params, cursorDefaults));
  }

  private static String screenOf(JsonObject params, ActionParam param, String absentScreen) {
    if (isAbsent(params, param)) {
      return absentScreen;
    }

    String screen = requiredString(params, param).trim();
    if (screen.isEmpty()) {
      throw new InvalidParameterException(
          "Parameter " + param + " must name a screen or " + StateCondition.NO_SCREEN + ".");
    }

    return screen;
  }

  public static ClientAction guiDrag(JsonObject params, CursorDefaults cursorDefaults) {
    return new GuiDragAction(
        widgetTarget(objectParam(params, ActionParam.FROM)),
        widgetTarget(objectParam(params, ActionParam.TO)),
        enumParam(params, ActionParam.BUTTON, MouseButton.LEFT),
        waitTicks(params),
        screenOf(params, ActionParam.ON_SCREEN, GuiAction.ANY_SCREEN),
        cursorMotion(params, cursorDefaults));
  }

  public static ClientAction guiHover(JsonObject params, CursorDefaults cursorDefaults) {
    return new GuiHoverAction(
        clickTarget(params),
        waitTicks(params),
        screenOf(params, ActionParam.ON_SCREEN, GuiAction.ANY_SCREEN),
        cursorMotion(params, cursorDefaults));
  }

  public static ClientAction guiType(JsonObject params) {
    return new GuiTypeAction(
        typeTarget(params),
        typedText(optionalString(params, ActionParam.TEXT)),
        optionalBoolean(params, ActionParam.CLEAR),
        optionalBoolean(params, ActionParam.SUBMIT),
        waitTicks(params),
        screenOf(params, ActionParam.ON_SCREEN, GuiAction.ANY_SCREEN));
  }

  public static ClientAction guiClose(JsonObject params) {
    return new GuiCloseAction(waitTicks(params));
  }

  private static WidgetTarget clickTarget(JsonObject params) {
    if (isAbsent(params, ActionParam.TARGET)) {
      return widgetTarget(params);
    }

    if (!identifyingTargets(params).isEmpty() || !isAbsent(params, ActionParam.TEXT)) {
      throw new InvalidParameterException(
          "Parameter "
              + ActionParam.TARGET
              + " must not be combined with "
              + WIDGET_TARGET_PARAMETERS
              + ".");
    }

    return widgetTarget(objectParam(params, ActionParam.TARGET));
  }

  private static WidgetTarget typeTarget(JsonObject params) {
    if (isAbsent(params, ActionParam.TARGET)) {
      return editBoxTarget(params);
    }

    if (!identifyingTargets(params).isEmpty()) {
      throw new InvalidParameterException(
          "Parameter "
              + ActionParam.TARGET
              + " must not be combined with "
              + EDIT_BOX_TARGET_PARAMETERS
              + ".");
    }

    return widgetTarget(objectParam(params, ActionParam.TARGET));
  }

  private static JsonObject objectParam(JsonObject params, ActionParam param) {
    JsonElement value = params.get(param.wireName());
    if (value == null || !value.isJsonObject()) {
      throw new InvalidParameterException("Parameter " + param + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  public static WidgetTarget widgetTarget(JsonObject params) {
    List<WidgetTarget> targets = identifyingTargets(params);
    if (!isAbsent(params, ActionParam.TEXT)) {
      targets.add(
          new WidgetTarget.ByText(requiredString(params, ActionParam.TEXT), targetIndex(params)));
    }
    if (targets.isEmpty()) {
      throw new InvalidParameterException(
          "One of the parameters " + WIDGET_TARGET_PARAMETERS + " is required.");
    }
    if (targets.size() > 1) {
      throw new InvalidParameterException(
          "Only one of the parameters " + WIDGET_TARGET_PARAMETERS + " is allowed.");
    }

    return indexable(params, targets.get(0));
  }

  private static WidgetTarget editBoxTarget(JsonObject params) {
    List<WidgetTarget> targets = identifyingTargets(params);
    if (targets.size() > 1) {
      throw new InvalidParameterException(
          "Only one of the parameters " + EDIT_BOX_TARGET_PARAMETERS + " is allowed.");
    }

    return indexable(params, targets.isEmpty() ? null : targets.get(0));
  }

  private static WidgetTarget indexable(JsonObject params, WidgetTarget target) {
    if (isAbsent(params, ActionParam.INDEX)
        || target instanceof WidgetTarget.ByText
        || target instanceof WidgetTarget.ByTranslationKey
        || target instanceof WidgetTarget.ByRole) {
      return target;
    }

    throw new InvalidParameterException(
        "Parameter "
            + ActionParam.INDEX
            + " is only allowed together with "
            + ActionParam.TEXT
            + ", "
            + ActionParam.TRANSLATION_KEY
            + " or "
            + ActionParam.ROLE
            + ".");
  }

  private static int targetIndex(JsonObject params) {
    return optionalBoundedInt(
        params, ActionParam.INDEX, WidgetTarget.NO_INDEX, 0, Integer.MAX_VALUE);
  }

  private static List<WidgetTarget> identifyingTargets(JsonObject params) {
    List<WidgetTarget> targets = new ArrayList<>();
    if (!isAbsent(params, ActionParam.ID)) {
      targets.add(new WidgetTarget.ById(requiredString(params, ActionParam.ID)));
    }
    if (!isAbsent(params, ActionParam.TRANSLATION_KEY)) {
      targets.add(
          new WidgetTarget.ByTranslationKey(
              requiredString(params, ActionParam.TRANSLATION_KEY), targetIndex(params)));
    }
    if (!isAbsent(params, ActionParam.ROLE)) {
      targets.add(
          new WidgetTarget.ByRole(
              Parameters.requiredEnum(params, ActionParam.ROLE.wireName(), WidgetRole.class),
              targetIndex(params)));
    }
    if (!isAbsent(params, ActionParam.SLOT)) {
      targets.add(
          new WidgetTarget.BySlot(boundedInt(params, ActionParam.SLOT, 0, Integer.MAX_VALUE)));
    }
    if (!isAbsent(params, ActionParam.X) || !isAbsent(params, ActionParam.Y)) {
      targets.add(
          new WidgetTarget.ByPosition(
              requiredDouble(params, ActionParam.X), requiredDouble(params, ActionParam.Y)));
    }

    return targets;
  }

  private static int waitTicks(JsonObject params) {
    return optionalBoundedInt(
        params, ActionParam.WAIT_TICKS, GuiAction.DEFAULT_WAIT_TICKS, 0, GuiAction.MAX_WAIT_TICKS);
  }

  private static CursorMotion cursorMotion(JsonObject params, CursorDefaults cursorDefaults) {
    CursorPath path = enumParam(params, ActionParam.PATH, cursorDefaults.path());
    Easing easing =
        enumParam(
            params,
            ActionParam.EASING,
            path == CursorPath.NATURAL ? Easing.EASE_IN_OUT : Easing.LINEAR);
    if (isAbsent(params, ActionParam.DURATION_TICKS)) {
      return new CursorMotion(cursorDefaults.glideTicks(), easing, path, false);
    }

    return new CursorMotion(
        boundedInt(params, ActionParam.DURATION_TICKS, 0, CursorMotion.MAX_DURATION_TICKS),
        easing,
        path,
        true);
  }

  private static String optionalString(JsonObject params, ActionParam name) {
    return Parameters.optionalString(params, name.wireName(), "");
  }

  private static <E extends Enum<E> & WireNamed> E enumParam(
      JsonObject params, ActionParam name, E defaultValue) {
    return Parameters.optionalEnum(params, name.wireName(), defaultValue);
  }

  private static List<KeyModifier> modifiers(JsonObject params) {
    if (isAbsent(params, ActionParam.MODIFIERS)) {
      return List.of();
    }

    JsonElement value = params.get(ActionParam.MODIFIERS.wireName());
    if (!value.isJsonArray()) {
      throw new InvalidParameterException("Parameter modifiers must be an array of strings.");
    }

    List<KeyModifier> modifiers = new ArrayList<>();
    for (JsonElement element : value.getAsJsonArray()) {
      if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
        throw new InvalidParameterException("Parameter modifiers must be an array of strings.");
      }

      KeyModifier modifier = KeyModifier.fromWireName(element.getAsString());
      if (modifier == null) {
        throw new InvalidParameterException(
            "Parameter modifiers must only contain "
                + WireNamed.wireNames(KeyModifier.class)
                + " but was "
                + element.getAsString()
                + ".");
      }
      modifiers.add(modifier);
    }

    return modifiers;
  }

  private static int holdTicks(JsonObject params, boolean allowed) {
    if (isAbsent(params, ActionParam.HOLD_TICKS)) {
      return 0;
    }

    if (!allowed) {
      throw new InvalidParameterException(
          "Parameter holdTicks is only valid together with a press action.");
    }

    return boundedInt(params, ActionParam.HOLD_TICKS, 1, MAX_HOLD_TICKS);
  }

  private static int direction(JsonObject params, ActionParam name) {
    return optionalBoundedInt(params, name, 0, -1, 1);
  }

  private static String typedText(String text) {
    StringBuilder typed = new StringBuilder(text.length());
    text.codePoints()
        .filter(codePoint -> !Character.isISOControl(codePoint))
        .forEach(typed::appendCodePoint);
    if (typed.codePointCount(0, typed.length()) > TextInputAction.MAX_CODE_POINTS) {
      throw new InvalidParameterException(
          "Parameter text must not exceed "
              + TextInputAction.MAX_CODE_POINTS
              + " characters but was longer.");
    }

    return typed.toString();
  }

  private static double axis(JsonObject params, ActionParam name, ActionParam alternateName) {
    if (params.has(name.wireName())) {
      return requiredDouble(params, name);
    }

    if (params.has(alternateName.wireName())) {
      return requiredDouble(params, alternateName);
    }

    throw new InvalidParameterException("Parameter " + name + " is required.");
  }

  private static String requiredString(JsonObject params, ActionParam name) {
    return Parameters.requiredString(params, name.wireName());
  }

  private static double requiredDouble(JsonObject params, ActionParam name) {
    return Parameters.requiredNumber(params, name.wireName());
  }

  private static double optionalDouble(JsonObject params, ActionParam name) {
    return Parameters.optionalNumber(params, name.wireName(), 0.0d);
  }

  private static Double boxedDouble(JsonObject params, ActionParam name) {
    return Parameters.boxedNumber(params, name.wireName());
  }

  private static boolean optionalBoolean(JsonObject params, ActionParam name) {
    return Parameters.optionalFlag(params, name.wireName(), false);
  }

  private static int boundedInt(JsonObject params, ActionParam name, int minimum, int maximum) {
    return Parameters.requiredBoundedInt(params, name.wireName(), minimum, maximum);
  }

  private static int optionalBoundedInt(
      JsonObject params, ActionParam name, int defaultValue, int minimum, int maximum) {
    return Parameters.optionalBoundedInt(params, name.wireName(), defaultValue, minimum, maximum);
  }

  private static boolean isAbsent(JsonObject params, ActionParam name) {
    return Parameters.isAbsent(params, name.wireName());
  }
}
