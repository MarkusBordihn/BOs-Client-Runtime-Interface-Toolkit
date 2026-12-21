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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ChatMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.InventorySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ItemStackSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import java.time.Duration;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionEvaluatorTest {

  private static final BlockPositionSnapshot LEVER_POSITION = new BlockPositionSnapshot(-4, 64, 7);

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
        this.satisfiedIn(
            this.withScreen(ScreenSnapshot.CLOSED),
            new StateCondition.ScreenIs(StateCondition.NO_SCREEN)));
  }

  @Test
  @DisplayName("A negated screen condition holds for any other screen, none for any open screen")
  void negatedScreenConditionHoldsForOtherScreens() {
    Assertions.assertTrue(this.satisfied(new StateCondition.ScreenNot("minecraft:title")));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.ScreenNot(SnapshotFixtures.containerScreen().id())));
    Assertions.assertTrue(this.satisfied(new StateCondition.ScreenNot(StateCondition.NO_SCREEN)));
    Assertions.assertFalse(
        this.satisfiedIn(
            this.withScreen(ScreenSnapshot.CLOSED),
            new StateCondition.ScreenNot(StateCondition.NO_SCREEN)));
  }

  @Test
  @DisplayName("A screen class condition holds for the screen class and its superclasses only")
  void screenInstanceOfHoldsForTheClassHierarchy() {
    StateCondition inventoryScreen =
        new StateCondition.ScreenInstanceOf(
            "net.minecraft.client.gui.screens.inventory.InventoryScreen");

    Assertions.assertTrue(this.satisfied(inventoryScreen));
    Assertions.assertTrue(
        this.satisfied(
            new StateCondition.ScreenInstanceOf(
                "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen")));
    Assertions.assertFalse(
        this.satisfied(
            new StateCondition.ScreenInstanceOf("net.minecraft.client.gui.screens.TitleScreen")));
    Assertions.assertFalse(
        this.satisfiedIn(this.withScreen(ScreenSnapshot.CLOSED), inventoryScreen));
  }

  @Test
  @DisplayName("World and player conditions follow the connection mode")
  void worldAndPlayerConditionsFollowConnectionMode() {
    Assertions.assertTrue(this.satisfied(new StateCondition.WorldLoaded(true)));
    Assertions.assertTrue(this.satisfied(new StateCondition.PlayerAvailable(true)));
    Assertions.assertTrue(this.satisfiedIn(this.atMenu, new StateCondition.WorldLoaded(false)));
    Assertions.assertTrue(
        this.satisfiedIn(this.atMenu, new StateCondition.PlayerAvailable(false)));
  }

  @Test
  @DisplayName("A resources condition follows the loading overlay, with or without a screen")
  void resourcesConditionFollowsLoadingOverlay() {
    Assertions.assertTrue(this.satisfied(new StateCondition.ResourcesLoaded(true)));
    Assertions.assertTrue(
        this.satisfiedIn(
            this.withScreen(ScreenSnapshot.CLOSED.withLoadingOverlay(true)),
            new StateCondition.ResourcesLoaded(false)));
    Assertions.assertFalse(
        this.satisfiedIn(
            this.withScreen(SnapshotFixtures.titleScreen().withLoadingOverlay(true)),
            new StateCondition.ResourcesLoaded(true)));
  }

  @Test
  @DisplayName("Resources never count as loaded before the first state capture")
  void resourcesConditionNeedsAStateCapture() {
    Assertions.assertFalse(
        this.satisfiedIn(RuntimeSnapshot.EMPTY, new StateCondition.ResourcesLoaded(true)));
  }

  @Test
  @DisplayName("A position condition measures the distance to the center")
  void positionConditionMeasuresDistance() {
    PositionSnapshot center = new PositionSnapshot(10.5, 64.0, -7.25);

    Assertions.assertTrue(this.satisfied(new StateCondition.PositionWithin(center, 2.0)));
    Assertions.assertFalse(this.satisfied(new StateCondition.PositionWithin(center, 1.5)));
  }

  @Test
  @DisplayName("A moved distance must exceed the distance from the origin")
  void movedDistanceMustExceedTheDistanceFromTheOrigin() {
    PositionSnapshot origin = new PositionSnapshot(10.5, 64.0, -7.25);

    Assertions.assertTrue(this.satisfied(new StateCondition.MovedBeyond(1.5, origin)));
    Assertions.assertFalse(this.satisfied(new StateCondition.MovedBeyond(2.0, origin)));
    Assertions.assertFalse(
        this.satisfiedIn(this.atMenu, new StateCondition.MovedBeyond(0.1, PositionSnapshot.ZERO)));
  }

  @Test
  @DisplayName("A moved distance without a resolved origin fails loudly")
  void unresolvedMovedDistanceFailsLoudly() {
    Assertions.assertThrows(
        IllegalStateException.class,
        () -> this.satisfied(new StateCondition.MovedBeyond(1.0, null)));
  }

  @Test
  @DisplayName("A rotation condition compares yaw across the seam and pitch within the tolerance")
  void rotationConditionComparesYawAcrossTheSeam() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.RotationWithin(new RotationSnapshot(90F, -12.5F), 1F)));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.RotationWithin(new RotationSnapshot(-270F, -12F), 1F)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.RotationWithin(new RotationSnapshot(80F, -12.5F), 5F)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.RotationWithin(new RotationSnapshot(90F, 0F), 5F)));
  }

  @Test
  @DisplayName("A target kind condition names what the crosshair hits")
  void targetKindConditionNamesWhatTheCrosshairHits() {
    Assertions.assertTrue(this.satisfied(new StateCondition.TargetKindIs(TargetKind.BLOCK)));
    Assertions.assertFalse(this.satisfied(new StateCondition.TargetKindIs(TargetKind.ENTITY)));
  }

  @Test
  @DisplayName("A crack stage condition holds from that stage on and fails while not mining")
  void destroyStageConditionHoldsFromThatStageOn() {
    RuntimeSnapshot mining =
        SnapshotFixtures.inWorldLookingAt(
            new TargetSnapshot.Block(
                "minecraft:stone", new BlockPositionSnapshot(10, 63, -3), BlockSide.UP, 3.2d, 4));

    Assertions.assertTrue(this.satisfiedIn(mining, new StateCondition.DestroyStageAtLeast(4)));
    Assertions.assertFalse(this.satisfiedIn(mining, new StateCondition.DestroyStageAtLeast(5)));
    Assertions.assertFalse(this.satisfied(new StateCondition.DestroyStageAtLeast(0)));
  }

  @Test
  @DisplayName("A negated condition holds exactly when the inner condition fails")
  void negatedConditionHoldsWhenTheInnerConditionFails() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.Not(new StateCondition.TargetKindIs(TargetKind.ENTITY))));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.Not(new StateCondition.TargetKindIs(TargetKind.BLOCK))));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.Not(new StateCondition.DestroyStageAtLeast(0))));
  }

  @Test
  @DisplayName("Rendered chunks are only reported inside a world")
  void renderedChunksAreOnlyReportedInsideAWorld() {
    Assertions.assertTrue(this.satisfied(new StateCondition.ChunksRendered(true)));
    Assertions.assertFalse(this.satisfied(new StateCondition.ChunksRendered(false)));
    Assertions.assertFalse(this.satisfiedIn(this.atMenu, new StateCondition.ChunksRendered(true)));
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
  @DisplayName("A fire condition matches the fire state of the own player")
  void playerOnFireMatchesFireState() {
    Assertions.assertTrue(this.satisfied(new StateCondition.PlayerOnFire(false)));
    Assertions.assertFalse(this.satisfied(new StateCondition.PlayerOnFire(true)));
  }

  @Test
  @DisplayName("An effect condition matches an active or missing effect and lists the active ones")
  void playerEffectMatchesActiveOrMissingEffect() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.PlayerEffect("minecraft:speed", true)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.PlayerEffect("minecraft:speed", false)));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.PlayerEffect("minecraft:poison", false)));
    ConditionOutcome outcome =
        this.outcomeOf(
            this.inWorld, new StateCondition.PlayerEffect("minecraft:poison", true), null);
    Assertions.assertEquals("minecraft:poison", outcome.expected());
    Assertions.assertEquals("minecraft:speed", outcome.actual());
  }

  @Test
  @DisplayName("A shoulder condition matches any or a named shoulder entity on either side")
  void playerShoulderMatchesEitherSide() {
    Assertions.assertTrue(this.satisfied(new StateCondition.PlayerShoulder(null, true)));
    Assertions.assertTrue(
        this.satisfied(new StateCondition.PlayerShoulder("minecraft:parrot", true)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.PlayerShoulder("minecraft:cat", true)));
    Assertions.assertFalse(this.satisfied(new StateCondition.PlayerShoulder(null, false)));
    ConditionOutcome outcome =
        this.outcomeOf(this.inWorld, new StateCondition.PlayerShoulder(null, false), null);
    Assertions.assertEquals("no shoulder entity", outcome.expected());
    Assertions.assertEquals("left minecraft:parrot, right none", outcome.actual());
  }

  @Test
  @DisplayName("Player fire, effect and shoulder conditions never match without a player")
  void playerStateConditionsNeedAPlayer() {
    List<StateCondition> conditions =
        List.of(
            new StateCondition.PlayerOnFire(false),
            new StateCondition.PlayerEffect("minecraft:speed", false),
            new StateCondition.PlayerShoulder(null, false));

    for (StateCondition condition : conditions) {
      ConditionOutcome outcome = this.outcomeOf(this.atMenu, condition, null);
      Assertions.assertFalse(outcome.matched());
      Assertions.assertEquals(ConditionOutcome.UNKNOWN, outcome.actual());
    }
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
  @DisplayName("A widget condition with enabled matches only that state")
  void widgetConditionMatchesEnabledState() {
    GuiSnapshot gui = GuiFixtures.screen();

    Assertions.assertTrue(this.satisfied(this.widget(this.text("Cancel"), false), gui));
    Assertions.assertFalse(this.satisfied(this.widget(this.text("Cancel"), true), gui));
    Assertions.assertTrue(
        this.satisfied(this.widget(this.text(GuiFixtures.BUTTON_TEXT), true), gui));
  }

  @Test
  @DisplayName("A widget condition with index counts the visible matches from 0")
  void widgetConditionCountsVisibleMatches() {
    GuiSnapshot gui = GuiFixtures.screen();

    Assertions.assertTrue(
        this.satisfied(
            this.widget(new WidgetTarget.ByText(GuiFixtures.AMBIGUOUS_TEXT, 1), null), gui));
    Assertions.assertFalse(
        this.satisfied(
            this.widget(new WidgetTarget.ByText(GuiFixtures.AMBIGUOUS_TEXT, 2), null), gui));
    Assertions.assertTrue(
        this.satisfied(
            this.widget(new WidgetTarget.ByTranslationKey("gui.cancel", 0), false), gui));
    Assertions.assertFalse(
        this.satisfied(this.widget(new WidgetTarget.ByTranslationKey("gui.cancel", 0), true), gui));
  }

  @Test
  @DisplayName("A widget condition finds a widget by id, slot and position")
  void widgetConditionFindsByIdSlotAndPosition() {
    GuiSnapshot gui = GuiFixtures.container();

    Assertions.assertTrue(
        this.satisfied(this.widget(new WidgetTarget.ById(GuiFixtures.BUTTON_ID), true), gui));
    Assertions.assertFalse(
        this.satisfied(
            this.widget(new WidgetTarget.ById(GuiFixtures.HIDDEN_BUTTON_ID), null), gui));
    Assertions.assertTrue(
        this.satisfied(this.widget(new WidgetTarget.BySlot(GuiFixtures.EMPTY_SLOT), null), gui));
    Assertions.assertFalse(this.satisfied(this.widget(new WidgetTarget.BySlot(9), null), gui));
    Assertions.assertTrue(
        this.satisfied(this.widget(new WidgetTarget.ByPosition(15.0d, 25.0d), true), gui));
    Assertions.assertFalse(
        this.satisfied(this.widget(new WidgetTarget.ByPosition(15.0d, 205.0d), null), gui));
  }

  @Test
  @DisplayName("A layout issue names a widget without text by its class")
  void layoutIssueNamesTextlessWidgetByClass() {
    GuiSnapshot gui =
        new GuiSnapshot(
            SnapshotFixtures.titleScreen(),
            true,
            List.of(
                GuiFixtures.editBox("w:8", GuiFixtures.EDIT_BOX_BOUNDS, false, ""),
                GuiFixtures.editBox("w:9", GuiFixtures.EDIT_BOX_BOUNDS, false, "")),
            List.of(),
            false,
            true);
    StateCondition layoutClean =
        new StateCondition.LayoutClean(EnumSet.allOf(LayoutCheck.class), Set.of());

    String actual = this.outcomeOf(this.inWorld, layoutClean, gui).actual();

    Assertions.assertTrue(actual.contains("w:9 at 10,110 100x20 [EditBox]"), actual);
  }

  @Test
  @DisplayName("A layout condition reports each issue and holds once they are ignored")
  void layoutConditionReportsIssues() {
    GuiSnapshot gui = GuiFixtures.screen();
    StateCondition layoutClean =
        new StateCondition.LayoutClean(EnumSet.allOf(LayoutCheck.class), Set.of());
    StateCondition ignoringClipped =
        new StateCondition.LayoutClean(
            EnumSet.allOf(LayoutCheck.class), Set.of(GuiFixtures.CLIPPED_BUTTON_ID));

    String actual = this.outcomeOf(this.inWorld, layoutClean, gui).actual();

    Assertions.assertTrue(actual.contains("outside " + GuiFixtures.CLIPPED_BUTTON_ID + " at"));
    Assertions.assertTrue(actual.contains("textOverflow " + GuiFixtures.CLIPPED_BUTTON_ID + " at"));
    Assertions.assertFalse(this.satisfied(layoutClean, gui));
    Assertions.assertTrue(this.satisfied(ignoringClipped, gui));
    Assertions.assertFalse(this.satisfied(ignoringClipped, null));
  }

  @Test
  @DisplayName("A layout outcome names a cut widget list and an ignored id matching nothing")
  void layoutOutcomeNamesTruncationAndUnmatchedIgnore() {
    GuiSnapshot screen = GuiFixtures.screen();
    GuiSnapshot truncated =
        new GuiSnapshot(
            screen.screen(), screen.closeOnEscape(), screen.widgets(), screen.slots(), true, true);
    StateCondition layoutClean =
        new StateCondition.LayoutClean(
            EnumSet.allOf(LayoutCheck.class), Set.of(GuiFixtures.CLIPPED_BUTTON_ID, "w:99"));

    String actual = this.outcomeOf(this.inWorld, layoutClean, truncated).actual();

    Assertions.assertTrue(
        actual.contains("only the first " + screen.widgets().size() + " widgets checked"), actual);
    Assertions.assertTrue(actual.contains("ignore matches no widget: w:99"), actual);
  }

  @Test
  @DisplayName("An event condition reads the events received since the wait started")
  void eventConditionReadsReceivedEvents() {
    StateCondition hotbarEvents = StateCondition.EventReceived.of(EventName.of(EventFamily.HOTBAR));

    Assertions.assertTrue(
        this.satisfiedAfter(hotbarEvents, EventName.HOTBAR_CHANGED, EventName.SCREEN_CHANGED));
    Assertions.assertFalse(this.satisfiedAfter(hotbarEvents, EventName.SCREEN_CHANGED));
  }

  @Test
  @DisplayName("A chat message condition matches text, pattern and overlay of received messages")
  void chatMessageConditionMatchesReceivedMessages() {
    ConditionContext received =
        ConditionContext.EMPTY.withChatMessages(
            List.of(new ChatMessage("<Dev> hello", false), new ChatMessage("Burning", true)));

    Assertions.assertTrue(
        this.satisfiedWithContext(
            new StateCondition.ChatMessageReceived("hello", null, null), received));
    Assertions.assertTrue(
        this.satisfiedWithContext(
            new StateCondition.ChatMessageReceived(null, "^<\\w+> hel+o$", false), received));
    Assertions.assertTrue(
        this.satisfiedWithContext(
            new StateCondition.ChatMessageReceived("Burning", null, true), received));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.ChatMessageReceived("Burning", null, false), received));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.ChatMessageReceived("HELLO", null, null), received));
  }

  @Test
  @DisplayName("A backtracking chat pattern stops at its time budget instead of hanging")
  void backtrackingChatPatternStopsAtBudget() {
    ConditionContext received =
        ConditionContext.EMPTY.withChatMessages(List.of(new ChatMessage("a".repeat(200), false)));
    StateCondition backtracking = new StateCondition.ChatMessageReceived(null, "(.*a){20}b", null);

    Assertions.assertTimeoutPreemptively(
        Duration.ofSeconds(10),
        () ->
            Assertions.assertThrows(
                PatternTimeoutException.class,
                () -> this.satisfiedWithContext(backtracking, received)));
  }

  @Test
  @DisplayName("A chat message outcome names the latest message or none")
  void chatMessageOutcomeNamesLatestMessage() {
    StateCondition joined = new StateCondition.ChatMessageReceived("joined", null, null);

    Assertions.assertEquals(
        ConditionOutcome.NONE,
        this.outcomeOf(this.inWorld, joined, null, ConditionContext.EMPTY).actual());
    Assertions.assertEquals(
        "1 messages, latest \"a b\"",
        this.outcomeOf(
                this.inWorld,
                joined,
                null,
                ConditionContext.EMPTY.withChatMessages(List.of(new ChatMessage("a\nb", false))))
            .actual());
  }

  @Test
  @DisplayName("An event condition naming one event ignores its siblings")
  void eventConditionNamingOneEventIgnoresSiblings() {
    StateCondition worldChanged = StateCondition.EventReceived.of(Set.of(EventName.WORLD_CHANGED));

    Assertions.assertTrue(this.satisfiedAfter(worldChanged, EventName.WORLD_CHANGED));
    Assertions.assertFalse(this.satisfiedAfter(worldChanged, EventName.WORLD_TIME_CHANGED));
  }

  @Test
  @DisplayName("A dimension condition only matches the dimension of a loaded world")
  void dimensionConditionMatchesTheLoadedWorld() {
    Assertions.assertTrue(this.satisfied(new StateCondition.DimensionIs("minecraft:overworld")));
    Assertions.assertFalse(this.satisfied(new StateCondition.DimensionIs("minecraft:the_end")));
    Assertions.assertFalse(
        this.satisfiedIn(this.atMenu, new StateCondition.DimensionIs("minecraft:overworld")));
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
        this.satisfiedIn(
            SnapshotFixtures.inWorldLookingAt(SnapshotFixtures.entityTarget()),
            new StateCondition.TargetBlockIs("minecraft:stone", null)));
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
  @DisplayName("An item count condition adds up the item over the whole inventory")
  void itemCountConditionAddsUpTheWholeInventory() {
    Assertions.assertTrue(
        this.satisfied(new StateCondition.ItemCount("minecraft:cobblestone", 42)));
    Assertions.assertFalse(
        this.satisfied(new StateCondition.ItemCount("minecraft:cobblestone", 43)));
    Assertions.assertTrue(this.satisfied(new StateCondition.ItemCount("minecraft:dirt", 0)));
    Assertions.assertFalse(this.satisfied(new StateCondition.ItemCount("minecraft:dirt", 1)));
  }

  @Test
  @DisplayName("A settled condition needs a stable screen and an empty client queue")
  void settledConditionNeedsStableScreenAndEmptyQueue() {
    StateCondition settled = new StateCondition.Settled(5L);

    Assertions.assertTrue(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 5L, 0L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 4L, 0L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            settled, new ConditionContext(SnapshotFixtures.SEQUENCE - 5L, 0L, 1)));
  }

  @Test
  @DisplayName("A block condition matches the id and a subset of the inspected properties")
  void blockConditionMatchesIdAndPropertySubset() {
    BlockStateSnapshot lever =
        new BlockStateSnapshot(
            LEVER_POSITION,
            BlockAvailability.LOADED,
            "minecraft:lever",
            Map.of("face", "wall", "powered", "true"));
    ConditionContext context = ConditionContext.EMPTY.withBlocks(Map.of(LEVER_POSITION, lever));

    Assertions.assertTrue(
        this.satisfiedWithContext(
            this.blockState("minecraft:lever", Map.of("powered", "true")), context));
    Assertions.assertTrue(this.satisfiedWithContext(this.blockState(null, Map.of()), context));
    Assertions.assertFalse(
        this.satisfiedWithContext(this.blockState("minecraft:stone_button", Map.of()), context));
    Assertions.assertFalse(
        this.satisfiedWithContext(this.blockState(null, Map.of("powered", "false")), context));
    Assertions.assertFalse(
        this.satisfiedWithContext(this.blockState(null, Map.of("age", "3")), context));
  }

  @Test
  @DisplayName("A block that is unloaded or was never inspected matches no block condition")
  void unloadedOrMissingBlockMatchesNothing() {
    ConditionContext unloaded =
        ConditionContext.EMPTY.withBlocks(
            Map.of(
                LEVER_POSITION,
                BlockStateSnapshot.unavailable(LEVER_POSITION, BlockAvailability.UNLOADED)));

    Assertions.assertFalse(this.satisfiedWithContext(this.blockState(null, Map.of()), unloaded));
    Assertions.assertFalse(
        this.satisfiedWithContext(this.blockState(null, Map.of()), ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("An entity condition matches a present or absent entity and names the nearest one")
  void entityConditionMatchesPresentOrAbsentEntity() {
    EntityQuery villagers = new EntityQuery(16, "minecraft:villager", null, 1);
    EntitySnapshot villager =
        SnapshotFixtures.entity("00000000-0000-0000-0000-000000000001", "minecraft:villager", 3.5d);
    ConditionContext withVillager =
        ConditionContext.EMPTY.withEntities(
            Map.of(villagers, new EntityListSnapshot(true, List.of(villager), false)));
    ConditionContext withoutVillager =
        ConditionContext.EMPTY.withEntities(
            Map.of(villagers, new EntityListSnapshot(true, List.of(), false)));

    Assertions.assertTrue(
        this.satisfiedWithContext(new StateCondition.EntityPresent(villagers, true), withVillager));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.EntityPresent(villagers, false), withVillager));
    Assertions.assertTrue(
        this.satisfiedWithContext(
            new StateCondition.EntityPresent(villagers, false), withoutVillager));
    ConditionOutcome outcome =
        this.outcomeOf(
            this.inWorld, new StateCondition.EntityPresent(villagers, false), null, withVillager);
    Assertions.assertEquals("no minecraft:villager within 16 blocks", outcome.expected());
    Assertions.assertEquals(
        "minecraft:villager 00000000-0000-0000-0000-000000000001 3.5 blocks away",
        outcome.actual());
  }

  @Test
  @DisplayName("An entity condition with fire and vehicle filters skips entities not matching")
  void entityConditionFiltersByFireAndVehicle() {
    String horse = "00000000-0000-0000-0000-0000000000a1";
    List<EntitySnapshot> candidates =
        List.of(
            SnapshotFixtures.entity(
                "00000000-0000-0000-0000-000000000001", "minecraft:zombie", 2.0d, false, horse),
            SnapshotFixtures.entity(
                "00000000-0000-0000-0000-000000000002", "minecraft:zombie", 4.0d, true, null),
            SnapshotFixtures.entity(
                "00000000-0000-0000-0000-000000000003", "minecraft:zombie", 6.0d, true, horse));

    Assertions.assertEquals(
        List.of("00000000-0000-0000-0000-000000000002", "00000000-0000-0000-0000-000000000003"),
        nearestUuids(candidates, new EntityQuery(16, null, null, 8, true, null)));
    Assertions.assertEquals(
        List.of("00000000-0000-0000-0000-000000000003"),
        nearestUuids(candidates, new EntityQuery(16, null, null, 8, true, horse)));
  }

  @Test
  @DisplayName("An entity query with a custom name keeps only the entity whose name tag matches")
  void entityQueryFiltersByCustomName() {
    List<EntitySnapshot> candidates =
        List.of(
            SnapshotFixtures.namedEntity(
                "00000000-0000-0000-0000-000000000001", "minecraft:villager", "Bob", 2.0d),
            SnapshotFixtures.namedEntity(
                "00000000-0000-0000-0000-000000000002", "minecraft:villager", "bob", 3.0d),
            SnapshotFixtures.entity(
                "00000000-0000-0000-0000-000000000003", "minecraft:villager", 4.0d));

    Assertions.assertEquals(
        List.of("00000000-0000-0000-0000-000000000001"),
        nearestUuids(candidates, new EntityQuery(16, null, null, 8, null, null, "Bob")));
  }

  @Test
  @DisplayName("Without a world or an inspection no entity condition matches, not even an absence")
  void entityConditionWithoutWorldOrInspectionMatchesNothing() {
    EntityQuery villagers = new EntityQuery(16, "minecraft:villager", null, 1);
    ConditionContext noWorld =
        ConditionContext.EMPTY.withEntities(Map.of(villagers, EntityListSnapshot.NO_WORLD));

    Assertions.assertFalse(
        this.satisfiedWithContext(new StateCondition.EntityPresent(villagers, false), noWorld));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.EntityPresent(villagers, false), ConditionContext.EMPTY));
  }

  @Test
  @DisplayName("A block lies within reach up to 64 blocks from its centre")
  void blockLiesWithinReachUpToItsCentre() {
    Assertions.assertTrue(BlockInspector.withinRange(-3.5d, 64.5d, 71.5d, LEVER_POSITION));
    Assertions.assertFalse(BlockInspector.withinRange(-3.5d, 64.5d, 71.6d, LEVER_POSITION));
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

  private static List<String> nearestUuids(List<EntitySnapshot> candidates, EntityQuery query) {
    return EntityInspector.nearest(candidates, query).entities().stream()
        .map(EntitySnapshot::uuid)
        .toList();
  }

  private boolean satisfied(StateCondition condition) {
    return this.satisfied(condition, null);
  }

  private boolean satisfiedAfter(StateCondition condition, EventName... receivedEvents) {
    Set<String> received =
        Arrays.stream(receivedEvents).map(EventName::wireName).collect(Collectors.toSet());
    return ConditionEvaluator.satisfied(
        this.all(condition), this.inWorld, null, received, ConditionContext.EMPTY);
  }

  private ConditionOutcome outcomeOf(
      RuntimeSnapshot snapshot, StateCondition condition, GuiSnapshot gui) {
    return this.outcomeOf(snapshot, condition, gui, ConditionContext.EMPTY);
  }

  private ConditionOutcome outcomeOf(
      RuntimeSnapshot snapshot,
      StateCondition condition,
      GuiSnapshot gui,
      ConditionContext context) {
    return ConditionEvaluator.inspect(this.all(condition), snapshot, gui, Set.of(), context).get(0);
  }

  private boolean satisfiedIn(RuntimeSnapshot snapshot, StateCondition condition) {
    return ConditionEvaluator.satisfied(
        this.all(condition), snapshot, null, Set.of(), ConditionContext.EMPTY);
  }

  private boolean satisfied(StateCondition condition, GuiSnapshot gui) {
    return ConditionEvaluator.satisfied(
        this.all(condition), this.inWorld, gui, Set.of(), ConditionContext.EMPTY);
  }

  private StateCondition blockState(String id, Map<String, String> properties) {
    return new StateCondition.BlockStateIs(LEVER_POSITION, id, properties);
  }

  private boolean satisfiedWithContext(StateCondition condition, ConditionContext context) {
    return ConditionEvaluator.satisfied(this.all(condition), this.inWorld, null, Set.of(), context);
  }

  private StateCondition widget(String text) {
    return this.widget(this.text(text), null);
  }

  private StateCondition widget(WidgetTarget target, Boolean enabled) {
    return new StateCondition.WidgetPresent(target, enabled);
  }

  private WidgetTarget text(String text) {
    return new WidgetTarget.ByText(text, WidgetTarget.NO_INDEX);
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

  @Test
  @DisplayName("A still player is counted from the request and from the last move")
  void playerStillCountsFromTheRequestAndTheLastMove() {
    long sequence = SnapshotFixtures.SEQUENCE;

    Assertions.assertTrue(
        this.satisfiedWithContext(
            new StateCondition.PlayerStill(5L, sequence - 5L),
            new ConditionContext(0L, sequence - 5L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.PlayerStill(5L, sequence - 4L),
            new ConditionContext(0L, sequence - 50L, 0)));
    Assertions.assertFalse(
        this.satisfiedWithContext(
            new StateCondition.PlayerStill(5L, sequence - 50L),
            new ConditionContext(0L, sequence - 4L, 0)));
  }

  @Test
  @DisplayName("Air and ground conditions read the own player")
  void airAndGroundConditionsReadTheOwnPlayer() {
    Assertions.assertTrue(this.satisfied(new StateCondition.AirAtLeast(300)));
    Assertions.assertFalse(this.satisfied(new StateCondition.AirAtLeast(301)));
    Assertions.assertTrue(this.satisfied(new StateCondition.OnGround(true)));
    Assertions.assertFalse(this.satisfied(new StateCondition.OnGround(false)));
  }
}
