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
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitAreaField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitBlockStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitDayTimeField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitItemSlotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitLayoutField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitSettleField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitTargetBlockField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConditionParser {

  public static final String PARAM_ALL = "all";
  public static final String PARAM_ANY = "any";

  private static final String FIELD_ENABLED = WaitWidgetField.ENABLED.wireName();
  private static final String FIELD_RADIUS = WaitAreaField.RADIUS.wireName();
  private static final String FIELD_BLOCK_ID = WaitTargetBlockField.ID.wireName();
  private static final String FIELD_BLOCK_POSITION = WaitTargetBlockField.POSITION.wireName();
  private static final String FIELD_BLOCK_STATE_POSITION = WaitBlockStateField.POSITION.wireName();
  private static final String FIELD_BLOCK_STATE_ID = WaitBlockStateField.ID.wireName();
  private static final String FIELD_PROPERTIES = WaitBlockStateField.PROPERTIES.wireName();
  private static final String FIELD_SLOT = WaitItemSlotField.SLOT.wireName();
  private static final String FIELD_ITEM = WaitItemSlotField.ITEM.wireName();
  private static final String FIELD_COUNT = WaitItemSlotField.COUNT.wireName();
  private static final String FIELD_TICKS = WaitSettleField.TICKS.wireName();
  private static final String FIELD_CHECKS = WaitLayoutField.CHECKS.wireName();
  private static final String FIELD_IGNORE = WaitLayoutField.IGNORE.wireName();

  private static final String CONDITION_NAMES = WireNamed.wireNames(WaitConditionField.class);

  private ConditionParser() {}

  public static ConditionSet parse(JsonObject params) {
    boolean requireAll = params.has(PARAM_ALL);
    if (requireAll == params.has(PARAM_ANY)) {
      throw new InvalidParameterException(
          "Exactly one of the parameters " + PARAM_ALL + " and " + PARAM_ANY + " is required.");
    }
    String parameter = requireAll ? PARAM_ALL : PARAM_ANY;
    JsonElement value = params.get(parameter);
    if (!value.isJsonArray() || value.getAsJsonArray().size() == 0) {
      throw new InvalidParameterException(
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
      throw new InvalidParameterException(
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
      throw new InvalidParameterException(
          "Unknown condition " + name + ", expected one of " + CONDITION_NAMES + ".");
    }

    return switch (field) {
      case SEQUENCE_ABOVE -> new StateCondition.SequenceAbove(wholeNumber(name, value));
      case SCREEN -> new StateCondition.ScreenIs(nonBlankString(name, value));
      case SCREEN_NOT -> new StateCondition.ScreenNot(nonBlankString(name, value));
      case WORLD_LOADED -> new StateCondition.WorldLoaded(bool(name, value));
      case RESOURCES_LOADED -> new StateCondition.ResourcesLoaded(bool(name, value));
      case PLAYER_AVAILABLE -> new StateCondition.PlayerAvailable(bool(name, value));
      case POSITION_WITHIN -> positionWithin(name, value);
      case HEALTH_AT_LEAST -> new StateCondition.HealthAtLeast(number(name, value).floatValue());
      case WIDGET_PRESENT -> widgetPresent(name, value);
      case LAYOUT_CLEAN -> layoutClean(name, value);
      case EVENT_RECEIVED -> eventReceived(name, value);
      case DIMENSION -> new StateCondition.DimensionIs(string(name, value));
      case HOTBAR_SLOT -> hotbarSlot(name, value);
      case TARGET_BLOCK -> targetBlock(name, value);
      case BLOCK_STATE -> blockState(name, value);
      case DAY_TIME_WITHIN -> dayTimeWithin(name, value);
      case ITEM_IN_SLOT -> itemInSlot(name, value);
      case TICKS_ELAPSED ->
          new StateCondition.TicksElapsed(positiveTicks(name, wholeNumber(name, value)));
      case SETTLED -> settled(name, value);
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
      throw new InvalidParameterException(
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
    JsonObject widget = object(name, value);
    WidgetTarget target = ActionParser.widgetTarget(widget);
    JsonElement enabled = widget.get(FIELD_ENABLED);
    if (enabled == null || enabled.isJsonNull()) {
      return new StateCondition.WidgetPresent(target, null);
    }
    if (target instanceof WidgetTarget.BySlot) {
      throw new InvalidParameterException(
          "Condition " + name + "." + FIELD_ENABLED + " is not allowed together with a slot.");
    }

    return new StateCondition.WidgetPresent(target, bool(name + "." + FIELD_ENABLED, enabled));
  }

  private static StateCondition layoutClean(String name, JsonElement value) {
    JsonObject layout = object(name, value);
    JsonElement checkNames = layout.get(FIELD_CHECKS);
    if (checkNames == null || checkNames.isJsonNull()) {
      return new StateCondition.LayoutClean(
          EnumSet.allOf(LayoutCheck.class), ignoredWidgetIds(name, layout));
    }
    Set<LayoutCheck> checks = EnumSet.noneOf(LayoutCheck.class);
    for (String check : strings(name + "." + FIELD_CHECKS, checkNames)) {
      LayoutCheck layoutCheck = WireNamed.fromWireName(LayoutCheck.class, check);
      if (layoutCheck == null) {
        throw new InvalidParameterException(
            "Condition "
                + name
                + "."
                + FIELD_CHECKS
                + " must only name "
                + WireNamed.wireNames(LayoutCheck.class)
                + ".");
      }
      checks.add(layoutCheck);
    }
    if (checks.isEmpty()) {
      throw new InvalidParameterException(
          "Condition "
              + name
              + "."
              + FIELD_CHECKS
              + " must name at least one check; leave it out to run all of them.");
    }

    return new StateCondition.LayoutClean(checks, ignoredWidgetIds(name, layout));
  }

  private static Set<String> ignoredWidgetIds(String name, JsonObject layout) {
    return new HashSet<>(strings(name + "." + FIELD_IGNORE, layout.get(FIELD_IGNORE)));
  }

  private static List<String> strings(String name, JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return List.of();
    }
    if (!value.isJsonArray()) {
      throw new InvalidParameterException("Condition " + name + " must be an array of strings.");
    }
    List<String> strings = new ArrayList<>(value.getAsJsonArray().size());
    for (JsonElement entry : value.getAsJsonArray()) {
      strings.add(string(name, entry));
    }

    return strings;
  }

  private static StateCondition eventReceived(String name, JsonElement value) {
    String wireName = string(name, value);
    EventFamily family = WireNamed.fromWireName(EventFamily.class, wireName);
    if (family != null) {
      return new StateCondition.EventReceived(EventName.of(family));
    }
    EventName event = WireNamed.fromWireName(EventName.class, wireName);
    if (event == null) {
      throw new InvalidParameterException(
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

  private static StateCondition hotbarSlot(String name, JsonElement value) {
    long slot = wholeNumber(name, value);
    if (slot < 0 || slot >= HotbarSnapshot.SLOT_COUNT) {
      throw new InvalidParameterException(
          "Condition "
              + name
              + " must name a slot between 0 and "
              + (HotbarSnapshot.SLOT_COUNT - 1)
              + ".");
    }

    return new StateCondition.HotbarSlotIs((int) slot);
  }

  private static StateCondition targetBlock(String name, JsonElement value) {
    JsonObject target = object(name, value);
    String id = optionalString(name, target, FIELD_BLOCK_ID);
    JsonElement position = target.get(FIELD_BLOCK_POSITION);
    if (id == null && (position == null || position.isJsonNull())) {
      throw new InvalidParameterException(
          "Condition " + name + " needs " + FIELD_BLOCK_ID + " or " + FIELD_BLOCK_POSITION + ".");
    }

    return new StateCondition.TargetBlockIs(
        id, blockPosition(name + "." + FIELD_BLOCK_POSITION, position));
  }

  private static StateCondition blockState(String name, JsonElement value) {
    JsonObject target = object(name, value);
    JsonElement position = target.get(FIELD_BLOCK_STATE_POSITION);
    if (position == null || position.isJsonNull()) {
      throw new InvalidParameterException(
          "Condition " + name + " needs the field " + FIELD_BLOCK_STATE_POSITION + ".");
    }

    return new StateCondition.BlockStateIs(
        blockPosition(name + "." + FIELD_BLOCK_STATE_POSITION, position),
        optionalString(name, target, FIELD_BLOCK_STATE_ID),
        properties(name + "." + FIELD_PROPERTIES, target.get(FIELD_PROPERTIES)));
  }

  private static Map<String, String> properties(String name, JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return Map.of();
    }
    Map<String, String> properties = new HashMap<>();
    for (Map.Entry<String, JsonElement> property : object(name, value).entrySet()) {
      String field = name + "." + property.getKey();
      properties.put(property.getKey(), propertyValue(field, property.getValue()));
    }

    return properties;
  }

  private static String propertyValue(String name, JsonElement value) {
    if (!value.isJsonPrimitive()) {
      throw new InvalidParameterException(
          "Condition " + name + " must be a string, a boolean or a whole number.");
    }

    return value.getAsString();
  }

  private static BlockPositionSnapshot blockPosition(String name, JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return null;
    }
    JsonObject position = object(name, value);

    return new BlockPositionSnapshot(
        (int) integer(name, position, BlockPositionField.X.wireName()),
        (int) integer(name, position, BlockPositionField.Y.wireName()),
        (int) integer(name, position, BlockPositionField.Z.wireName()));
  }

  private static StateCondition dayTimeWithin(String name, JsonElement value) {
    JsonObject range = object(name, value);

    return new StateCondition.DayTimeWithin(
        dayTime(name, range, WaitDayTimeField.FROM.wireName()),
        dayTime(name, range, WaitDayTimeField.TO.wireName()));
  }

  private static long dayTime(String name, JsonObject range, String field) {
    long tick = integer(name, range, field);
    if (tick < 0 || tick >= WorldSnapshot.TICKS_PER_DAY) {
      throw new InvalidParameterException(
          "Condition "
              + name
              + " needs "
              + field
              + " between 0 and "
              + (WorldSnapshot.TICKS_PER_DAY - 1)
              + ".");
    }

    return tick;
  }

  private static StateCondition itemInSlot(String name, JsonElement value) {
    JsonObject target = object(name, value);
    long slot = integer(name, target, FIELD_SLOT);
    if (slot < InventorySnapshot.CURSOR_SLOT || slot >= InventorySnapshot.SLOT_COUNT) {
      throw new InvalidParameterException(
          "Condition "
              + name
              + " needs a "
              + FIELD_SLOT
              + " between "
              + InventorySnapshot.CURSOR_SLOT
              + " and "
              + (InventorySnapshot.SLOT_COUNT - 1)
              + ".");
    }
    String item = optionalString(name, target, FIELD_ITEM);
    if (item == null) {
      throw new InvalidParameterException(
          "Condition " + name + " needs the field " + FIELD_ITEM + ".");
    }
    JsonElement count = target.get(FIELD_COUNT);
    if (count == null || count.isJsonNull()) {
      return new StateCondition.ItemInSlot((int) slot, item, null);
    }
    long expectedCount = wholeNumber(name + "." + FIELD_COUNT, count);
    if (expectedCount < 0) {
      throw new InvalidParameterException(
          "Condition " + name + " needs a " + FIELD_COUNT + " of zero or more.");
    }

    return new StateCondition.ItemInSlot((int) slot, item, (int) expectedCount);
  }

  private static StateCondition settled(String name, JsonElement value) {
    JsonObject settle = object(name, value);

    return new StateCondition.Settled(positiveTicks(name, integer(name, settle, FIELD_TICKS)));
  }

  private static long positiveTicks(String name, long ticks) {
    if (ticks <= 0) {
      throw new InvalidParameterException(
          "Condition " + name + " needs a tick count greater than zero.");
    }

    return ticks;
  }

  private static JsonObject object(String name, JsonElement value) {
    if (!value.isJsonObject()) {
      throw new InvalidParameterException("Condition " + name + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  private static String string(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new InvalidParameterException("Condition " + name + " must be a string.");
    }

    return value.getAsString();
  }

  private static String nonBlankString(String name, JsonElement value) {
    String string = string(name, value);
    if (string.isBlank()) {
      throw new InvalidParameterException("Condition " + name + " must not be blank.");
    }

    return string;
  }

  private static boolean bool(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new InvalidParameterException("Condition " + name + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  private static Number number(String name, JsonElement value) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new InvalidParameterException("Condition " + name + " must be a number.");
    }

    return value.getAsNumber();
  }

  private static long wholeNumber(String name, JsonElement value) {
    double number = number(name, value).doubleValue();
    long whole = (long) number;
    if (whole != number) {
      throw new InvalidParameterException("Condition " + name + " must be a whole number.");
    }

    return whole;
  }

  private static double coordinate(String name, JsonObject center, String field) {
    JsonElement value = center.get(field);
    if (value == null) {
      throw new InvalidParameterException("Condition " + name + " needs the field " + field + ".");
    }

    return number(name + "." + field, value).doubleValue();
  }

  private static long integer(String name, JsonObject target, String field) {
    JsonElement value = target.get(field);
    if (value == null) {
      throw new InvalidParameterException("Condition " + name + " needs the field " + field + ".");
    }

    return wholeNumber(name + "." + field, value);
  }

  private static String optionalString(String name, JsonObject target, String field) {
    JsonElement value = target.get(field);
    if (value == null || value.isJsonNull()) {
      return null;
    }

    return string(name + "." + field, value);
  }
}
