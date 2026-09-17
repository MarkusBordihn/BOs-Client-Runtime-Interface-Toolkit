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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ActionParser {

  public static final int MAX_HOLD_TICKS = 200;

  private static final String PARAM_KEY = "key";
  private static final String PARAM_BINDING = "binding";
  private static final String PARAM_ACTION = "action";
  private static final String PARAM_MODIFIERS = "modifiers";
  private static final String PARAM_HOLD_TICKS = "holdTicks";
  private static final String PARAM_TEXT = "text";
  private static final String PARAM_MODE = "mode";
  private static final String PARAM_X = "x";
  private static final String PARAM_Y = "y";
  private static final String PARAM_DELTA_X = "dx";
  private static final String PARAM_DELTA_Y = "dy";
  private static final String PARAM_BUTTON = "button";
  private static final String PARAM_DELTA = "delta";
  private static final String PARAM_YAW = "yaw";
  private static final String PARAM_PITCH = "pitch";
  private static final String PARAM_FORWARD = "forward";
  private static final String PARAM_STRAFE = "strafe";
  private static final String PARAM_JUMP = "jump";
  private static final String PARAM_SNEAK = "sneak";
  private static final String PARAM_SPRINT = "sprint";
  private static final String PARAM_TICKS = "ticks";
  private static final String PARAM_SLOT = "slot";
  private static final String PARAM_ID = "id";
  private static final String PARAM_TRANSLATION_KEY = "translationKey";
  private static final String PARAM_TARGET = "target";
  private static final String PARAM_WAIT_TICKS = "waitTicks";
  private static final String PARAM_CLEAR = "clear";
  private static final String PARAM_SUBMIT = "submit";
  private static final String WIDGET_TARGET_PARAMETERS =
      "id, text, translationKey, slot or x and y";
  private static final String EDIT_BOX_TARGET_PARAMETERS = "id, translationKey, slot or x and y";

  private ActionParser() {}

  public static ClientAction keyInput(JsonObject params) {
    boolean hasKey = !isAbsent(params, PARAM_KEY);
    boolean hasBinding = !isAbsent(params, PARAM_BINDING);
    if (hasKey == hasBinding) {
      throw new IllegalArgumentException(
          "Exactly one of the parameters " + PARAM_KEY + " or " + PARAM_BINDING + " is required.");
    }
    KeyAction keyAction = enumParam(params, PARAM_ACTION, KeyAction.TAP);
    if (hasBinding) {
      return new KeyInputAction(
          requiredString(params, PARAM_BINDING),
          KeyNames.UNKNOWN_GLFW_KEY_CODE,
          KeySource.BINDING,
          keyAction,
          modifiers(params),
          holdTicks(params, keyAction == KeyAction.PRESS));
    }

    String keyName = requiredString(params, PARAM_KEY).toLowerCase(Locale.ROOT);
    return new KeyInputAction(
        keyName,
        KeyNames.glfwCodeOf(keyName),
        KeySource.PHYSICAL,
        keyAction,
        modifiers(params),
        holdTicks(params, keyAction == KeyAction.PRESS));
  }

  public static ClientAction textInput(JsonObject params) {
    String text = withoutControlCharacters(requiredString(params, PARAM_TEXT));
    if (text.codePointCount(0, text.length()) > TextInputAction.MAX_CODE_POINTS) {
      throw new IllegalArgumentException(
          "Parameter text must not exceed "
              + TextInputAction.MAX_CODE_POINTS
              + " characters but was longer.");
    }

    return new TextInputAction(text, optionalBoolean(params, PARAM_SUBMIT));
  }

  public static ClientAction mouseMove(JsonObject params) {
    MoveMode mode = enumParam(params, PARAM_MODE, MoveMode.ABSOLUTE);
    if (mode == MoveMode.RELATIVE) {
      return new MouseMoveAction(
          mode, axis(params, PARAM_DELTA_X, PARAM_X), axis(params, PARAM_DELTA_Y, PARAM_Y));
    }

    return new MouseMoveAction(
        mode, requiredDouble(params, PARAM_X), requiredDouble(params, PARAM_Y));
  }

  public static ClientAction mouseButton(JsonObject params) {
    MouseButton button = enumParam(params, PARAM_BUTTON, MouseButton.LEFT);
    MouseAction mouseAction = enumParam(params, PARAM_ACTION, MouseAction.CLICK);
    Double x = boxedDouble(params, PARAM_X);
    Double y = boxedDouble(params, PARAM_Y);
    if ((x == null) != (y == null)) {
      throw new IllegalArgumentException("Parameters x and y must be given together.");
    }

    return new MouseButtonAction(
        button, mouseAction, x, y, holdTicks(params, mouseAction == MouseAction.PRESS));
  }

  public static ClientAction mouseScroll(JsonObject params) {
    return new MouseScrollAction(requiredDouble(params, PARAM_DELTA));
  }

  public static ClientAction cameraLook(JsonObject params) {
    return new CameraLookAction(
        enumParam(params, PARAM_MODE, MoveMode.RELATIVE),
        optionalDouble(params, PARAM_YAW),
        optionalDouble(params, PARAM_PITCH));
  }

  public static ClientAction playerMove(JsonObject params) {
    return new PlayerMoveAction(
        direction(params, PARAM_FORWARD),
        direction(params, PARAM_STRAFE),
        optionalBoolean(params, PARAM_JUMP),
        optionalBoolean(params, PARAM_SNEAK),
        optionalBoolean(params, PARAM_SPRINT),
        optionalBoundedInt(params, PARAM_TICKS, 1, 1, PlayerMoveAction.MAX_TICKS));
  }

  public static ClientAction hotbarSelect(JsonObject params) {
    return new HotbarSelectAction(
        boundedInt(params, PARAM_SLOT, HotbarSelectAction.MIN_SLOT, HotbarSelectAction.MAX_SLOT));
  }

  public static ClientAction releaseAll(JsonObject params) {
    return ReleaseAllAction.INSTANCE;
  }

  public static ClientAction guiClick(JsonObject params) {
    return new GuiClickAction(
        clickTarget(params),
        enumParam(params, PARAM_BUTTON, MouseButton.LEFT),
        modifiers(params),
        waitTicks(params));
  }

  public static ClientAction guiHover(JsonObject params) {
    return new GuiHoverAction(clickTarget(params), waitTicks(params));
  }

  public static ClientAction guiType(JsonObject params) {
    String text = withoutControlCharacters(optionalString(params, PARAM_TEXT));
    if (text.codePointCount(0, text.length()) > TextInputAction.MAX_CODE_POINTS) {
      throw new IllegalArgumentException(
          "Parameter text must not exceed "
              + TextInputAction.MAX_CODE_POINTS
              + " characters but was longer.");
    }

    return new GuiTypeAction(
        typeTarget(params),
        text,
        optionalBoolean(params, PARAM_CLEAR),
        optionalBoolean(params, PARAM_SUBMIT),
        waitTicks(params));
  }

  public static ClientAction guiClose(JsonObject params) {
    return new GuiCloseAction(waitTicks(params));
  }

  private static WidgetTarget clickTarget(JsonObject params) {
    if (isAbsent(params, PARAM_TARGET)) {
      return widgetTarget(params);
    }
    if (!identifyingTargets(params).isEmpty() || !isAbsent(params, PARAM_TEXT)) {
      throw new IllegalArgumentException(
          "Parameter "
              + PARAM_TARGET
              + " must not be combined with "
              + WIDGET_TARGET_PARAMETERS
              + ".");
    }

    return widgetTarget(targetObject(params));
  }

  private static WidgetTarget typeTarget(JsonObject params) {
    if (isAbsent(params, PARAM_TARGET)) {
      return editBoxTarget(params);
    }
    if (!identifyingTargets(params).isEmpty()) {
      throw new IllegalArgumentException(
          "Parameter "
              + PARAM_TARGET
              + " must not be combined with "
              + EDIT_BOX_TARGET_PARAMETERS
              + ".");
    }

    return widgetTarget(targetObject(params));
  }

  private static JsonObject targetObject(JsonObject params) {
    JsonElement value = params.get(PARAM_TARGET);
    if (!value.isJsonObject()) {
      throw new IllegalArgumentException("Parameter " + PARAM_TARGET + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  private static WidgetTarget widgetTarget(JsonObject params) {
    List<WidgetTarget> targets = identifyingTargets(params);
    if (!isAbsent(params, PARAM_TEXT)) {
      targets.add(new WidgetTarget.ByText(requiredString(params, PARAM_TEXT)));
    }
    if (targets.isEmpty()) {
      throw new IllegalArgumentException(
          "One of the parameters " + WIDGET_TARGET_PARAMETERS + " is required.");
    }
    if (targets.size() > 1) {
      throw new IllegalArgumentException(
          "Only one of the parameters " + WIDGET_TARGET_PARAMETERS + " is allowed.");
    }

    return targets.get(0);
  }

  private static WidgetTarget editBoxTarget(JsonObject params) {
    List<WidgetTarget> targets = identifyingTargets(params);
    if (targets.size() > 1) {
      throw new IllegalArgumentException(
          "Only one of the parameters " + EDIT_BOX_TARGET_PARAMETERS + " is allowed.");
    }

    return targets.isEmpty() ? null : targets.get(0);
  }

  private static List<WidgetTarget> identifyingTargets(JsonObject params) {
    List<WidgetTarget> targets = new ArrayList<>();
    if (!isAbsent(params, PARAM_ID)) {
      targets.add(new WidgetTarget.ById(requiredString(params, PARAM_ID)));
    }
    if (!isAbsent(params, PARAM_TRANSLATION_KEY)) {
      targets.add(new WidgetTarget.ByTranslationKey(requiredString(params, PARAM_TRANSLATION_KEY)));
    }
    if (!isAbsent(params, PARAM_SLOT)) {
      targets.add(new WidgetTarget.BySlot(boundedInt(params, PARAM_SLOT, 0, Integer.MAX_VALUE)));
    }
    if (!isAbsent(params, PARAM_X) || !isAbsent(params, PARAM_Y)) {
      targets.add(
          new WidgetTarget.ByPosition(
              requiredDouble(params, PARAM_X), requiredDouble(params, PARAM_Y)));
    }

    return targets;
  }

  private static int waitTicks(JsonObject params) {
    return optionalBoundedInt(
        params, PARAM_WAIT_TICKS, GuiAction.DEFAULT_WAIT_TICKS, 0, GuiAction.MAX_WAIT_TICKS);
  }

  private static String optionalString(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return "";
    }

    return requiredString(params, name);
  }

  private static <E extends Enum<E> & WireNamed> E enumParam(
      JsonObject params, String name, E defaultValue) {
    if (isAbsent(params, name)) {
      return defaultValue;
    }
    String wireName = requiredString(params, name);
    E value = WireNamed.fromWireName(defaultValue.getDeclaringClass(), wireName);
    if (value == null) {
      throw new IllegalArgumentException(
          "Parameter "
              + name
              + " must be one of "
              + WireNamed.wireNames(defaultValue.getDeclaringClass())
              + " but was "
              + wireName
              + ".");
    }

    return value;
  }

  private static List<KeyModifier> modifiers(JsonObject params) {
    if (isAbsent(params, PARAM_MODIFIERS)) {
      return List.of();
    }
    JsonElement value = params.get(PARAM_MODIFIERS);
    if (!value.isJsonArray()) {
      throw new IllegalArgumentException("Parameter modifiers must be an array of strings.");
    }
    List<KeyModifier> modifiers = new ArrayList<>();
    for (JsonElement element : value.getAsJsonArray()) {
      if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
        throw new IllegalArgumentException("Parameter modifiers must be an array of strings.");
      }
      KeyModifier modifier = KeyModifier.fromWireName(element.getAsString());
      if (modifier == null) {
        throw new IllegalArgumentException(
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
    if (isAbsent(params, PARAM_HOLD_TICKS)) {
      return 0;
    }
    if (!allowed) {
      throw new IllegalArgumentException(
          "Parameter holdTicks is only valid together with a press action.");
    }

    return boundedInt(params, PARAM_HOLD_TICKS, 1, MAX_HOLD_TICKS);
  }

  private static int direction(JsonObject params, String name) {
    return optionalBoundedInt(params, name, 0, -1, 1);
  }

  private static String withoutControlCharacters(String text) {
    StringBuilder builder = new StringBuilder(text.length());
    text.codePoints()
        .filter(codePoint -> !Character.isISOControl(codePoint))
        .forEach(builder::appendCodePoint);
    return builder.toString();
  }

  private static double axis(JsonObject params, String name, String alternateName) {
    if (params.has(name)) {
      return requiredDouble(params, name);
    }
    if (params.has(alternateName)) {
      return requiredDouble(params, alternateName);
    }

    throw new IllegalArgumentException("Parameter " + name + " is required.");
  }

  private static String requiredString(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      throw new IllegalArgumentException("Parameter " + name + " is required.");
    }
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a string.");
    }

    return value.getAsString();
  }

  private static double requiredDouble(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      throw new IllegalArgumentException("Parameter " + name + " is required.");
    }

    return number(params, name);
  }

  private static double optionalDouble(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return 0.0d;
    }

    return number(params, name);
  }

  private static Double boxedDouble(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return null;
    }

    return number(params, name);
  }

  private static double number(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a number.");
    }
    double number = value.getAsDouble();
    if (!Double.isFinite(number)) {
      throw new IllegalArgumentException("Parameter " + name + " must be a finite number.");
    }

    return number;
  }

  private static boolean optionalBoolean(JsonObject params, String name) {
    if (isAbsent(params, name)) {
      return false;
    }
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  private static int boundedInt(JsonObject params, String name, int minimum, int maximum) {
    if (isAbsent(params, name)) {
      throw new IllegalArgumentException("Parameter " + name + " is required.");
    }

    return checkedInt(params, name, minimum, maximum);
  }

  private static int optionalBoundedInt(
      JsonObject params, String name, int defaultValue, int minimum, int maximum) {
    if (isAbsent(params, name)) {
      return defaultValue;
    }

    return checkedInt(params, name, minimum, maximum);
  }

  private static int checkedInt(JsonObject params, String name, int minimum, int maximum) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a number.");
    }
    int number = value.getAsInt();
    if (number < minimum || number > maximum) {
      throw new IllegalArgumentException(
          "Parameter "
              + name
              + " must be between "
              + minimum
              + " and "
              + maximum
              + " but was "
              + number
              + ".");
    }

    return number;
  }

  private static boolean isAbsent(JsonObject params, String name) {
    return !params.has(name) || params.get(name).isJsonNull();
  }
}
