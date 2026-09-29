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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutIssue;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class ConditionEvaluator {

  private static final int MAXIMUM_DESCRIBED_LAYOUT_ISSUES = 20;

  private ConditionEvaluator() {}

  public static boolean satisfied(
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents,
      ConditionContext context) {
    for (StateCondition condition : conditions.conditions()) {
      boolean matched = matches(condition, snapshot, gui, receivedEvents, context);
      if (matched != conditions.requireAll()) {
        return matched;
      }
    }

    return conditions.requireAll();
  }

  public static List<ConditionOutcome> inspect(
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents,
      ConditionContext context) {
    List<ConditionOutcome> outcomes = new ArrayList<>(conditions.conditions().size());
    for (StateCondition condition : conditions.conditions()) {
      outcomes.add(outcome(condition, snapshot, gui, receivedEvents, context));
    }

    return List.copyOf(outcomes);
  }

  private static ConditionOutcome outcome(
      StateCondition condition,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents,
      ConditionContext context) {
    boolean matched = matches(condition, snapshot, gui, receivedEvents, context);
    if (condition instanceof StateCondition.SequenceAbove sequenceAbove) {
      return new ConditionOutcome(
          WaitConditionField.SEQUENCE_ABOVE.wireName(),
          "above " + sequenceAbove.sequence(),
          Long.toString(snapshot.sequence()),
          matched);
    }
    if (condition instanceof StateCondition.ScreenIs screenIs) {
      return new ConditionOutcome(
          WaitConditionField.SCREEN.wireName(),
          screenIs.id(),
          StateCondition.ScreenIs.describe(snapshot.screen()),
          matched);
    }
    if (condition instanceof StateCondition.ScreenNot screenNot) {
      return new ConditionOutcome(
          WaitConditionField.SCREEN_NOT.wireName(),
          "not " + screenNot.id(),
          StateCondition.ScreenIs.describe(snapshot.screen()),
          matched);
    }
    if (condition instanceof StateCondition.WorldLoaded worldLoaded) {
      return new ConditionOutcome(
          WaitConditionField.WORLD_LOADED.wireName(),
          Boolean.toString(worldLoaded.loaded()),
          Boolean.toString(snapshot.connectionMode().hasWorld()),
          matched);
    }
    if (condition instanceof StateCondition.ResourcesLoaded resourcesLoaded) {
      return new ConditionOutcome(
          WaitConditionField.RESOURCES_LOADED.wireName(),
          Boolean.toString(resourcesLoaded.loaded()),
          Boolean.toString(resourcesLoaded(snapshot)),
          matched);
    }
    if (condition instanceof StateCondition.PlayerAvailable playerAvailable) {
      return new ConditionOutcome(
          WaitConditionField.PLAYER_AVAILABLE.wireName(),
          Boolean.toString(playerAvailable.available()),
          Boolean.toString(snapshot.playerAvailable()),
          matched);
    }
    if (condition instanceof StateCondition.PositionWithin positionWithin) {
      return new ConditionOutcome(
          WaitConditionField.POSITION_WITHIN.wireName(),
          describePosition(positionWithin.center()) + " within " + positionWithin.radius(),
          snapshot.playerAvailable()
              ? describePosition(snapshot.player().position())
              : ConditionOutcome.UNKNOWN,
          matched);
    }
    if (condition instanceof StateCondition.HealthAtLeast healthAtLeast) {
      return new ConditionOutcome(
          WaitConditionField.HEALTH_AT_LEAST.wireName(),
          "at least " + describeHealth(healthAtLeast.health()),
          snapshot.playerAvailable()
              ? describeHealth(snapshot.player().vitals().health())
              : ConditionOutcome.UNKNOWN,
          matched);
    }
    if (condition instanceof StateCondition.WidgetPresent widgetPresent) {
      return new ConditionOutcome(
          WaitConditionField.WIDGET_PRESENT.wireName(),
          describeWidget(widgetPresent),
          describeWidgets(gui, matched),
          matched);
    }
    if (condition instanceof StateCondition.LayoutClean layoutClean) {
      return new ConditionOutcome(
          WaitConditionField.LAYOUT_CLEAN.wireName(),
          ConditionOutcome.NONE,
          gui == null ? ConditionOutcome.UNKNOWN : describeLayout(layoutClean, gui),
          matched);
    }
    if (condition instanceof StateCondition.EventReceived eventReceived) {
      return new ConditionOutcome(
          WaitConditionField.EVENT_RECEIVED.wireName(),
          describeEvents(eventReceived.events()),
          describeEvents(receivedEvents),
          matched);
    }
    if (condition instanceof StateCondition.DimensionIs dimensionIs) {
      return new ConditionOutcome(
          WaitConditionField.DIMENSION.wireName(),
          dimensionIs.id(),
          snapshot.world() == null ? ConditionOutcome.UNKNOWN : snapshot.world().dimension(),
          matched);
    }
    if (condition instanceof StateCondition.HotbarSlotIs hotbarSlotIs) {
      return new ConditionOutcome(
          WaitConditionField.HOTBAR_SLOT.wireName(),
          Integer.toString(hotbarSlotIs.slot()),
          snapshot.hotbar() == null
              ? ConditionOutcome.UNKNOWN
              : Integer.toString(snapshot.hotbar().selectedSlot()),
          matched);
    }
    if (condition instanceof StateCondition.TargetBlockIs targetBlockIs) {
      return new ConditionOutcome(
          WaitConditionField.TARGET_BLOCK.wireName(),
          describeTargetBlock(targetBlockIs.id(), targetBlockIs.position()),
          describeTarget(snapshot.target()),
          matched);
    }
    if (condition instanceof StateCondition.BlockStateIs blockStateIs) {
      return new ConditionOutcome(
          WaitConditionField.BLOCK_STATE.wireName(),
          describeExpectedBlock(blockStateIs),
          describeBlock(context.blocks().get(blockStateIs.position())),
          matched);
    }
    if (condition instanceof StateCondition.DayTimeWithin dayTimeWithin) {
      return new ConditionOutcome(
          WaitConditionField.DAY_TIME_WITHIN.wireName(),
          dayTimeWithin.fromTick() + " to " + dayTimeWithin.toTick(),
          snapshot.world() == null
              ? ConditionOutcome.UNKNOWN
              : Long.toString(dayTimeOf(snapshot.world())),
          matched);
    }
    if (condition instanceof StateCondition.ItemInSlot itemInSlot) {
      return new ConditionOutcome(
          WaitConditionField.ITEM_IN_SLOT.wireName(),
          describeExpectedItem(itemInSlot),
          describeItem(stackOf(itemInSlot.slot(), snapshot)),
          matched);
    }
    if (condition instanceof StateCondition.Settled settled) {
      return new ConditionOutcome(
          WaitConditionField.SETTLED.wireName(),
          settled.ticks() + " ticks",
          (snapshot.sequence() - context.screenStableSince())
              + " ticks with "
              + context.clientQueueDepth()
              + " queued tasks",
          matched);
    }

    throw new IllegalStateException("Unknown condition: " + condition);
  }

  private static String describePosition(PositionSnapshot position) {
    return String.format(Locale.ROOT, "%.2f %.2f %.2f", position.x(), position.y(), position.z());
  }

  private static String describeHealth(float health) {
    return String.format(Locale.ROOT, "%.2f", health);
  }

  private static String describeWidget(StateCondition.WidgetPresent widgetPresent) {
    String description = describeWidgetTarget(widgetPresent.target());
    if (widgetPresent.enabled() == null) {
      return description;
    }

    return description + (widgetPresent.enabled() ? ", enabled" : ", disabled");
  }

  private static String describeWidgetTarget(WidgetTarget target) {
    if (target instanceof WidgetTarget.ById byId) {
      return "id " + byId.id();
    }
    if (target instanceof WidgetTarget.ByText byText) {
      return "text " + byText.text() + describeIndex(byText.index());
    }
    if (target instanceof WidgetTarget.ByTranslationKey byTranslationKey) {
      return "translationKey "
          + byTranslationKey.translationKey()
          + describeIndex(byTranslationKey.index());
    }
    if (target instanceof WidgetTarget.BySlot bySlot) {
      return "slot " + bySlot.slot();
    }
    WidgetTarget.ByPosition byPosition = (WidgetTarget.ByPosition) target;

    return String.format(Locale.ROOT, "position %.1f,%.1f", byPosition.x(), byPosition.y());
  }

  private static String describeIndex(int index) {
    return index == WidgetTarget.NO_INDEX ? "" : " at index " + index;
  }

  private static String describeWidgets(GuiSnapshot gui, boolean matched) {
    if (gui == null) {
      return ConditionOutcome.UNKNOWN;
    }
    if (matched) {
      return "present";
    }
    int visible = 0;
    for (WidgetDescriptor widget : gui.widgets()) {
      if (widget.visible()) {
        visible++;
      }
    }

    return "absent among " + visible + " visible widgets";
  }

  private static String describeLayout(StateCondition.LayoutClean layoutClean, GuiSnapshot gui) {
    StringBuilder description =
        new StringBuilder(describeLayoutIssues(LayoutInspection.inspect(layoutClean, gui)));
    if (gui.truncated()) {
      description
          .append("\nonly the first ")
          .append(gui.widgets().size())
          .append(" widgets checked");
    }
    List<String> unmatchedIgnoredWidgetIds =
        LayoutInspection.unmatchedIgnoredWidgetIds(layoutClean, gui);
    if (!unmatchedIgnoredWidgetIds.isEmpty()) {
      description
          .append("\nignore matches no widget: ")
          .append(String.join(", ", unmatchedIgnoredWidgetIds));
    }

    return description.toString();
  }

  private static String describeLayoutIssues(List<LayoutIssue> issues) {
    if (issues.isEmpty()) {
      return ConditionOutcome.NONE;
    }
    StringBuilder description = new StringBuilder(64 * issues.size());
    int described = Math.min(issues.size(), MAXIMUM_DESCRIBED_LAYOUT_ISSUES);
    for (int i = 0; i < described; i++) {
      if (i > 0) {
        description.append('\n');
      }
      description.append(describeLayoutIssue(issues.get(i)));
    }
    if (issues.size() > described) {
      description.append("\nand ").append(issues.size() - described).append(" more");
    }

    return description.toString();
  }

  private static String describeLayoutIssue(LayoutIssue issue) {
    String description = issue.check().wireName() + " " + describeLayoutWidget(issue.widget());

    return issue.otherWidget() == null
        ? description
        : description + " with " + describeLayoutWidget(issue.otherWidget());
  }

  private static String describeLayoutWidget(WidgetDescriptor widget) {
    WidgetBounds bounds = widget.bounds();
    String description =
        widget.id()
            + " at "
            + bounds.x()
            + ","
            + bounds.y()
            + " "
            + bounds.width()
            + "x"
            + bounds.height();
    if (widget.text() == null || widget.text().isEmpty()) {
      return description + " [" + simpleClassName(widget) + "]";
    }

    return description + " \"" + widget.text().replaceAll("\\p{Cntrl}", " ") + "\"";
  }

  private static String simpleClassName(WidgetDescriptor widget) {
    String className = widget.className();
    if (className == null || className.isEmpty()) {
      return widget.role().wireName();
    }

    return className.substring(
        Math.max(className.lastIndexOf('.'), className.lastIndexOf('$')) + 1);
  }

  private static String describeEvents(Set<EventName> events) {
    if (events.isEmpty()) {
      return ConditionOutcome.NONE;
    }

    return events.stream().map(EventName::wireName).sorted().collect(Collectors.joining(", "));
  }

  private static boolean matches(
      StateCondition condition,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<EventName> receivedEvents,
      ConditionContext context) {
    if (condition instanceof StateCondition.SequenceAbove sequenceAbove) {
      return snapshot.sequence() > sequenceAbove.sequence();
    }
    if (condition instanceof StateCondition.ScreenIs screenIs) {
      return screenIs.matches(snapshot.screen());
    }
    if (condition instanceof StateCondition.ScreenNot screenNot) {
      return screenNot.matches(snapshot.screen());
    }
    if (condition instanceof StateCondition.WorldLoaded worldLoaded) {
      return snapshot.connectionMode().hasWorld() == worldLoaded.loaded();
    }
    if (condition instanceof StateCondition.ResourcesLoaded resourcesLoaded) {
      return resourcesLoaded(snapshot) == resourcesLoaded.loaded();
    }
    if (condition instanceof StateCondition.PlayerAvailable playerAvailable) {
      return snapshot.playerAvailable() == playerAvailable.available();
    }
    if (condition instanceof StateCondition.PositionWithin positionWithin) {
      return snapshot.playerAvailable() && within(positionWithin, snapshot.player().position());
    }
    if (condition instanceof StateCondition.HealthAtLeast healthAtLeast) {
      return snapshot.playerAvailable()
          && snapshot.player().vitals().health() >= healthAtLeast.health();
    }
    if (condition instanceof StateCondition.WidgetPresent widgetPresent) {
      return widgetMatches(widgetPresent, gui);
    }
    if (condition instanceof StateCondition.LayoutClean layoutClean) {
      return gui != null && LayoutInspection.inspect(layoutClean, gui).isEmpty();
    }
    if (condition instanceof StateCondition.EventReceived eventReceived) {
      return !Collections.disjoint(receivedEvents, eventReceived.events());
    }
    if (condition instanceof StateCondition.DimensionIs dimensionIs) {
      return snapshot.world() != null && dimensionIs.id().equals(snapshot.world().dimension());
    }
    if (condition instanceof StateCondition.HotbarSlotIs hotbarSlotIs) {
      return snapshot.hotbar() != null && snapshot.hotbar().selectedSlot() == hotbarSlotIs.slot();
    }
    if (condition instanceof StateCondition.TargetBlockIs targetBlockIs) {
      return targetMatches(targetBlockIs, snapshot.target());
    }
    if (condition instanceof StateCondition.BlockStateIs blockStateIs) {
      return blockStateIs.matches(context.blocks().get(blockStateIs.position()));
    }
    if (condition instanceof StateCondition.DayTimeWithin dayTimeWithin) {
      return snapshot.world() != null && withinDay(dayTimeWithin, dayTimeOf(snapshot.world()));
    }
    if (condition instanceof StateCondition.ItemInSlot itemInSlot) {
      return itemMatches(itemInSlot, stackOf(itemInSlot.slot(), snapshot));
    }
    if (condition instanceof StateCondition.Settled settled) {
      return context.clientQueueDepth() == 0
          && snapshot.sequence() - context.screenStableSince() >= settled.ticks();
    }
    if (condition instanceof StateCondition.TicksElapsed) {
      throw new IllegalStateException(
          "A ticksElapsed condition is rewritten into a sequence when the wait is submitted.");
    }

    throw new IllegalStateException("Unknown condition: " + condition);
  }

  // The snapshot before the first capture claims no loading overlay while the client still loads.
  private static boolean resourcesLoaded(RuntimeSnapshot snapshot) {
    return snapshot.sequence() > 0 && !snapshot.screen().loadingOverlay();
  }

  private static boolean targetMatches(
      StateCondition.TargetBlockIs targetBlockIs, TargetSnapshot target) {
    if (!(target instanceof TargetSnapshot.Block block)) {
      return false;
    }
    if (targetBlockIs.id() != null && !targetBlockIs.id().equals(block.id())) {
      return false;
    }

    return targetBlockIs.position() == null || targetBlockIs.position().equals(block.position());
  }

  private static boolean withinDay(StateCondition.DayTimeWithin dayTimeWithin, long dayTime) {
    if (dayTimeWithin.wrapsAroundMidnight()) {
      return dayTime >= dayTimeWithin.fromTick() || dayTime <= dayTimeWithin.toTick();
    }

    return dayTime >= dayTimeWithin.fromTick() && dayTime <= dayTimeWithin.toTick();
  }

  private static boolean itemMatches(
      StateCondition.ItemInSlot itemInSlot, ItemStackSnapshot stack) {
    if (stack == null || !itemInSlot.item().equals(stack.item())) {
      return false;
    }

    return itemInSlot.count() == null || itemInSlot.count() == stack.count();
  }

  private static ItemStackSnapshot stackOf(int slot, RuntimeSnapshot snapshot) {
    if (slot == InventorySnapshot.CURSOR_SLOT) {
      return snapshot.inventory() == null ? null : snapshot.inventory().cursor();
    }
    if (snapshot.hotbar() != null && slot < snapshot.hotbar().slots().size()) {
      return snapshot.hotbar().slots().get(slot);
    }
    if (snapshot.inventory() == null) {
      return null;
    }

    return snapshot.inventory().slots().get(slot);
  }

  private static long dayTimeOf(WorldSnapshot world) {
    return Math.floorMod(world.dayTime(), WorldSnapshot.TICKS_PER_DAY);
  }

  private static String describeTargetBlock(String id, BlockPositionSnapshot position) {
    if (position == null) {
      return id;
    }
    String describedPosition = describeBlockPosition(position);

    return id == null ? describedPosition : id + " at " + describedPosition;
  }

  private static String describeBlockPosition(BlockPositionSnapshot position) {
    return position.x() + " " + position.y() + " " + position.z();
  }

  private static String describeExpectedBlock(StateCondition.BlockStateIs blockStateIs) {
    String block = describeBlockState(blockStateIs.id(), blockStateIs.properties());

    return (block.isEmpty() ? "loaded" : block)
        + " at "
        + describeBlockPosition(blockStateIs.position());
  }

  private static String describeBlock(BlockStateSnapshot block) {
    if (block == null) {
      return ConditionOutcome.UNKNOWN;
    }
    if (!block.loaded()) {
      return block.availability().wireName();
    }

    return describeBlockState(block.id(), block.properties());
  }

  private static String describeBlockState(String id, Map<String, String> properties) {
    String described = id == null ? "" : id;
    if (properties.isEmpty()) {
      return described;
    }

    return described
        + properties.entrySet().stream()
            .map(property -> property.getKey() + "=" + property.getValue())
            .collect(Collectors.joining(",", "[", "]"));
  }

  private static String describeTarget(TargetSnapshot target) {
    if (target instanceof TargetSnapshot.Block block) {
      return describeTargetBlock(block.id(), block.position());
    }

    return target == null ? ConditionOutcome.UNKNOWN : target.kind().wireName();
  }

  private static String describeExpectedItem(StateCondition.ItemInSlot itemInSlot) {
    String described = itemInSlot.item() + " in slot " + itemInSlot.slot();

    return itemInSlot.count() == null ? described : described + " with count " + itemInSlot.count();
  }

  private static String describeItem(ItemStackSnapshot stack) {
    if (stack == null) {
      return ConditionOutcome.UNKNOWN;
    }

    return stack.item() + " with count " + stack.count();
  }

  private static boolean within(
      StateCondition.PositionWithin positionWithin, PositionSnapshot position) {
    PositionSnapshot center = positionWithin.center();
    double deltaX = position.x() - center.x();
    double deltaY = position.y() - center.y();
    double deltaZ = position.z() - center.z();
    double radius = positionWithin.radius();

    return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= radius * radius;
  }

  private static boolean widgetMatches(
      StateCondition.WidgetPresent widgetPresent, GuiSnapshot gui) {
    if (gui == null) {
      return false;
    }
    WidgetTarget target = widgetPresent.target();
    if (target instanceof WidgetTarget.BySlot bySlot) {
      return gui.slots().stream().anyMatch(slot -> slot.index() == bySlot.slot());
    }

    List<WidgetDescriptor> candidates =
        gui.widgets().stream()
            .filter(WidgetDescriptor::visible)
            .filter(widget -> targets(target, widget))
            .filter(widget -> !Boolean.TRUE.equals(widgetPresent.enabled()) || widget.enabled())
            .toList();
    int index = indexOf(target);
    if (index == WidgetTarget.NO_INDEX) {
      return candidates.stream().anyMatch(widget -> enabledMatches(widgetPresent, widget));
    }

    return index < candidates.size() && enabledMatches(widgetPresent, candidates.get(index));
  }

  private static boolean targets(WidgetTarget target, WidgetDescriptor widget) {
    if (target instanceof WidgetTarget.ById byId) {
      return byId.id().equals(widget.id());
    }
    if (target instanceof WidgetTarget.ByText byText) {
      return byText.text().equals(widget.text());
    }
    if (target instanceof WidgetTarget.ByTranslationKey byTranslationKey) {
      return byTranslationKey.translationKey().equals(widget.translationKey());
    }
    if (target instanceof WidgetTarget.ByPosition byPosition) {
      WidgetBounds bounds = widget.bounds();
      return byPosition.x() >= bounds.x()
          && byPosition.y() >= bounds.y()
          && byPosition.x() < bounds.x() + bounds.width()
          && byPosition.y() < bounds.y() + bounds.height();
    }

    return false;
  }

  private static int indexOf(WidgetTarget target) {
    if (target instanceof WidgetTarget.ByText byText) {
      return byText.index();
    }
    if (target instanceof WidgetTarget.ByTranslationKey byTranslationKey) {
      return byTranslationKey.index();
    }

    return WidgetTarget.NO_INDEX;
  }

  private static boolean enabledMatches(
      StateCondition.WidgetPresent widgetPresent, WidgetDescriptor widget) {
    return widgetPresent.enabled() == null || widgetPresent.enabled() == widget.enabled();
  }
}
