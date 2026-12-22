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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ChatMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetBounds;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EffectSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ShoulderEntitiesSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class ConditionEvaluator {

  static final long CHAT_PATTERN_BUDGET_MILLIS = 50;

  private static final int MAXIMUM_DESCRIBED_LAYOUT_ISSUES = 20;

  private ConditionEvaluator() {}

  public static boolean satisfied(
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<String> receivedEvents,
      ConditionContext context) {
    for (StateCondition condition : conditions.conditions()) {
      boolean matched = outcome(condition, snapshot, gui, receivedEvents, context).matched();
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
      Set<String> receivedEvents,
      ConditionContext context) {
    List<ConditionOutcome> outcomes = new ArrayList<>(conditions.conditions().size());
    for (StateCondition condition : conditions.conditions()) {
      outcomes.add(outcome(condition, snapshot, gui, receivedEvents, context));
    }

    return List.copyOf(outcomes);
  }

  public static List<Integer> matchedIndexes(
      ConditionSet conditions,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<String> receivedEvents,
      ConditionContext context) {
    List<ConditionOutcome> outcomes =
        inspect(conditions, snapshot, gui, receivedEvents, context);

    return IntStream.range(0, outcomes.size())
        .filter(index -> outcomes.get(index).matched())
        .boxed()
        .toList();
  }

  private static ConditionOutcome outcome(
      StateCondition condition,
      RuntimeSnapshot snapshot,
      GuiSnapshot gui,
      Set<String> receivedEvents,
      ConditionContext context) {
    if (condition instanceof StateCondition.SequenceAbove sequenceAbove) {
      return outcome(
          WaitConditionField.SEQUENCE_ABOVE,
          "above " + sequenceAbove.sequence(),
          Long.toString(snapshot.sequence()),
          snapshot.sequence() > sequenceAbove.sequence());
    }
    if (condition instanceof StateCondition.ScreenIs screenIs) {
      return outcome(
          WaitConditionField.SCREEN,
          screenIs.id(),
          StateCondition.ScreenIs.describe(snapshot.screen()),
          screenIs.matches(snapshot.screen()));
    }
    if (condition instanceof StateCondition.ScreenNot screenNot) {
      return outcome(
          WaitConditionField.SCREEN_NOT,
          "not " + screenNot.id(),
          StateCondition.ScreenIs.describe(snapshot.screen()),
          screenNot.matches(snapshot.screen()));
    }
    if (condition instanceof StateCondition.ScreenInstanceOf screenInstanceOf) {
      return outcome(
          WaitConditionField.SCREEN_INSTANCE_OF,
          "instance of " + screenInstanceOf.className(),
          StateCondition.ScreenInstanceOf.describe(snapshot.screen()),
          screenInstanceOf.matches(snapshot.screen()));
    }
    if (condition instanceof StateCondition.WorldLoaded worldLoaded) {
      boolean hasWorld = snapshot.connectionMode().hasWorld();
      return outcome(
          WaitConditionField.WORLD_LOADED,
          Boolean.toString(worldLoaded.loaded()),
          Boolean.toString(hasWorld),
          hasWorld == worldLoaded.loaded());
    }
    if (condition instanceof StateCondition.ResourcesLoaded resourcesLoaded) {
      boolean loaded = resourcesLoaded(snapshot);
      return outcome(
          WaitConditionField.RESOURCES_LOADED,
          Boolean.toString(resourcesLoaded.loaded()),
          Boolean.toString(loaded),
          loaded == resourcesLoaded.loaded());
    }
    if (condition instanceof StateCondition.ChunksRendered chunksRendered) {
      WorldSnapshot world = snapshot.world();
      boolean rendered = world != null && world.chunksRendered();
      return outcome(
          WaitConditionField.CHUNKS_RENDERED,
          Boolean.toString(chunksRendered.rendered()),
          Boolean.toString(rendered),
          rendered == chunksRendered.rendered());
    }
    if (condition instanceof StateCondition.PlayerAvailable playerAvailable) {
      return outcome(
          WaitConditionField.PLAYER_AVAILABLE,
          Boolean.toString(playerAvailable.available()),
          Boolean.toString(snapshot.playerAvailable()),
          snapshot.playerAvailable() == playerAvailable.available());
    }
    if (condition instanceof StateCondition.PositionWithin positionWithin) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.POSITION_WITHIN,
          describePosition(positionWithin.center()) + " within " + positionWithin.radius(),
          available ? describePosition(snapshot.player().position()) : ConditionOutcome.UNKNOWN,
          available && within(positionWithin, snapshot.player().position()));
    }
    if (condition instanceof StateCondition.MovedBeyond movedBeyond) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.MOVED_BEYOND,
          "beyond " + describeDistance(movedBeyond.distance()),
          available
              ? describeDistance(movedBeyond.distanceTo(snapshot.player().position()))
              : ConditionOutcome.UNKNOWN,
          available && movedBeyond.matches(snapshot.player().position()));
    }
    if (condition instanceof StateCondition.RotationWithin rotationWithin) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.ROTATION_WITHIN,
          describeRotation(rotationWithin.rotation()) + " within " + rotationWithin.tolerance(),
          available ? describeRotation(snapshot.player().rotation()) : ConditionOutcome.UNKNOWN,
          available && rotationWithin.matches(snapshot.player().rotation()));
    }
    if (condition instanceof StateCondition.HealthAtLeast healthAtLeast) {
      boolean available = snapshot.playerAvailable();
      float health = available ? snapshot.player().vitals().health() : 0;
      return outcome(
          WaitConditionField.HEALTH_AT_LEAST,
          "at least " + describeHealth(healthAtLeast.health()),
          available ? describeHealth(health) : ConditionOutcome.UNKNOWN,
          available && health >= healthAtLeast.health());
    }
    if (condition instanceof StateCondition.AirAtLeast airAtLeast) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.AIR_AT_LEAST,
          "at least " + airAtLeast.airTicks(),
          available
              ? Integer.toString(snapshot.player().vitals().air())
              : ConditionOutcome.UNKNOWN,
          available && snapshot.player().vitals().air() >= airAtLeast.airTicks());
    }
    if (condition instanceof StateCondition.OnGround onGround) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.ON_GROUND,
          Boolean.toString(onGround.onGround()),
          available
              ? Boolean.toString(snapshot.player().movement().onGround())
              : ConditionOutcome.UNKNOWN,
          available && snapshot.player().movement().onGround() == onGround.onGround());
    }
    if (condition instanceof StateCondition.PlayerStill playerStill) {
      boolean available = snapshot.playerAvailable();
      long stillTicks =
          playerStill.stillTicks(snapshot.sequence(), context.playerStillSince());
      return outcome(
          WaitConditionField.PLAYER_STILL,
          playerStill.ticks() + " ticks",
          available ? stillTicks + " ticks" : ConditionOutcome.UNKNOWN,
          available && stillTicks >= playerStill.ticks());
    }
    if (condition instanceof StateCondition.PlayerOnFire playerOnFire) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.PLAYER_ON_FIRE,
          Boolean.toString(playerOnFire.onFire()),
          available ? Boolean.toString(snapshot.player().onFire()) : ConditionOutcome.UNKNOWN,
          available && snapshot.player().onFire() == playerOnFire.onFire());
    }
    if (condition instanceof StateCondition.PlayerEffect playerEffect) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.PLAYER_EFFECT,
          (playerEffect.present() ? "" : "no ") + playerEffect.effect(),
          available ? describeEffects(snapshot.player().effects()) : ConditionOutcome.UNKNOWN,
          available && playerEffect.matches(snapshot.player()));
    }
    if (condition instanceof StateCondition.PlayerShoulder playerShoulder) {
      boolean available = snapshot.playerAvailable();
      return outcome(
          WaitConditionField.PLAYER_SHOULDER,
          describeExpectedShoulder(playerShoulder),
          available
              ? describeShoulderEntities(snapshot.player().shoulderEntities())
              : ConditionOutcome.UNKNOWN,
          available && playerShoulder.matches(snapshot.player().shoulderEntities()));
    }
    if (condition instanceof StateCondition.WidgetPresent widgetPresent) {
      boolean matched = widgetMatches(widgetPresent, gui);
      return outcome(
          WaitConditionField.WIDGET_PRESENT,
          describeWidget(widgetPresent),
          describeWidgets(gui, matched),
          matched);
    }
    if (condition instanceof StateCondition.LayoutClean layoutClean) {
      if (gui == null) {
        return outcome(
            WaitConditionField.LAYOUT_CLEAN,
            ConditionOutcome.NONE,
            ConditionOutcome.UNKNOWN,
            false);
      }
      List<LayoutIssue> issues = LayoutInspection.inspect(layoutClean, gui);

      return outcome(
          WaitConditionField.LAYOUT_CLEAN,
          ConditionOutcome.NONE,
          describeLayout(layoutClean, gui, issues),
          issues.isEmpty());
    }
    if (condition instanceof StateCondition.EventReceived eventReceived) {
      return outcome(
          WaitConditionField.EVENT_RECEIVED,
          describeEvents(eventReceived.events()),
          describeEvents(receivedEvents),
          !Collections.disjoint(receivedEvents, eventReceived.events()));
    }
    if (condition instanceof StateCondition.ChatMessageReceived chatMessageReceived) {
      return outcome(
          WaitConditionField.CHAT_MESSAGE,
          describeExpectedChatMessage(chatMessageReceived),
          describeChatMessages(context.chatMessages()),
          chatMessageMatches(chatMessageReceived, context.chatMessages()));
    }
    if (condition instanceof StateCondition.DimensionIs dimensionIs) {
      WorldSnapshot world = snapshot.world();
      return outcome(
          WaitConditionField.DIMENSION,
          dimensionIs.id(),
          world == null ? ConditionOutcome.UNKNOWN : world.dimension(),
          world != null && dimensionIs.id().equals(world.dimension()));
    }
    if (condition instanceof StateCondition.HotbarSlotIs hotbarSlotIs) {
      HotbarSnapshot hotbar = snapshot.hotbar();
      return outcome(
          WaitConditionField.HOTBAR_SLOT,
          Integer.toString(hotbarSlotIs.slot()),
          hotbar == null ? ConditionOutcome.UNKNOWN : Integer.toString(hotbar.selectedSlot()),
          hotbar != null && hotbar.selectedSlot() == hotbarSlotIs.slot());
    }
    if (condition instanceof StateCondition.TargetBlockIs targetBlockIs) {
      return outcome(
          WaitConditionField.TARGET_BLOCK,
          describeTargetBlock(targetBlockIs.id(), targetBlockIs.position()),
          describeTarget(snapshot.target()),
          targetMatches(targetBlockIs, snapshot.target()));
    }
    if (condition instanceof StateCondition.TargetKindIs targetKindIs) {
      TargetSnapshot target = snapshot.target();
      return outcome(
          WaitConditionField.TARGET_KIND,
          targetKindIs.kind().wireName(),
          target == null ? ConditionOutcome.UNKNOWN : target.kind().wireName(),
          target != null && target.kind() == targetKindIs.kind());
    }
    if (condition instanceof StateCondition.BlockStateIs blockStateIs) {
      BlockStateSnapshot block = context.blocks().get(blockStateIs.position());
      return outcome(
          WaitConditionField.BLOCK_STATE,
          describeExpectedBlock(blockStateIs),
          describeBlock(block),
          blockStateIs.matches(block));
    }
    if (condition instanceof StateCondition.DayTimeWithin dayTimeWithin) {
      WorldSnapshot world = snapshot.world();
      return outcome(
          WaitConditionField.DAY_TIME_WITHIN,
          dayTimeWithin.fromTick() + " to " + dayTimeWithin.toTick(),
          world == null ? ConditionOutcome.UNKNOWN : Long.toString(dayTimeOf(world)),
          world != null && withinDay(dayTimeWithin, dayTimeOf(world)));
    }
    if (condition instanceof StateCondition.ItemInSlot itemInSlot) {
      ItemStackSnapshot stack = stackOf(itemInSlot.slot(), snapshot);
      return outcome(
          WaitConditionField.ITEM_IN_SLOT,
          describeExpectedItem(itemInSlot),
          describeItem(stack),
          itemMatches(itemInSlot, stack));
    }
    if (condition instanceof StateCondition.ItemCount itemCount) {
      InventorySnapshot inventory = snapshot.inventory();
      return outcome(
          WaitConditionField.ITEM_COUNT,
          "at least " + itemCount.atLeast() + " " + itemCount.item(),
          inventory == null
              ? ConditionOutcome.UNKNOWN
              : itemCount.countIn(inventory) + " " + itemCount.item(),
          inventory != null && itemCount.countIn(inventory) >= itemCount.atLeast());
    }
    if (condition instanceof StateCondition.EntityPresent entityPresent) {
      EntityListSnapshot entities = context.entities().get(entityPresent.query());
      return outcome(
          WaitConditionField.ENTITY_PRESENT,
          describeExpectedEntity(entityPresent),
          describeEntities(entities),
          entityPresent.matches(entities));
    }
    if (condition instanceof StateCondition.Settled settled) {
      long stableTicks = snapshot.sequence() - context.screenStableSince();
      return outcome(
          WaitConditionField.SETTLED,
          settled.ticks() + " ticks",
          stableTicks + " ticks with " + context.clientQueueDepth() + " queued tasks",
          context.clientQueueDepth() == 0 && stableTicks >= settled.ticks());
    }
    if (condition instanceof StateCondition.DestroyStageAtLeast destroyStageAtLeast) {
      int destroyStage = destroyStageOf(snapshot.target());
      return outcome(
          WaitConditionField.DESTROY_STAGE_AT_LEAST,
          "at least " + destroyStageAtLeast.stage(),
          destroyStage == TargetSnapshot.Block.NOT_DESTROYING
              ? "not mining"
              : Integer.toString(destroyStage),
          destroyStage >= destroyStageAtLeast.stage());
    }
    if (condition instanceof StateCondition.Not not) {
      ConditionOutcome negated = outcome(not.condition(), snapshot, gui, receivedEvents, context);
      return outcome(
          WaitConditionField.NOT,
          "not " + negated.condition() + " " + negated.expected(),
          negated.actual(),
          !negated.matched());
    }
    if (condition instanceof StateCondition.TicksElapsed) {
      throw new IllegalStateException(
          "A ticksElapsed condition is rewritten into a sequence when the wait is submitted.");
    }

    throw new IllegalStateException("Unknown condition: " + condition);
  }

  private static ConditionOutcome outcome(
      WaitConditionField field, String expected, String actual, boolean matched) {
    return new ConditionOutcome(field.wireName(), expected, actual, matched);
  }

  private static int destroyStageOf(TargetSnapshot target) {
    return target instanceof TargetSnapshot.Block block
        ? block.destroyStage()
        : TargetSnapshot.Block.NOT_DESTROYING;
  }

  private static String describePosition(PositionSnapshot position) {
    return String.format(Locale.ROOT, "%.2f %.2f %.2f", position.x(), position.y(), position.z());
  }

  private static String describeDistance(double distance) {
    return String.format(Locale.ROOT, "%.2f", distance);
  }

  private static String describeRotation(RotationSnapshot rotation) {
    return String.format(Locale.ROOT, "%.2f %.2f", rotation.yaw(), rotation.pitch());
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
      return "text " + byText.text() + describeIndex(target);
    }

    if (target instanceof WidgetTarget.ByTranslationKey byTranslationKey) {
      return "translationKey " + byTranslationKey.translationKey() + describeIndex(target);
    }

    if (target instanceof WidgetTarget.ByRole byRole) {
      return "role " + byRole.role().wireName() + describeIndex(target);
    }

    if (target instanceof WidgetTarget.BySlot bySlot) {
      return "slot " + bySlot.slot();
    }

    WidgetTarget.ByPosition byPosition = (WidgetTarget.ByPosition) target;

    return String.format(Locale.ROOT, "position %.1f,%.1f", byPosition.x(), byPosition.y());
  }

  private static String describeIndex(WidgetTarget target) {
    return target.index() == WidgetTarget.NO_INDEX ? "" : " at index " + target.index();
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

  private static String describeLayout(
      StateCondition.LayoutClean layoutClean, GuiSnapshot gui, List<LayoutIssue> issues) {
    StringBuilder description = new StringBuilder(describeLayoutIssues(issues));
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

  private static String describeEvents(Set<String> events) {
    if (events.isEmpty()) {
      return ConditionOutcome.NONE;
    }

    return events.stream().sorted().collect(Collectors.joining(", "));
  }

  private static String describeExpectedChatMessage(
      StateCondition.ChatMessageReceived chatMessageReceived) {
    String described =
        chatMessageReceived.contains() == null
            ? "matching " + chatMessageReceived.pattern()
            : "containing " + chatMessageReceived.contains();
    if (chatMessageReceived.overlay() == null) {
      return described;
    }

    return described + (chatMessageReceived.overlay() ? " in the action bar" : " in the chat");
  }

  private static String describeChatMessages(List<ChatMessage> messages) {
    if (messages.isEmpty()) {
      return ConditionOutcome.NONE;
    }

    ChatMessage latest = messages.get(messages.size() - 1);

    return messages.size()
        + " messages, latest \""
        + latest.text().replaceAll("\\p{Cntrl}", " ")
        + "\"";
  }

  // The snapshot before the first capture claims no loading overlay while the client still loads.
  private static boolean resourcesLoaded(RuntimeSnapshot snapshot) {
    return snapshot.sequence() > 0 && !snapshot.screen().loadingOverlay();
  }

  private static boolean chatMessageMatches(
      StateCondition.ChatMessageReceived chatMessageReceived, List<ChatMessage> messages) {
    Predicate<String> textMatches = chatTextMatcher(chatMessageReceived);

    return messages.stream()
        .filter(
            message ->
                chatMessageReceived.overlay() == null
                    || chatMessageReceived.overlay() == message.overlay())
        .map(ChatMessage::text)
        .anyMatch(textMatches);
  }

  private static Predicate<String> chatTextMatcher(
      StateCondition.ChatMessageReceived chatMessageReceived) {
    if (chatMessageReceived.contains() != null) {
      return text -> text.contains(chatMessageReceived.contains());
    }

    Pattern pattern = Pattern.compile(chatMessageReceived.pattern());
    long deadlineNanos =
        System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CHAT_PATTERN_BUDGET_MILLIS);

    return text -> pattern.matcher(new TimeBoundedText(text, deadlineNanos)).find();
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

  private static String describeEffects(List<EffectSnapshot> effects) {
    if (effects.isEmpty()) {
      return ConditionOutcome.NONE;
    }

    return effects.stream().map(EffectSnapshot::id).collect(Collectors.joining(", "));
  }

  private static String describeExpectedShoulder(StateCondition.PlayerShoulder playerShoulder) {
    String entity =
        playerShoulder.type() == null ? "shoulder entity" : playerShoulder.type() + " on a shoulder";

    return (playerShoulder.present() ? "" : "no ") + entity;
  }

  private static String describeShoulderEntities(ShoulderEntitiesSnapshot shoulderEntities) {
    return "left "
        + Objects.toString(shoulderEntities.left(), ConditionOutcome.NONE)
        + ", right "
        + Objects.toString(shoulderEntities.right(), ConditionOutcome.NONE);
  }

  private static String describeExpectedEntity(StateCondition.EntityPresent entityPresent) {
    EntityQuery query = entityPresent.query();
    String entity = query.uuid() != null ? query.uuid() : query.type();

    return (entityPresent.present() ? "" : "no ")
        + (entity == null ? "entity" : entity)
        + " within "
        + query.radius()
        + " blocks";
  }

  private static String describeEntities(EntityListSnapshot entities) {
    if (entities == null) {
      return ConditionOutcome.UNKNOWN;
    }

    if (!entities.worldLoaded()) {
      return "no world";
    }

    if (entities.entities().isEmpty()) {
      return ConditionOutcome.NONE;
    }

    EntitySnapshot nearest = entities.entities().get(0);

    return nearest.type() + " " + nearest.uuid() + " " + nearest.distance() + " blocks away";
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
            .filter(target::matches)
            .filter(widget -> !Boolean.TRUE.equals(widgetPresent.enabled()) || widget.enabled())
            .toList();
    if (target.index() == WidgetTarget.NO_INDEX) {
      return candidates.stream().anyMatch(widget -> enabledMatches(widgetPresent, widget));
    }

    return target.index() < candidates.size()
        && enabledMatches(widgetPresent, candidates.get(target.index()));
  }

  private static boolean enabledMatches(
      StateCondition.WidgetPresent widgetPresent, WidgetDescriptor widget) {
    return widgetPresent.enabled() == null || widgetPresent.enabled() == widget.enabled();
  }
}
