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

package de.markusbordihn.clientruntimeinterfacetoolkit.condition;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitAreaField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConditionParser {

  public static final String PARAM_ALL = "all";
  public static final String PARAM_ANY = "any";

  private static final String FIELD_TEXT = WaitWidgetField.TEXT.wireName();
  private static final String FIELD_TRANSLATION_KEY = WaitWidgetField.TRANSLATION_KEY.wireName();
  private static final String FIELD_RADIUS = WaitAreaField.RADIUS.wireName();

  private static final String CONDITION_NAMES = WireNamed.wireNames(WaitConditionField.class);

  private ConditionParser() {}

  public static ConditionSet parse(JsonObject params) {
    boolean requireAll = params.has(PARAM_ALL);
    if (requireAll == params.has(PARAM_ANY)) {
      throw new IllegalArgumentException(
          "Exactly one of the parameters " + PARAM_ALL + " and " + PARAM_ANY + " is required.");
    }
    String parameter = requireAll ? PARAM_ALL : PARAM_ANY;
    JsonElement value = params.get(parameter);
    if (!value.isJsonArray() || value.getAsJsonArray().size() == 0) {
      throw new IllegalArgumentException(
          "Parameter " + parameter + " must be an array with at least one condition.");
    }
    JsonArray entries = value.getAsJsonArray();
    List<StateCondition> conditions = new ArrayList<>(entries.size());
    for (JsonElement entry : entries) {
      conditions.add(condition(parameter, entry));
    }

    return new ConditionSet(conditions, requireAll);
  }

  private static StateCondition condition(String parameter, JsonElement entry) {
    if (!entry.isJsonObject() || entry.getAsJsonObject().size() != 1) {
      throw new IllegalArgumentException(
          "Parameter "
              + parameter
              + " must only contain objects naming exactly one of "
              + CONDITION_NAMES
              + ".");
    }
    Map.Entry<String, JsonElement> condition = entry.getAsJsonObject().entrySet().iterator().next();
    String name = condition.getKey();
    JsonElement value = condition.getValue();
    WaitConditionField field = conditionField(name);
    if (field == null) {
      throw new IllegalArgumentException(
          "Unknown condition " + name + ", expected one of " + CONDITION_NAMES + ".");
    }

    return switch (field) {
      case SEQUENCE_ABOVE -> new StateCondition.SequenceAbove(number(name, value).longValue());
      case SCREEN -> new StateCondition.ScreenIs(string(name, value));
      case WORLD_LOADED -> new StateCondition.WorldLoaded(bool(name, value));
      case PLAYER_AVAILABLE -> new StateCondition.PlayerAvailable(bool(name, value));
      case POSITION_WITHIN -> positionWithin(name, value);
      case HEALTH_AT_LEAST -> new StateCondition.HealthAtLeast(number(name, value).floatValue());
      case WIDGET_PRESENT -> widgetPresent(name, value);
      case EVENT_RECEIVED -> eventReceived(name, value);
      case DIMENSION -> new StateCondition.DimensionIs(string(name, value));
    };
  }

  private static WaitConditionField conditionField(String name) {
    for (WaitConditionField candidate : WaitConditionField.values()) {
      if (candidate.wireName().equals(name)) {
        return candidate;
      }
    }

    return null;
  }

  private static StateCondition positionWithin(String name, JsonElement value) {
    JsonObject center = object(name, value);
    double radius = coordinate(name, center, FIELD_RADIUS);
    if (radius <= 0.0) {
      throw new IllegalArgumentException(
          "Condition " + name + " needs a " + FIELD_RADIUS + " greater than zero.");
    }

    return new StateCondition.PositionWithin(
        new PositionSnapshot(
            coordinate(name, center, WaitAreaField.X.wireName()),
            coordinate(name, center, WaitAreaField.Y.wireName()),
            coordinate(name, center, WaitAreaField.Z.wireName())),
        radius);
  }

  private static StateCondition widgetPresent(String name, JsonElement value) {
    JsonObject target = object(name, value);
    String text = optionalString(name, target, FIELD_TEXT);
    String translationKey = optionalString(name, target, FIELD_TRANSLATION_KEY);
    if (text == null && translationKey == null) {
      throw new IllegalArgumentException(
          "Condition " + name + " needs " + FIELD_TEXT + " or " + FIELD_TRANSLATION_KEY + ".");
    }

    return new StateCondition.WidgetPresent(text, translationKey);
  }

  private static StateCondition eventReceived(String name, JsonElement value) {
    String wireName = string(name, value);
    EventFamily family = WireNamed.fromWireName(EventFamily.class, wireName);
    if (family != null) {
      return new StateCondition.EventReceived(EventName.of(family));
    }
    EventName event = WireNamed.fromWireName(EventName.class, wireName);
    if (event == null) {
      throw new IllegalArgumentException(
          "Condition "
              + name
              + " must name one of "
              + WireNamed.wireNames(EventFamily.class)
              + " or one of "
              + WireNamed.wireNames(EventName.class)
              + ".");
    }

    return new StateCondition.EventReceived(Set.of(event));
  }

  private static JsonObject object(String name, JsonElement value) {
    if (!value.isJsonObject()) {
      throw new IllegalArgumentException("Condition " + name + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  private static String string(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Condition " + name + " must be a string.");
    }

    return value.getAsString();
  }

  private static boolean bool(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("Condition " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  private static Number number(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Condition " + name + " must be a number.");
    }

    return value.getAsNumber();
  }

  private static double coordinate(String name, JsonObject center, String field) {
    JsonElement value = center.get(field);
    if (value == null) {
      throw new IllegalArgumentException("Condition " + name + " needs the field " + field + ".");
    }

    return number(name + "." + field, value).doubleValue();
  }

  private static String optionalString(String name, JsonObject target, String field) {
    JsonElement value = target.get(field);
    if (value == null || value.isJsonNull()) {
      return null;
    }

    return string(name + "." + field, value);
  }
}
