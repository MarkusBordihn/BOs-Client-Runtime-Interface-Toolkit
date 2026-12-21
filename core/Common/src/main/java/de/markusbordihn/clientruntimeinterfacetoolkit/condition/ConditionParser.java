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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitAreaField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitBlockStateField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitChatMessageField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitDayTimeField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitEntityField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitItemCountField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitItemSlotField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitLayoutField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitPlayerEffectField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitPlayerShoulderField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitRotationField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitSettleField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitTargetBlockField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitWidgetField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionEventName;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class ConditionParser {

  public static final String PARAM_ALL = "all";
  public static final String PARAM_ANY = "any";

  private static final String FIELD_ENABLED = WaitWidgetField.ENABLED.wireName();
  private static final String FIELD_RADIUS = WaitAreaField.RADIUS.wireName();
  private static final String FIELD_YAW = WaitRotationField.YAW.wireName();
  private static final String FIELD_PITCH = WaitRotationField.PITCH.wireName();
  private static final String FIELD_TOLERANCE = WaitRotationField.TOLERANCE.wireName();
  private static final double MAX_PITCH = 90.0;
  private static final double DEFAULT_ROTATION_TOLERANCE = 1.0;
  private static final double MAX_ROTATION_TOLERANCE = 180.0;
  private static final String FIELD_BLOCK_ID = WaitTargetBlockField.ID.wireName();
  private static final String FIELD_BLOCK_POSITION = WaitTargetBlockField.POSITION.wireName();
  private static final String FIELD_BLOCK_STATE_POSITION = WaitBlockStateField.POSITION.wireName();
  private static final String FIELD_BLOCK_STATE_ID = WaitBlockStateField.ID.wireName();
  private static final String FIELD_PROPERTIES = WaitBlockStateField.PROPERTIES.wireName();
  private static final String FIELD_SLOT = WaitItemSlotField.SLOT.wireName();
  private static final String FIELD_ITEM = WaitItemSlotField.ITEM.wireName();
  private static final String FIELD_COUNT = WaitItemSlotField.COUNT.wireName();
  private static final String FIELD_COUNTED_ITEM = WaitItemCountField.ITEM.wireName();
  private static final String FIELD_AT_LEAST = WaitItemCountField.AT_LEAST.wireName();
  private static final String FIELD_ENTITY_TYPE = WaitEntityField.TYPE.wireName();
  private static final String FIELD_ENTITY_UUID = WaitEntityField.UUID.wireName();
  private static final String FIELD_ENTITY_RADIUS = WaitEntityField.RADIUS.wireName();
  private static final String FIELD_ENTITY_ON_FIRE = WaitEntityField.ON_FIRE.wireName();
  private static final String FIELD_ENTITY_VEHICLE = WaitEntityField.VEHICLE.wireName();
  private static final String FIELD_ENTITY_PRESENT = WaitEntityField.PRESENT.wireName();
  private static final int NEAREST_ENTITY_ONLY = 1;
  private static final String FIELD_CHAT_CONTAINS = WaitChatMessageField.CONTAINS.wireName();
  private static final String FIELD_CHAT_PATTERN = WaitChatMessageField.PATTERN.wireName();
  private static final String FIELD_CHAT_OVERLAY = WaitChatMessageField.OVERLAY.wireName();
  private static final int MAX_CHAT_PATTERN_LENGTH = 256;
  private static final String FIELD_EFFECT = WaitPlayerEffectField.EFFECT.wireName();
  private static final String FIELD_EFFECT_PRESENT = WaitPlayerEffectField.PRESENT.wireName();
  private static final String FIELD_SHOULDER_TYPE = WaitPlayerShoulderField.TYPE.wireName();
  private static final String FIELD_SHOULDER_PRESENT =
      WaitPlayerShoulderField.PRESENT.wireName();
  private static final String FIELD_TICKS = WaitSettleField.TICKS.wireName();
  private static final String FIELD_CHECKS = WaitLayoutField.CHECKS.wireName();
  private static final String FIELD_IGNORE = WaitLayoutField.IGNORE.wireName();
  private static final int MAX_DESTROY_STAGE = 9;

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
    WaitConditionField field = WireNamed.fromWireName(WaitConditionField.class, name);
    if (field == null) {
      throw new InvalidParameterException(
          "Unknown condition " + name + ", expected one of " + CONDITION_NAMES + ".");
    }
    String subject = "Condition " + name;

    return switch (field) {
      case SEQUENCE_ABOVE ->
          new StateCondition.SequenceAbove(Parameters.wholeNumberOf(subject, value));
      case SCREEN -> new StateCondition.ScreenIs(nonBlankString(subject, value));
      case SCREEN_NOT -> new StateCondition.ScreenNot(nonBlankString(subject, value));
      case SCREEN_INSTANCE_OF ->
          new StateCondition.ScreenInstanceOf(nonBlankString(subject, value));
      case WORLD_LOADED -> new StateCondition.WorldLoaded(Parameters.flagOf(subject, value));
      case RESOURCES_LOADED ->
          new StateCondition.ResourcesLoaded(Parameters.flagOf(subject, value));
      case CHUNKS_RENDERED -> new StateCondition.ChunksRendered(Parameters.flagOf(subject, value));
      case PLAYER_AVAILABLE ->
          new StateCondition.PlayerAvailable(Parameters.flagOf(subject, value));
      case POSITION_WITHIN -> positionWithin(subject, value);
      case MOVED_BEYOND -> movedBeyond(subject, value);
      case ROTATION_WITHIN -> rotationWithin(subject, value);
      case HEALTH_AT_LEAST ->
          new StateCondition.HealthAtLeast((float) Parameters.numberOf(subject, value));
      case AIR_AT_LEAST -> airAtLeast(subject, value);
      case ON_GROUND -> new StateCondition.OnGround(Parameters.flagOf(subject, value));
      case PLAYER_STILL ->
          new StateCondition.PlayerStill(
              positiveTicks(subject, Parameters.wholeNumberOf(subject, value)), 0L);
      case PLAYER_ON_FIRE -> new StateCondition.PlayerOnFire(Parameters.flagOf(subject, value));
      case PLAYER_EFFECT -> playerEffect(subject, value);
      case PLAYER_SHOULDER -> playerShoulder(subject, value);
      case WIDGET_PRESENT -> widgetPresent(subject, value);
      case LAYOUT_CLEAN -> layoutClean(subject, value);
      case EVENT_RECEIVED -> eventReceived(subject, value);
      case CHAT_MESSAGE -> chatMessage(subject, value);
      case DIMENSION -> new StateCondition.DimensionIs(Parameters.stringOf(subject, value));
      case HOTBAR_SLOT -> hotbarSlot(subject, value);
      case TARGET_BLOCK -> targetBlock(subject, value);
      case TARGET_KIND -> targetKind(subject, value);
      case BLOCK_STATE -> blockState(subject, value);
      case DAY_TIME_WITHIN -> dayTimeWithin(subject, value);
      case ITEM_IN_SLOT -> itemInSlot(subject, value);
      case ITEM_COUNT -> itemCount(subject, value);
      case ENTITY_PRESENT -> entityPresent(subject, value);
      case TICKS_ELAPSED ->
          new StateCondition.TicksElapsed(
              positiveTicks(subject, Parameters.wholeNumberOf(subject, value)));
      case SETTLED -> settled(subject, value);
      case DESTROY_STAGE_AT_LEAST -> destroyStageAtLeast(subject, value);
      case NOT -> not(name, value);
    };
  }

  private static StateCondition airAtLeast(String subject, JsonElement value) {
    long airTicks = Parameters.wholeNumberOf(subject, value);
    if (airTicks < 0L || airTicks > Integer.MAX_VALUE) {
      throw new InvalidParameterException(
          subject + " must be between 0 and " + Integer.MAX_VALUE + ".");
    }

    return new StateCondition.AirAtLeast((int) airTicks);
  }

  private static StateCondition destroyStageAtLeast(String subject, JsonElement value) {
    long stage = Parameters.wholeNumberOf(subject, value);
    if (stage < 0L || stage > MAX_DESTROY_STAGE) {
      throw new InvalidParameterException(
          subject + " must be between 0 and " + MAX_DESTROY_STAGE + ".");
    }

    return new StateCondition.DestroyStageAtLeast((int) stage);
  }

  private static StateCondition not(String name, JsonElement value) {
    StateCondition negated = condition(name, value);
    if (negated instanceof StateCondition.Not || negated.requiresObservation()) {
      throw new InvalidParameterException(
          "Condition "
              + name
              + " takes neither another "
              + name
              + " nor a condition that assert.state rejects.");
    }

    return new StateCondition.Not(negated);
  }

  private static StateCondition positionWithin(String subject, JsonElement value) {
    double radius =
        Parameters.requiredNumberField(subject, Parameters.objectOf(subject, value), FIELD_RADIUS);
    if (radius <= 0.0) {
      throw new InvalidParameterException(
          subject + " needs a " + FIELD_RADIUS + " greater than zero.");
    }

    return new StateCondition.PositionWithin(Parameters.positionOf(subject, value), radius);
  }

  private static StateCondition movedBeyond(String subject, JsonElement value) {
    double distance = Parameters.numberOf(subject, value);
    if (distance <= 0.0) {
      throw new InvalidParameterException(subject + " must be greater than zero.");
    }

    return new StateCondition.MovedBeyond(distance, null);
  }

  private static StateCondition rotationWithin(String subject, JsonElement value) {
    JsonObject rotation = Parameters.objectOf(subject, value);
    double yaw = Parameters.requiredNumberField(subject, rotation, FIELD_YAW);
    double pitch = Parameters.requiredNumberField(subject, rotation, FIELD_PITCH);
    if (pitch < -MAX_PITCH || pitch > MAX_PITCH) {
      throw new InvalidParameterException(
          subject + "." + FIELD_PITCH + " must be between -90 and 90.");
    }
    double tolerance = DEFAULT_ROTATION_TOLERANCE;
    if (!Parameters.isAbsent(rotation, FIELD_TOLERANCE)) {
      tolerance = Parameters.requiredNumberField(subject, rotation, FIELD_TOLERANCE);
    }
    if (tolerance <= 0.0 || tolerance > MAX_ROTATION_TOLERANCE) {
      throw new InvalidParameterException(
          subject
              + "."
              + FIELD_TOLERANCE
              + " must be greater than zero and at most "
              + (int) MAX_ROTATION_TOLERANCE
              + ".");
    }

    return new StateCondition.RotationWithin(
        new RotationSnapshot((float) yaw, (float) pitch), (float) tolerance);
  }

  private static StateCondition targetKind(String subject, JsonElement value) {
    TargetKind kind = WireNamed.fromWireName(TargetKind.class, Parameters.stringOf(subject, value));
    if (kind == null) {
      throw new InvalidParameterException(
          subject + " must be one of " + WireNamed.wireNames(TargetKind.class) + ".");
    }

    return new StateCondition.TargetKindIs(kind);
  }

  private static StateCondition widgetPresent(String subject, JsonElement value) {
    JsonObject widget = Parameters.objectOf(subject, value);
    WidgetTarget target = ActionParser.widgetTarget(widget);
    if (Parameters.isAbsent(widget, FIELD_ENABLED)) {
      return new StateCondition.WidgetPresent(target, null);
    }

    if (target instanceof WidgetTarget.BySlot) {
      throw new InvalidParameterException(
          subject + "." + FIELD_ENABLED + " is not allowed together with a slot.");
    }

    return new StateCondition.WidgetPresent(
        target, Parameters.flagOf(subject + "." + FIELD_ENABLED, widget.get(FIELD_ENABLED)));
  }

  private static StateCondition layoutClean(String subject, JsonElement value) {
    JsonObject layout = Parameters.objectOf(subject, value);
    if (Parameters.isAbsent(layout, FIELD_CHECKS)) {
      return new StateCondition.LayoutClean(
          EnumSet.allOf(LayoutCheck.class), ignoredWidgetIds(subject, layout));
    }
    Set<LayoutCheck> checks = EnumSet.noneOf(LayoutCheck.class);
    for (String check : strings(subject + "." + FIELD_CHECKS, layout.get(FIELD_CHECKS))) {
      LayoutCheck layoutCheck = WireNamed.fromWireName(LayoutCheck.class, check);
      if (layoutCheck == null) {
        throw new InvalidParameterException(
            subject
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
          subject
              + "."
              + FIELD_CHECKS
              + " must name at least one check; leave it out to run all of them.");
    }

    return new StateCondition.LayoutClean(checks, ignoredWidgetIds(subject, layout));
  }

  private static Set<String> ignoredWidgetIds(String subject, JsonObject layout) {
    return new HashSet<>(strings(subject + "." + FIELD_IGNORE, layout.get(FIELD_IGNORE)));
  }

  private static List<String> strings(String subject, JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return List.of();
    }

    if (!value.isJsonArray()) {
      throw new InvalidParameterException(subject + " must be an array of strings.");
    }

    List<String> strings = new ArrayList<>(value.getAsJsonArray().size());
    for (JsonElement entry : value.getAsJsonArray()) {
      strings.add(Parameters.stringOf(subject, entry));
    }

    return strings;
  }

  private static StateCondition eventReceived(String subject, JsonElement value) {
    String wireName = Parameters.stringOf(subject, value);
    EventFamily family = WireNamed.fromWireName(EventFamily.class, wireName);
    if (family != null) {
      return StateCondition.EventReceived.of(EventName.of(family));
    }

    EventName event = WireNamed.fromWireName(EventName.class, wireName);
    if (event != null) {
      return StateCondition.EventReceived.of(Set.of(event));
    }

    if (!ExtensionEventName.isWellFormed(wireName)) {
      throw new InvalidParameterException(
          subject
              + " must name one of "
              + WireNamed.wireNames(EventFamily.class)
              + ", one of "
              + WireNamed.wireNames(EventName.class)
              + " or an event an extension declares.");
    }

    return new StateCondition.EventReceived(Set.of(wireName));
  }

  private static StateCondition chatMessage(String subject, JsonElement value) {
    JsonObject message = Parameters.objectOf(subject, value);
    String contains = Parameters.optionalStringField(subject, message, FIELD_CHAT_CONTAINS);
    String pattern = Parameters.optionalStringField(subject, message, FIELD_CHAT_PATTERN);
    if ((contains == null) == (pattern == null)) {
      throw new InvalidParameterException(
          subject
              + " needs exactly one of "
              + FIELD_CHAT_CONTAINS
              + " and "
              + FIELD_CHAT_PATTERN
              + ".");
    }
    if (contains != null && contains.isBlank()) {
      throw new InvalidParameterException(
          subject + "." + FIELD_CHAT_CONTAINS + " must not be blank.");
    }
    if (pattern != null) {
      requireValidPattern(subject + "." + FIELD_CHAT_PATTERN, pattern);
    }
    return new StateCondition.ChatMessageReceived(
        contains, pattern, optionalFlagField(subject, message, FIELD_CHAT_OVERLAY));
  }

  private static void requireValidPattern(String subject, String pattern) {
    if (pattern.isEmpty() || pattern.length() > MAX_CHAT_PATTERN_LENGTH) {
      throw new InvalidParameterException(
          subject + " must have 1 to " + MAX_CHAT_PATTERN_LENGTH + " characters.");
    }
    try {
      Pattern.compile(pattern);
    } catch (PatternSyntaxException e) {
      throw new InvalidParameterException(
          subject + " is no valid regular expression: " + e.getDescription() + ".");
    }
  }

  private static StateCondition hotbarSlot(String subject, JsonElement value) {
    long slot = Parameters.wholeNumberOf(subject, value);
    if (slot < 0 || slot >= HotbarSnapshot.SLOT_COUNT) {
      throw new InvalidParameterException(
          subject + " must name a slot between 0 and " + (HotbarSnapshot.SLOT_COUNT - 1) + ".");
    }

    return new StateCondition.HotbarSlotIs((int) slot);
  }

  private static StateCondition targetBlock(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);
    String id = Parameters.optionalStringField(subject, target, FIELD_BLOCK_ID);
    if (Parameters.isAbsent(target, FIELD_BLOCK_POSITION)) {
      if (id == null) {
        throw new InvalidParameterException(
            subject + " needs " + FIELD_BLOCK_ID + " or " + FIELD_BLOCK_POSITION + ".");
      }

      return new StateCondition.TargetBlockIs(id, null);
    }

    return new StateCondition.TargetBlockIs(
        id,
        Parameters.blockPositionOf(
            subject + "." + FIELD_BLOCK_POSITION, target.get(FIELD_BLOCK_POSITION)));
  }

  private static StateCondition blockState(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);
    if (Parameters.isAbsent(target, FIELD_BLOCK_STATE_POSITION)) {
      throw new InvalidParameterException(
          subject + " needs the field " + FIELD_BLOCK_STATE_POSITION + ".");
    }

    return new StateCondition.BlockStateIs(
        Parameters.blockPositionOf(
            subject + "." + FIELD_BLOCK_STATE_POSITION, target.get(FIELD_BLOCK_STATE_POSITION)),
        Parameters.optionalStringField(subject, target, FIELD_BLOCK_STATE_ID),
        properties(subject + "." + FIELD_PROPERTIES, target.get(FIELD_PROPERTIES)));
  }

  private static Map<String, String> properties(String subject, JsonElement value) {
    if (value == null || value.isJsonNull()) {
      return Map.of();
    }

    Map<String, String> properties = new HashMap<>();
    for (Map.Entry<String, JsonElement> property : Parameters.objectOf(subject, value).entrySet()) {
      String field = subject + "." + property.getKey();
      properties.put(property.getKey(), propertyValue(field, property.getValue()));
    }

    return properties;
  }

  private static String propertyValue(String subject, JsonElement value) {
    if (!value.isJsonPrimitive()) {
      throw new InvalidParameterException(
          subject + " must be a string, a boolean or a whole number.");
    }

    return value.getAsString();
  }

  private static StateCondition dayTimeWithin(String subject, JsonElement value) {
    JsonObject range = Parameters.objectOf(subject, value);

    return new StateCondition.DayTimeWithin(
        dayTime(subject, range, WaitDayTimeField.FROM.wireName()),
        dayTime(subject, range, WaitDayTimeField.TO.wireName()));
  }

  private static long dayTime(String subject, JsonObject range, String field) {
    return Parameters.requiredBoundedIntField(
        subject, range, field, 0, (int) WorldSnapshot.TICKS_PER_DAY - 1);
  }

  private static StateCondition itemInSlot(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);
    int slot =
        Parameters.requiredBoundedIntField(
            subject,
            target,
            FIELD_SLOT,
            InventorySnapshot.CURSOR_SLOT,
            InventorySnapshot.SLOT_COUNT - 1);
    String item = requiredItem(subject, target, FIELD_ITEM);
    if (Parameters.isAbsent(target, FIELD_COUNT)) {
      return new StateCondition.ItemInSlot(slot, item, null);
    }

    return new StateCondition.ItemInSlot(
        slot,
        item,
        Parameters.requiredBoundedIntField(subject, target, FIELD_COUNT, 0, Integer.MAX_VALUE));
  }

  private static StateCondition itemCount(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);

    return new StateCondition.ItemCount(
        requiredItem(subject, target, FIELD_COUNTED_ITEM),
        Parameters.requiredBoundedIntField(subject, target, FIELD_AT_LEAST, 0, Integer.MAX_VALUE));
  }

  private static String requiredItem(String subject, JsonObject target, String field) {
    return nonBlankString(subject + "." + field, Parameters.requiredField(subject, target, field));
  }

  private static StateCondition entityPresent(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);
    EntityQuery query =
        new EntityQuery(
            Parameters.optionalBoundedIntField(
                subject,
                target,
                FIELD_ENTITY_RADIUS,
                EntityQuery.DEFAULT_RADIUS,
                1,
                EntityQuery.MAXIMUM_RADIUS),
            optionalNonBlankStringField(subject, target, FIELD_ENTITY_TYPE),
            Objects.toString(
                Parameters.optionalUuidField(subject, target, FIELD_ENTITY_UUID), null),
            NEAREST_ENTITY_ONLY,
            optionalFlagField(subject, target, FIELD_ENTITY_ON_FIRE),
            Objects.toString(
                Parameters.optionalUuidField(subject, target, FIELD_ENTITY_VEHICLE), null));

    return new StateCondition.EntityPresent(
        query, presentFlag(subject, target, FIELD_ENTITY_PRESENT));
  }

  private static StateCondition playerEffect(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);

    return new StateCondition.PlayerEffect(
        nonBlankString(
            subject + "." + FIELD_EFFECT, Parameters.requiredField(subject, target, FIELD_EFFECT)),
        presentFlag(subject, target, FIELD_EFFECT_PRESENT));
  }

  private static StateCondition playerShoulder(String subject, JsonElement value) {
    JsonObject target = Parameters.objectOf(subject, value);

    return new StateCondition.PlayerShoulder(
        optionalNonBlankStringField(subject, target, FIELD_SHOULDER_TYPE),
        presentFlag(subject, target, FIELD_SHOULDER_PRESENT));
  }

  private static String optionalNonBlankStringField(
      String subject, JsonObject target, String field) {
    String text = Parameters.optionalStringField(subject, target, field);
    if (text != null && text.isBlank()) {
      throw new InvalidParameterException(subject + "." + field + " must not be blank.");
    }

    return text;
  }

  private static Boolean optionalFlagField(String subject, JsonObject target, String field) {
    if (Parameters.isAbsent(target, field)) {
      return null;
    }

    return Parameters.flagOf(subject + "." + field, target.get(field));
  }

  private static boolean presentFlag(String subject, JsonObject target, String field) {
    return !Boolean.FALSE.equals(optionalFlagField(subject, target, field));
  }

  private static StateCondition settled(String subject, JsonElement value) {
    long ticks =
        Parameters.requiredWholeNumberField(
            subject, Parameters.objectOf(subject, value), FIELD_TICKS);

    return new StateCondition.Settled(positiveTicks(subject, ticks));
  }

  private static long positiveTicks(String subject, long ticks) {
    if (ticks <= 0) {
      throw new InvalidParameterException(subject + " needs a tick count greater than zero.");
    }

    return ticks;
  }

  private static String nonBlankString(String subject, JsonElement value) {
    String string = Parameters.stringOf(subject, value);
    if (string.isBlank()) {
      throw new InvalidParameterException(subject + " must not be blank.");
    }

    return string;
  }
}
