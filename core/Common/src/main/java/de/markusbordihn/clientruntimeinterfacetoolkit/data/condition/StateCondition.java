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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.condition;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ChatMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.HotbarSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ShoulderEntitiesSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public sealed interface StateCondition {

  String NO_SCREEN = "none";

  default boolean requiresScreenInspection() {
    return false;
  }

  default boolean requiresInventory() {
    return false;
  }

  default boolean requiresObservation() {
    return false;
  }

  default boolean requiresBlockInspection() {
    return false;
  }

  default boolean requiresEntityInspection() {
    return false;
  }

  default StateCondition withoutNegation() {
    return this;
  }

  record SequenceAbove(long sequence) implements StateCondition {}

  record ScreenIs(String id) implements StateCondition {

    public ScreenIs {
      Objects.requireNonNull(id, "id");
    }

    public static String describe(ScreenSnapshot screen) {
      return screen.open() ? screen.id() : NO_SCREEN;
    }

    public boolean expectsClosedScreen() {
      return NO_SCREEN.equals(this.id);
    }

    public boolean matches(ScreenSnapshot screen) {
      if (this.expectsClosedScreen()) {
        return !screen.open();
      }

      return screen.open() && this.id.equals(screen.id());
    }
  }

  record ScreenNot(String id) implements StateCondition {

    public ScreenNot {
      Objects.requireNonNull(id, "id");
    }

    public boolean matches(ScreenSnapshot screen) {
      return !new ScreenIs(this.id).matches(screen);
    }
  }

  record ScreenInstanceOf(String className) implements StateCondition {

    public ScreenInstanceOf {
      Objects.requireNonNull(className, "className");
    }

    public static String describe(ScreenSnapshot screen) {
      return screen.open() ? screen.className() : NO_SCREEN;
    }

    public boolean matches(ScreenSnapshot screen) {
      return screen.open() && screen.classHierarchy().contains(this.className);
    }
  }

  record WorldLoaded(boolean loaded) implements StateCondition {}

  record ResourcesLoaded(boolean loaded) implements StateCondition {}

  record ChunksRendered(boolean rendered) implements StateCondition {}

  record PlayerAvailable(boolean available) implements StateCondition {}

  record PositionWithin(PositionSnapshot center, double radius) implements StateCondition {

    public PositionWithin {
      Objects.requireNonNull(center, "center");
    }
  }

  record MovedBeyond(double distance, PositionSnapshot origin) implements StateCondition {

    @Override
    public boolean requiresObservation() {
      return true;
    }

    public MovedBeyond withOrigin(PositionSnapshot origin) {
      return new MovedBeyond(this.distance, origin);
    }

    public double distanceTo(PositionSnapshot position) {
      if (this.origin == null) {
        throw new IllegalStateException("The origin is resolved when the wait is submitted.");
      }

      double deltaX = position.x() - this.origin.x();
      double deltaY = position.y() - this.origin.y();
      double deltaZ = position.z() - this.origin.z();
      return Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
    }

    public boolean matches(PositionSnapshot position) {
      return this.distanceTo(position) > this.distance;
    }
  }

  record RotationWithin(RotationSnapshot rotation, float tolerance) implements StateCondition {

    public RotationWithin {
      Objects.requireNonNull(rotation, "rotation");
    }

    public boolean matches(RotationSnapshot actual) {
      float yawDifference =
          Math.abs(RotationSnapshot.normalizeYaw(actual.yaw() - this.rotation.yaw()));
      float pitchDifference = Math.abs(actual.pitch() - this.rotation.pitch());
      return yawDifference <= this.tolerance && pitchDifference <= this.tolerance;
    }
  }

  record HealthAtLeast(float health) implements StateCondition {}

  record PlayerOnFire(boolean onFire) implements StateCondition {}

  record PlayerEffect(String effect, boolean present) implements StateCondition {

    public PlayerEffect {
      Objects.requireNonNull(effect, "effect");
    }

    public boolean matches(PlayerSnapshot player) {
      return player.effects().stream().anyMatch(active -> active.id().equals(this.effect))
          == this.present;
    }
  }

  record PlayerShoulder(String type, boolean present) implements StateCondition {

    public boolean matches(ShoulderEntitiesSnapshot shoulderEntities) {
      return (this.carries(shoulderEntities.left()) || this.carries(shoulderEntities.right()))
          == this.present;
    }

    private boolean carries(String shoulderEntity) {
      return shoulderEntity != null && (this.type == null || this.type.equals(shoulderEntity));
    }
  }

  record WidgetPresent(WidgetTarget target, Boolean enabled) implements StateCondition {

    public WidgetPresent {
      Objects.requireNonNull(target, "target");
      if (enabled != null && target instanceof WidgetTarget.BySlot) {
        throw new IllegalArgumentException("A slot has no enabled state.");
      }
    }

    @Override
    public boolean requiresScreenInspection() {
      return true;
    }
  }

  record LayoutClean(Set<LayoutCheck> checks, Set<String> ignoredWidgetIds)
      implements StateCondition {

    public LayoutClean {
      checks = Set.copyOf(Objects.requireNonNull(checks, "checks"));
      ignoredWidgetIds = Set.copyOf(Objects.requireNonNull(ignoredWidgetIds, "ignoredWidgetIds"));
    }

    @Override
    public boolean requiresScreenInspection() {
      return true;
    }
  }

  record EventReceived(Set<String> events) implements StateCondition {

    public EventReceived {
      events = Set.copyOf(Objects.requireNonNull(events, "events"));
    }

    public static EventReceived of(Set<EventName> events) {
      return new EventReceived(
          events.stream().map(EventName::wireName).collect(Collectors.toUnmodifiableSet()));
    }

    @Override
    public boolean requiresObservation() {
      return true;
    }
  }

  record ChatMessageReceived(String contains, String pattern, Boolean overlay)
      implements StateCondition {

    public ChatMessageReceived {
      if ((contains == null) == (pattern == null)) {
        throw new IllegalArgumentException(
            "A chat message condition needs either a text or a pattern.");
      }
    }

    @Override
    public boolean requiresObservation() {
      return true;
    }

    public boolean matchesAny(List<ChatMessage> messages) {
      Predicate<String> textMatches = this.textMatcher();

      return messages.stream()
          .filter(this::overlayMatches)
          .map(ChatMessage::text)
          .anyMatch(textMatches);
    }

    private Predicate<String> textMatcher() {
      if (this.contains != null) {
        return text -> text.contains(this.contains);
      }

      return Pattern.compile(this.pattern).asPredicate();
    }

    private boolean overlayMatches(ChatMessage message) {
      return this.overlay == null || this.overlay == message.overlay();
    }
  }

  record DimensionIs(String id) implements StateCondition {

    public DimensionIs {
      Objects.requireNonNull(id, "id");
    }
  }

  record HotbarSlotIs(int slot) implements StateCondition {}

  record TargetBlockIs(String id, BlockPositionSnapshot position) implements StateCondition {

    public TargetBlockIs {
      if (id == null && position == null) {
        throw new IllegalArgumentException("A target block needs an id or a position.");
      }
    }
  }

  record TargetKindIs(TargetKind kind) implements StateCondition {

    public TargetKindIs {
      Objects.requireNonNull(kind, "kind");
    }
  }

  record BlockStateIs(BlockPositionSnapshot position, String id, Map<String, String> properties)
      implements StateCondition {

    public BlockStateIs {
      Objects.requireNonNull(position, "position");
      properties = Collections.unmodifiableMap(new TreeMap<>(properties));
    }

    @Override
    public boolean requiresBlockInspection() {
      return true;
    }

    public boolean matches(BlockStateSnapshot block) {
      if (block == null || !block.loaded()) {
        return false;
      }

      if (this.id != null && !this.id.equals(block.id())) {
        return false;
      }

      return block.properties().entrySet().containsAll(this.properties.entrySet());
    }
  }

  record DayTimeWithin(long fromTick, long toTick) implements StateCondition {

    public boolean wrapsAroundMidnight() {
      return this.fromTick > this.toTick;
    }
  }

  record ItemInSlot(int slot, String item, Integer count) implements StateCondition {

    public ItemInSlot {
      Objects.requireNonNull(item, "item");
    }

    @Override
    public boolean requiresInventory() {
      return this.slot < InventorySnapshot.FIRST_HOTBAR_SLOT
          || this.slot >= HotbarSnapshot.SLOT_COUNT;
    }
  }

  record ItemCount(String item, int atLeast) implements StateCondition {

    public ItemCount {
      Objects.requireNonNull(item, "item");
    }

    @Override
    public boolean requiresInventory() {
      return true;
    }

    public int countIn(InventorySnapshot inventory) {
      return inventory.slots().stream()
          .filter(stack -> this.item.equals(stack.item()))
          .mapToInt(ItemStackSnapshot::count)
          .sum();
    }
  }

  record EntityPresent(EntityQuery query, boolean present) implements StateCondition {

    public EntityPresent {
      Objects.requireNonNull(query, "query");
    }

    @Override
    public boolean requiresEntityInspection() {
      return true;
    }

    public boolean matches(EntityListSnapshot entities) {
      if (entities == null || !entities.worldLoaded()) {
        return false;
      }

      return entities.entities().isEmpty() != this.present;
    }
  }

  record TicksElapsed(long ticks) implements StateCondition {

    @Override
    public boolean requiresObservation() {
      return true;
    }
  }

  record Settled(long ticks) implements StateCondition {

    @Override
    public boolean requiresObservation() {
      return true;
    }
  }

  record DestroyStageAtLeast(int stage) implements StateCondition {}

  record Not(StateCondition condition) implements StateCondition {

    public Not {
      Objects.requireNonNull(condition, "condition");
    }

    @Override
    public boolean requiresScreenInspection() {
      return this.condition.requiresScreenInspection();
    }

    @Override
    public boolean requiresInventory() {
      return this.condition.requiresInventory();
    }

    @Override
    public boolean requiresObservation() {
      return this.condition.requiresObservation();
    }

    @Override
    public boolean requiresBlockInspection() {
      return this.condition.requiresBlockInspection();
    }

    @Override
    public boolean requiresEntityInspection() {
      return this.condition.requiresEntityInspection();
    }

    @Override
    public StateCondition withoutNegation() {
      return this.condition;
    }
  }
}
