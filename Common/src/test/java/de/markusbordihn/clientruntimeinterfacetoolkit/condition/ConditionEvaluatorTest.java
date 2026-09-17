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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionEvaluatorTest {

  private final RuntimeSnapshot inWorld = SnapshotFixtures.inWorld();
  private final RuntimeSnapshot atMenu = SnapshotFixtures.atMenu();

  @Test
  @DisplayName("A sequence condition compares against the published sequence")
  void sequenceConditionComparesPublishedSequence() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.SequenceAbove(SnapshotFixtures.SEQUENCE - 1)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.SequenceAbove(SnapshotFixtures.SEQUENCE)));
  }

  @Test
  @DisplayName("A screen condition compares the screen id")
  void screenConditionComparesScreenId() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.ScreenIs(SnapshotFixtures.containerScreen().id())));
    Assertions.assertFalse(this.satisfied(new StateCondition.ScreenIs("minecraft:title")));
  }

  @Test
  @DisplayName("The screen marker none only matches a closed screen")
  void screenMarkerNoneMatchesClosedScreen() {
    Assertions.assertFalse(this.satisfied(new StateCondition.ScreenIs(StateCondition.NO_SCREEN)));
    Assertions.assertTrue(
        ConditionEvaluator.satisfied(
            this.all(new StateCondition.ScreenIs(StateCondition.NO_SCREEN)),
            this.withScreen(ScreenSnapshot.CLOSED),
            null,
            Set.of(),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("World and player conditions follow the connection mode")
  void worldAndPlayerConditionsFollowConnectionMode() {
    Assertions.assertTrue(this.satisfied(new StateCondition.WorldLoaded(true)));
    Assertions.assertTrue(this.satisfied(new StateCondition.PlayerAvailable(true)));
    Assertions.assertTrue(
        ConditionEvaluator.satisfied(
            this.all(
                new StateCondition.WorldLoaded(false), new StateCondition.PlayerAvailable(false)),
            this.atMenu,
            null,
            Set.of(),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A position condition measures the distance to the center")
  void positionConditionMeasuresDistance() {
    PositionSnapshot center = new PositionSnapshot(10.5, 64.0, -7.25);

    Assertions.assertTrue(this.satisfied(new StateCondition.PositionWithin(center, 2.0)));
    Assertions.assertFalse(this.satisfied(new StateCondition.PositionWithin(center, 1.5)));
  }

  @Test
  @DisplayName("A position condition is never satisfied without a player")
  void positionConditionNeedsAPlayer() {
    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            this.all(
                new StateCondition.PositionWithin(PositionSnapshot.ZERO, 1000.0),
                new StateCondition.HealthAtLeast(0.0f)),
            this.atMenu,
            null,
            Set.of(),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A health condition is satisfied at the named health")
  void healthConditionIsSatisfiedAtTheNamedHealth() {
    Assertions.assertTrue(this.satisfied(new StateCondition.HealthAtLeast(18.0f)));
    Assertions.assertFalse(this.satisfied(new StateCondition.HealthAtLeast(18.5f)));
  }

  @Test
  @DisplayName("A widget condition only matches a visible widget of the inspected screen")
  void widgetConditionMatchesVisibleWidget() {
    GuiSnapshot gui = GuiFixtures.screen();

    Assertions.assertTrue(this.satisfied(this.widget(GuiFixtures.BUTTON_TEXT), gui));
    Assertions.assertFalse(this.satisfied(this.widget(GuiFixtures.HIDDEN_BUTTON_TEXT), gui));
    Assertions.assertFalse(this.satisfied(this.widget("Nowhere"), gui));
    Assertions.assertFalse(this.satisfied(this.widget(GuiFixtures.BUTTON_TEXT), null));
  }

  @Test
  @DisplayName("An event condition reads the events received since the wait started")
  void eventConditionReadsReceivedEvents() {
    ConditionSet conditions =
        this.all(new StateCondition.EventReceived(EventName.of(EventFamily.HOTBAR)));

    Assertions.assertTrue(
        ConditionEvaluator.satisfied(
            conditions,
            this.inWorld,
            null,
            Set.of(EventName.HOTBAR_CHANGED, EventName.SCREEN_CHANGED),
            ConditionContext.EMPTY));
    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            conditions,
            this.inWorld,
            null,
            Set.of(EventName.SCREEN_CHANGED),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("An event condition naming one event ignores its siblings")
  void eventConditionNamingOneEventIgnoresSiblings() {
    ConditionSet conditions =
        this.all(new StateCondition.EventReceived(Set.of(EventName.WORLD_CHANGED)));

    Assertions.assertTrue(
        ConditionEvaluator.satisfied(
            conditions,
            this.inWorld,
            null,
            Set.of(EventName.WORLD_CHANGED),
            ConditionContext.EMPTY));
    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            conditions,
            this.inWorld,
            null,
            Set.of(EventName.WORLD_TIME_CHANGED),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A dimension condition only matches the dimension of a loaded world")
  void dimensionConditionMatchesTheLoadedWorld() {
    Assertions.assertTrue(this.satisfied(new StateCondition.DimensionIs("minecraft:overworld")));
    Assertions.assertFalse(this.satisfied(new StateCondition.DimensionIs("minecraft:the_end")));
    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            this.all(new StateCondition.DimensionIs("minecraft:overworld")),
            this.atMenu,
            null,
            Set.of(),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A hotbar condition compares the selected slot")
  void hotbarConditionComparesTheSelectedSlot() {
    Assertions.assertTrue(this.satisfied(new StateCondition.HotbarSlotIs(2)));
    Assertions.assertFalse(this.satisfied(new StateCondition.HotbarSlotIs(3)));
  }

  @Test
  @DisplayName("A target block condition matches on the id, the position or both")
  void targetBlockConditionMatchesIdAndPosition() {
    BlockPositionSnapshot position = new BlockPositionSnapshot(10, 63, -3);

    Assertions.assertTrue(
        this.satisfied(new StateCondition.TargetBlockIs("minecraft:stone", null)));
    Assertions.assertTrue(this.satisfied(new StateCondition.TargetBlockIs(null, position)));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.TargetBlockIs("minecraft:stone", position)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.TargetBlockIs("minecraft:dirt", null)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.TargetBlockIs(null, new BlockPositionSnapshot(0, 0, 0))));
  }

  @Test
  @DisplayName("A target block condition never matches an entity")
  void targetBlockConditionNeverMatchesAnEntity() {
    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            this.all(new StateCondition.TargetBlockIs("minecraft:stone", null)),
            SnapshotFixtures.inWorldLookingAt(SnapshotFixtures.entityTarget()),
            null,
            Set.of(),
            ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A day time condition wraps around midnight")
  void dayTimeConditionWrapsAroundMidnight() {
    Assertions.assertTrue(this.satisfied(new StateCondition.DayTimeWithin(0L, 12000L)));
    Assertions.assertFalse(this.satisfied(new StateCondition.DayTimeWithin(12001L, 23999L)));
    Assertions.assertTrue(this.satisfied(new StateCondition.DayTimeWithin(23000L, 7000L)));
    Assertions.assertFalse(this.satisfied(new StateCondition.DayTimeWithin(23000L, 1000L)));
  }

  @Test
  @DisplayName("An item condition reads the hotbar, the inventory and the carried stack")
  void itemConditionReadsHotbarInventoryAndCursor() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.ItemInSlot(0, "minecraft:stone_sword", 1)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.ItemInSlot(0, "minecraft:stone_sword", 2)));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.ItemInSlot(13, "minecraft:cobblestone", null)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.ItemInSlot(13, "minecraft:dirt", null)));
    Assertions.assertTrue(
        this.satisfied(
            new StateCondition.ItemInSlot(
                InventorySnapshot.CURSOR_SLOT, ItemStackSnapshot.AIR_ITEM, null)));
  }

  @Test
  @DisplayName("A settled condition needs a stable screen and an empty client queue")
  void settledConditionNeedsStableScreenAndEmptyQueue() {
    StateCondition settled = new StateCondition.Settled(5L);

    Assertions.assertTrue(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 5L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 4L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 5L, 1)));
  }

  @Test
  @DisplayName("An unresolved tick condition fails loudly instead of waiting forever")
  void unresolvedTickConditionFailsLoudly() {
    Assertions.assertThrows(
        IllegalStateException.class, () -> this.satisfied(new StateCondition.TicksElapsed(5L)));
  }

  @Test
  @DisplayName("All needs every condition, any needs a single one")
  void allNeedsEveryConditionAnyNeedsOne() {
    List<StateCondition> mixed =
        List.of(new StateCondition.WorldLoaded(true), new StateCondition.HealthAtLeast(20.0f));

    Assertions.assertFalse(
        ConditionEvaluator.satisfied(
            new ConditionSet(mixed, true), this.inWorld, null, Set.of(), ConditionContext.EMPTY));
    Assertions.assertTrue(
        ConditionEvaluator.satisfied(
            new ConditionSet(mixed, false), this.inWorld, null, Set.of(), ConditionContext.EMPTY));
  }

  private boolean satisfied(StateCondition condition) {
    return this.satisfied(condition, null);
  }

  private boolean satisfied(StateCondition condition, GuiSnapshot gui) {
    return ConditionEvaluator.satisfied(
        this.all(condition), this.inWorld, gui, Set.of(), ConditionContext.EMPTY);
  }

  private boolean satisfiedWithContext(StateCondition condition, ConditionContext context) {
    return ConditionEvaluator.satisfied(this.all(condition), this.inWorld, null, Set.of(), context);
  }

  private StateCondition widget(String text) {
    return new StateCondition.WidgetPresent(text, null);
  }

  private ConditionSet all(StateCondition... conditions) {
    return new ConditionSet(List.of(conditions), true);
  }

  private RuntimeSnapshot withScreen(ScreenSnapshot screen) {
    return SnapshotFixtures.snapshot(
        SnapshotFixtures.SEQUENCE,
        ConnectionMode.SINGLEPLAYER,
        SnapshotFixtures.player(),
        SnapshotFixtures.hotbar(),
        screen);
  }
}
