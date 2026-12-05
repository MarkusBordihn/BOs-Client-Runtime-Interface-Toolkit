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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.LayoutCheck;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RotationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.TargetKind;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionParserTest {

  @Test
  @DisplayName("Every condition name is parsed into its own type")
  void everyConditionNameIsParsed() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"sequenceAbove\":42},"
                + "{\"screen\":\"minecraft:title\"},"
                + "{\"worldLoaded\":true},"
                + "{\"playerAvailable\":true},"
                + "{\"positionWithin\":{\"x\":1,\"y\":2,\"z\":3,\"radius\":0.5}},"
                + "{\"healthAtLeast\":15.5},"
                + "{\"widgetPresent\":{\"translationKey\":\"gui.done\"}},"
                + "{\"eventReceived\":\"player.health\"},"
                + "{\"dimension\":\"minecraft:the_end\"},"
                + "{\"resourcesLoaded\":true}]}");

    Assertions.assertTrue(conditions.requireAll());
    Assertions.assertEquals(new StateCondition.SequenceAbove(42L), conditions.conditions().get(0));
    Assertions.assertEquals(
        new StateCondition.ScreenIs("minecraft:title"), conditions.conditions().get(1));
    Assertions.assertEquals(new StateCondition.WorldLoaded(true), conditions.conditions().get(2));
    Assertions.assertEquals(
        new StateCondition.PlayerAvailable(true), conditions.conditions().get(3));
    Assertions.assertEquals(0.5, this.positionWithin(conditions, 4).radius());
    Assertions.assertEquals(
        new StateCondition.HealthAtLeast(15.5f), conditions.conditions().get(5));
    Assertions.assertEquals(
        new StateCondition.WidgetPresent(
            new WidgetTarget.ByTranslationKey("gui.done", WidgetTarget.NO_INDEX), null),
        conditions.conditions().get(6));
    Assertions.assertEquals(
        StateCondition.EventReceived.of(EventName.of(EventFamily.PLAYER_HEALTH)),
        conditions.conditions().get(7));
    Assertions.assertEquals(
        new StateCondition.DimensionIs("minecraft:the_end"), conditions.conditions().get(8));
    Assertions.assertEquals(
        new StateCondition.ResourcesLoaded(true), conditions.conditions().get(9));
  }

  @Test
  @DisplayName("Hotbar, target, day time, slot, tick and settle conditions are parsed")
  void stateConditionsAreParsed() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"hotbarSlot\":3},"
                + "{\"targetBlock\":{\"id\":\"minecraft:stone\","
                + "\"position\":{\"x\":1,\"y\":2,\"z\":3}}},"
                + "{\"dayTimeWithin\":{\"from\":23000,\"to\":1000}},"
                + "{\"itemInSlot\":{\"slot\":13,\"item\":\"minecraft:cobblestone\",\"count\":42}},"
                + "{\"ticksElapsed\":20},"
                + "{\"settled\":{\"ticks\":5}}]}");

    Assertions.assertEquals(new StateCondition.HotbarSlotIs(3), conditions.conditions().get(0));
    Assertions.assertEquals(
        new StateCondition.TargetBlockIs("minecraft:stone", new BlockPositionSnapshot(1, 2, 3)),
        conditions.conditions().get(1));
    Assertions.assertEquals(
        new StateCondition.DayTimeWithin(23000L, 1000L), conditions.conditions().get(2));
    Assertions.assertEquals(
        new StateCondition.ItemInSlot(13, "minecraft:cobblestone", 42),
        conditions.conditions().get(3));
    Assertions.assertEquals(new StateCondition.TicksElapsed(20L), conditions.conditions().get(4));
    Assertions.assertEquals(new StateCondition.Settled(5L), conditions.conditions().get(5));
  }

  @Test
  @DisplayName("A value outside the range of the new conditions is refused")
  void valueOutsideTheRangeOfTheNewConditionsIsRefused() {
    this.assertRefused("{\"all\":[{\"hotbarSlot\":9}]}");
    this.assertRefused("{\"all\":[{\"hotbarSlot\":-1}]}");
    this.assertRefused("{\"all\":[{\"targetBlock\":{}}]}");
    this.assertRefused("{\"all\":[{\"targetBlock\":{\"position\":{\"x\":1,\"y\":2}}}]}");
    this.assertRefused("{\"all\":[{\"dayTimeWithin\":{\"from\":0,\"to\":24000}}]}");
    this.assertRefused("{\"all\":[{\"dayTimeWithin\":{\"from\":0}}]}");
    this.assertRefused("{\"all\":[{\"itemInSlot\":{\"slot\":41,\"item\":\"minecraft:stone\"}}]}");
    this.assertRefused("{\"all\":[{\"itemInSlot\":{\"slot\":0}}]}");
    this.assertRefused("{\"all\":[{\"itemInSlot\":{\"slot\":0,\"item\":\" \"}}]}");
    this.assertRefused("{\"all\":[{\"ticksElapsed\":0}]}");
    this.assertRefused("{\"all\":[{\"settled\":{\"ticks\":-1}}]}");
  }

  @Test
  @DisplayName("Movement, rotation, target kind and rendered chunks are parsed")
  void movementRotationTargetKindAndChunksAreParsed() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"movedBeyond\":2.5},"
                + "{\"rotationWithin\":{\"yaw\":90,\"pitch\":-30}},"
                + "{\"rotationWithin\":{\"yaw\":-45,\"pitch\":10,\"tolerance\":5}},"
                + "{\"targetKind\":\"entity\"},"
                + "{\"chunksRendered\":true}]}");

    Assertions.assertEquals(
        new StateCondition.MovedBeyond(2.5, null), conditions.conditions().get(0));
    Assertions.assertEquals(
        new StateCondition.RotationWithin(new RotationSnapshot(90F, -30F), 1F),
        conditions.conditions().get(1));
    Assertions.assertEquals(
        new StateCondition.RotationWithin(new RotationSnapshot(-45F, 10F), 5F),
        conditions.conditions().get(2));
    Assertions.assertEquals(
        new StateCondition.TargetKindIs(TargetKind.ENTITY), conditions.conditions().get(3));
    Assertions.assertEquals(
        new StateCondition.ChunksRendered(true), conditions.conditions().get(4));
    Assertions.assertTrue(conditions.requiresObservation());
  }

  @Test
  @DisplayName("A distance, rotation or target kind outside its range is refused")
  void movementRotationAndTargetKindOutsideTheirRangeAreRefused() {
    this.assertRefused("{\"all\":[{\"movedBeyond\":0}]}");
    this.assertRefused("{\"all\":[{\"movedBeyond\":-1}]}");
    this.assertRefused("{\"all\":[{\"rotationWithin\":{\"yaw\":0}}]}");
    this.assertRefused("{\"all\":[{\"rotationWithin\":{\"yaw\":0,\"pitch\":91}}]}");
    this.assertRefused(
        "{\"all\":[{\"rotationWithin\":{\"yaw\":0,\"pitch\":0,\"tolerance\":0}}]}");
    this.assertRefused(
        "{\"all\":[{\"rotationWithin\":{\"yaw\":0,\"pitch\":0,\"tolerance\":181}}]}");
    this.assertRefused("{\"all\":[{\"targetKind\":\"fluid\"}]}");
  }

  @Test
  @DisplayName("A crack stage outside 0 to 9 is refused")
  void destroyStageOutsideItsRangeIsRefused() {
    Assertions.assertEquals(
        new StateCondition.DestroyStageAtLeast(9),
        this.parse("{\"all\":[{\"destroyStageAtLeast\":9}]}").conditions().get(0));
    this.assertRefused("{\"all\":[{\"destroyStageAtLeast\":10}]}");
    this.assertRefused("{\"all\":[{\"destroyStageAtLeast\":-1}]}");
  }

  @Test
  @DisplayName("A negated condition wraps one state condition and keeps its demands")
  void negatedConditionWrapsOneStateCondition() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":[{\"not\":{\"blockState\":{\"position\":{\"x\":1,\"y\":2,\"z\":3},"
                + "\"id\":\"minecraft:air\"}}}]}");

    Assertions.assertInstanceOf(StateCondition.Not.class, conditions.conditions().get(0));
    Assertions.assertEquals(1, conditions.blockPositions().size());
  }

  @Test
  @DisplayName("A negated condition asks for the same inspections as the inner one")
  void negatedConditionAsksForTheInnerInspections() {
    ConditionSet entity =
        this.parse("{\"all\":[{\"not\":{\"entityPresent\":{\"type\":\"minecraft:pig\"}}}]}");
    ConditionSet item =
        this.parse(
            "{\"all\":[{\"not\":{\"itemCount\":{\"item\":\"minecraft:dirt\",\"atLeast\":1}}}]}");
    ConditionSet widget =
        this.parse("{\"all\":[{\"not\":{\"widgetPresent\":{\"text\":\"Done\"}}}]}");

    Assertions.assertTrue(entity.requiresEntityInspection());
    Assertions.assertEquals(
        Set.of(new EntityQuery(EntityQuery.DEFAULT_RADIUS, "minecraft:pig", null, 1)),
        entity.entityQueries());
    Assertions.assertTrue(item.requiresInventory());
    Assertions.assertTrue(widget.requiresScreenInspection());
    Assertions.assertFalse(widget.requiresInventory());
  }

  @Test
  @DisplayName("A nested negation or a condition that needs a wait cannot be negated")
  void nestedOrWaitOnlyNegationIsRefused() {
    this.assertRefused("{\"all\":[{\"not\":{\"not\":{\"screen\":\"minecraft:pause\"}}}]}");
    this.assertRefused("{\"all\":[{\"not\":{\"movedBeyond\":2}}]}");
    this.assertRefused("{\"all\":[{\"not\":{\"eventReceived\":\"screen.changed\"}}]}");
    this.assertRefused("{\"all\":[{\"not\":{\"chatMessage\":\"joined\"}}]}");
    this.assertRefused("{\"all\":[{\"not\":{}}]}");
    this.assertRefused("{\"all\":[{\"not\":{\"screen\":\"a\",\"noSuch\":\"b\"}}]}");
  }

  @Test
  @DisplayName("An item count is parsed, asks for the inventory and refuses a negative count")
  void itemCountIsParsedAndAsksForTheInventory() {
    ConditionSet conditions =
        this.parse("{\"all\":[{\"itemCount\":{\"item\":\"minecraft:stone\",\"atLeast\":3}}]}");

    Assertions.assertEquals(
        new StateCondition.ItemCount("minecraft:stone", 3), conditions.conditions().get(0));
    Assertions.assertTrue(conditions.requiresInventory());
    this.assertRefused("{\"all\":[{\"itemCount\":{\"item\":\"minecraft:stone\",\"atLeast\":-1}}]}");
    this.assertRefused("{\"all\":[{\"itemCount\":{\"item\":\"minecraft:stone\"}}]}");
    this.assertRefused("{\"all\":[{\"itemCount\":{\"atLeast\":1}}]}");
    this.assertRefused("{\"all\":[{\"itemCount\":{\"item\":\" \",\"atLeast\":1}}]}");
  }

  @Test
  @DisplayName("An entity condition is parsed with defaults and asks for entity inspection")
  void entityPresentIsParsedWithDefaults() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"entityPresent\":{\"type\":\"minecraft:villager\"}},"
                + "{\"entityPresent\":{\"uuid\":\"0A1B2C3D-0000-0000-0000-00000000E0C1\","
                + "\"radius\":4,\"present\":false}}]}");

    Assertions.assertEquals(
        new StateCondition.EntityPresent(
            new EntityQuery(EntityQuery.DEFAULT_RADIUS, "minecraft:villager", null, 1), true),
        conditions.conditions().get(0));
    Assertions.assertEquals(
        new StateCondition.EntityPresent(
            new EntityQuery(4, null, "0a1b2c3d-0000-0000-0000-00000000e0c1", 1), false),
        conditions.conditions().get(1));
    Assertions.assertTrue(conditions.requiresEntityInspection());
    Assertions.assertEquals(2, conditions.entityQueries().size());
  }

  @Test
  @DisplayName("An entity condition refuses a radius outside 1 to 32, a blank type and a bad uuid")
  void entityPresentRefusesInvalidValues() {
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"radius\":0}}]}");
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"radius\":33}}]}");
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"type\":\" \"}}]}");
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"uuid\":\"not-a-uuid\"}}]}");
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"onFire\":\"yes\"}}]}");
    this.assertRefused("{\"all\":[{\"entityPresent\":{\"vehicle\":\"horse\"}}]}");
  }

  @Test
  @DisplayName("An entity condition filters by fire state and by the uuid of its vehicle")
  void entityPresentFiltersByFireAndVehicle() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":[{\"entityPresent\":{\"onFire\":true,"
                + "\"vehicle\":\"0A1B2C3D-0000-0000-0000-00000000E0C1\"}}]}");

    Assertions.assertEquals(
        new StateCondition.EntityPresent(
            new EntityQuery(
                EntityQuery.DEFAULT_RADIUS,
                null,
                null,
                1,
                true,
                "0a1b2c3d-0000-0000-0000-00000000e0c1"),
            true),
        conditions.conditions().get(0));
  }

  @Test
  @DisplayName("Player fire, effect and shoulder conditions are parsed with defaults")
  void playerFireEffectAndShoulderConditionsAreParsed() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"playerOnFire\":true},"
                + "{\"playerEffect\":{\"effect\":\"minecraft:speed\"}},"
                + "{\"playerEffect\":{\"effect\":\"minecraft:poison\",\"present\":false}},"
                + "{\"playerShoulder\":{\"type\":\"minecraft:parrot\"}},"
                + "{\"playerShoulder\":{\"present\":false}}]}");

    Assertions.assertEquals(
        List.of(
            new StateCondition.PlayerOnFire(true),
            new StateCondition.PlayerEffect("minecraft:speed", true),
            new StateCondition.PlayerEffect("minecraft:poison", false),
            new StateCondition.PlayerShoulder("minecraft:parrot", true),
            new StateCondition.PlayerShoulder(null, false)),
        conditions.conditions());
  }

  @Test
  @DisplayName("Player conditions refuse a missing or blank effect, a blank type and a non-flag")
  void playerConditionsRefuseInvalidValues() {
    this.assertRefused("{\"all\":[{\"playerOnFire\":\"yes\"}]}");
    this.assertRefused("{\"all\":[{\"playerEffect\":{}}]}");
    this.assertRefused("{\"all\":[{\"playerEffect\":{\"effect\":\" \"}}]}");
    this.assertRefused("{\"all\":[{\"playerShoulder\":{\"type\":\"\"}}]}");
    this.assertRefused("{\"all\":[{\"playerShoulder\":{\"present\":1}}]}");
  }

  @Test
  @DisplayName("Only a slot outside the hotbar asks for an inventory capture")
  void onlyASlotOutsideTheHotbarAsksForInventory() {
    Assertions.assertFalse(
        this.parse("{\"all\":[{\"itemInSlot\":{\"slot\":8,\"item\":\"minecraft:stone\"}}]}")
            .requiresInventory());
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"itemInSlot\":{\"slot\":9,\"item\":\"minecraft:stone\"}}]}")
            .requiresInventory());
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"itemInSlot\":{\"slot\":-1,\"item\":\"minecraft:stone\"}}]}")
            .requiresInventory());
  }

  @Test
  @DisplayName("Only a condition watching a span of time asks for observation")
  void onlyAConditionWatchingASpanOfTimeAsksForObservation() {
    Assertions.assertFalse(this.parse("{\"all\":[{\"hotbarSlot\":0}]}").requiresObservation());
    Assertions.assertTrue(this.parse("{\"all\":[{\"ticksElapsed\":5}]}").requiresObservation());
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"settled\":{\"ticks\":5}}]}").requiresObservation());
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"eventReceived\":\"world.changed\"}]}").requiresObservation());
  }

  @Test
  @DisplayName("An event condition takes a single name next to a family")
  void eventConditionTakesSingleName() {
    Assertions.assertEquals(
        StateCondition.EventReceived.of(Set.of(EventName.WORLD_CHANGED)),
        this.parse("{\"all\":[{\"eventReceived\":\"world.changed\"}]}").conditions().get(0));
  }

  @Test
  @DisplayName("An event condition takes an extension event name outside the core namespaces")
  void eventConditionTakesExtensionEventName() {
    Assertions.assertEquals(
        new StateCondition.EventReceived(Set.of("sample_addon.bone_hand.pointed")),
        this.parse("{\"all\":[{\"eventReceived\":\"sample_addon.bone_hand.pointed\"}]}")
            .conditions()
            .get(0));
    this.assertRefused("{\"all\":[{\"eventReceived\":\"sample_addon\"}]}");
    this.assertRefused("{\"all\":[{\"eventReceived\":\"Sample.Event\"}]}");
  }

  @Test
  @DisplayName("A chat message condition takes a text or a pattern and an optional overlay")
  void chatMessageConditionTakesTextOrPattern() {
    Assertions.assertEquals(
        new StateCondition.ChatMessageReceived("joined", null, null),
        this.parse("{\"all\":[{\"chatMessage\":{\"contains\":\"joined\"}}]}")
            .conditions()
            .get(0));
    Assertions.assertEquals(
        new StateCondition.ChatMessageReceived(null, "^<\\w+> hi$", true),
        this.parse(
                "{\"all\":[{\"chatMessage\":{\"pattern\":\"^<\\\\w+> hi$\",\"overlay\":true}}]}")
            .conditions()
            .get(0));
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"chatMessage\":{\"contains\":\"a\"}}]}")
            .requiresObservation());
  }

  @Test
  @DisplayName("A chat message condition refuses both, neither, blank text or a broken pattern")
  void chatMessageConditionRefusesInvalidFields() {
    this.assertRefused("{\"all\":[{\"chatMessage\":{}}]}");
    this.assertRefused("{\"all\":[{\"chatMessage\":{\"contains\":\"a\",\"pattern\":\"a\"}}]}");
    this.assertRefused("{\"all\":[{\"chatMessage\":{\"contains\":\" \"}}]}");
    this.assertRefused("{\"all\":[{\"chatMessage\":{\"pattern\":\"(\"}}]}");
    this.assertRefused("{\"all\":[{\"chatMessage\":{\"pattern\":\"\"}}]}");
    this.assertRefused(
        "{\"all\":[{\"chatMessage\":{\"pattern\":\"" + "a".repeat(257) + "\"}}]}");
  }

  @Test
  @DisplayName("Any marks the condition set as a disjunction")
  void anyMarksTheSetAsDisjunction() {
    Assertions.assertFalse(this.parse("{\"any\":[{\"worldLoaded\":true}]}").requireAll());
  }

  @Test
  @DisplayName("Only a widget condition asks for a screen inspection")
  void onlyWidgetConditionAsksForScreenInspection() {
    Assertions.assertFalse(
        this.parse("{\"all\":[{\"worldLoaded\":true}]}").requiresScreenInspection());
    Assertions.assertTrue(
        this.parse("{\"all\":[{\"widgetPresent\":{\"text\":\"Done\"}}]}")
            .requiresScreenInspection());
  }

  @Test
  @DisplayName("Only a block condition asks for a block inspection")
  void onlyBlockConditionAsksForBlockInspection() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":[{\"worldLoaded\":true},"
                + "{\"blockState\":{\"position\":{\"x\":-4,\"y\":64,\"z\":7}}}]}");

    Assertions.assertFalse(
        this.parse("{\"all\":[{\"worldLoaded\":true}]}").requiresBlockInspection());
    Assertions.assertTrue(conditions.requiresBlockInspection());
    Assertions.assertEquals(
        Set.of(new BlockPositionSnapshot(-4, 64, 7)), conditions.blockPositions());
  }

  @Test
  @DisplayName("A block condition reads its position, id and properties as text")
  void blockConditionReadsPositionIdAndProperties() {
    StateCondition.BlockStateIs condition =
        Assertions.assertInstanceOf(
            StateCondition.BlockStateIs.class,
            this.parse(
                    "{\"all\":[{\"blockState\":{\"position\":{\"x\":-4,\"y\":64,\"z\":7},"
                        + "\"id\":\"minecraft:lever\","
                        + "\"properties\":{\"powered\":true,\"age\":3,\"face\":\"wall\"}}}]}")
                .conditions()
                .get(0));

    Assertions.assertEquals(new BlockPositionSnapshot(-4, 64, 7), condition.position());
    Assertions.assertEquals("minecraft:lever", condition.id());
    Assertions.assertEquals(
        Map.of("powered", "true", "age", "3", "face", "wall"), condition.properties());
  }

  @Test
  @DisplayName("A block condition needs a whole-number position and plain property values")
  void blockConditionNeedsPositionAndPlainPropertyValues() {
    this.assertRefused("{\"all\":[{\"blockState\":{\"id\":\"minecraft:lever\"}}]}");
    this.assertRefused("{\"all\":[{\"blockState\":{\"position\":{\"x\":-4.5,\"y\":64,\"z\":7}}}]}");
    this.assertRefused(
        "{\"all\":[{\"blockState\":{\"position\":{\"x\":-4,\"y\":64,\"z\":7},"
            + "\"properties\":{\"powered\":{}}}}]}");
  }

  @Test
  @DisplayName("A screen condition accepts the marker for a closed screen")
  void screenConditionAcceptsClosedMarker() {
    StateCondition.ScreenIs condition =
        Assertions.assertInstanceOf(
            StateCondition.ScreenIs.class,
            this.parse("{\"all\":[{\"screen\":\"none\"}]}").conditions().get(0));

    Assertions.assertTrue(condition.expectsClosedScreen());
  }

  @Test
  @DisplayName("Neither, both or an empty list of conditions is refused")
  void malformedConditionSetsAreRefused() {
    this.assertRefused("{}");
    this.assertRefused("{\"all\":[{\"worldLoaded\":true}],\"any\":[{\"worldLoaded\":true}]}");
    this.assertRefused("{\"all\":[]}");
    this.assertRefused("{\"all\":{\"worldLoaded\":true}}");
  }

  @Test
  @DisplayName("A condition object must name exactly one known condition")
  void conditionObjectMustNameExactlyOneKnownCondition() {
    this.assertRefused("{\"all\":[{}]}");
    this.assertRefused("{\"all\":[{\"worldLoaded\":true,\"playerAvailable\":true}]}");
    this.assertRefused("{\"all\":[\"worldLoaded\"]}");
    this.assertRefused("{\"all\":[{\"moodAtLeast\":3}]}");
  }

  @Test
  @DisplayName("A condition value of the wrong type is refused")
  void conditionValueOfWrongTypeIsRefused() {
    this.assertRefused("{\"all\":[{\"worldLoaded\":\"yes\"}]}");
    this.assertRefused("{\"all\":[{\"sequenceAbove\":\"42\"}]}");
    this.assertRefused("{\"all\":[{\"screen\":7}]}");
    this.assertRefused("{\"all\":[{\"eventReceived\":\"player.mood\"}]}");
    this.assertRefused("{\"all\":[{\"dimension\":7}]}");
  }

  @Test
  @DisplayName("A position needs every coordinate and a positive radius")
  void positionNeedsCoordinatesAndPositiveRadius() {
    this.assertRefused("{\"all\":[{\"positionWithin\":{\"x\":1,\"y\":2,\"radius\":4}}]}");
    this.assertRefused("{\"all\":[{\"positionWithin\":{\"x\":1,\"y\":2,\"z\":3,\"radius\":0}}]}");
    this.assertRefused("{\"all\":[{\"positionWithin\":{\"x\":1,\"y\":2,\"z\":3}}]}");
  }

  @Test
  @DisplayName("A widget condition needs exactly one target")
  void widgetConditionNeedsExactlyOneTarget() {
    this.assertRefused("{\"all\":[{\"widgetPresent\":{}}]}");
    this.assertRefused("{\"all\":[{\"widgetPresent\":{\"text\":7}}]}");
    this.assertRefused("{\"all\":[{\"widgetPresent\":{\"text\":\"Done\",\"enabled\":\"yes\"}}]}");
    this.assertRefused(
        "{\"all\":[{\"widgetPresent\":{\"text\":\"Done\",\"translationKey\":\"gui.done\"}}]}");
    this.assertRefused("{\"all\":[{\"widgetPresent\":{\"id\":\"w:0\",\"index\":1}}]}");
    this.assertRefused("{\"all\":[{\"widgetPresent\":{\"slot\":0,\"enabled\":true}}]}");
    this.assertRefused("{\"all\":[{\"widgetPresent\":{\"x\":10}}]}");
  }

  @Test
  @DisplayName("A widget condition takes id, indexed text, slot and position")
  void widgetConditionTakesEveryTarget() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"widgetPresent\":{\"id\":\"w:0\"}},"
                + "{\"widgetPresent\":{\"text\":\"Reset\",\"index\":1,\"enabled\":true}},"
                + "{\"widgetPresent\":{\"slot\":3}},"
                + "{\"widgetPresent\":{\"x\":12.5,\"y\":30}}]}");

    Assertions.assertEquals(
        List.of(
            new StateCondition.WidgetPresent(new WidgetTarget.ById("w:0"), null),
            new StateCondition.WidgetPresent(new WidgetTarget.ByText("Reset", 1), true),
            new StateCondition.WidgetPresent(new WidgetTarget.BySlot(3), null),
            new StateCondition.WidgetPresent(new WidgetTarget.ByPosition(12.5d, 30.0d), null)),
        conditions.conditions());
  }

  @Test
  @DisplayName("Negated screen, enabled widget and layout conditions are parsed")
  void screenNotWidgetEnabledAndLayoutConditionsAreParsed() {
    ConditionSet conditions =
        this.parse(
            "{\"all\":["
                + "{\"screenNot\":\"minecraft:title\"},"
                + "{\"widgetPresent\":{\"text\":\"Done\",\"enabled\":true}},"
                + "{\"layoutClean\":{\"checks\":[\"overlap\",\"textOverflow\"],"
                + "\"ignore\":[\"w:3\"]}},"
                + "{\"layoutClean\":{}}]}");

    Assertions.assertEquals(
        new StateCondition.ScreenNot("minecraft:title"), conditions.conditions().get(0));
    Assertions.assertEquals(
        new StateCondition.WidgetPresent(
            new WidgetTarget.ByText("Done", WidgetTarget.NO_INDEX), true),
        conditions.conditions().get(1));
    Assertions.assertEquals(
        new StateCondition.LayoutClean(
            Set.of(LayoutCheck.OVERLAP, LayoutCheck.TEXT_OVERFLOW), Set.of("w:3")),
        conditions.conditions().get(2));
    Assertions.assertEquals(
        new StateCondition.LayoutClean(EnumSet.allOf(LayoutCheck.class), Set.of()),
        conditions.conditions().get(3));
    Assertions.assertTrue(conditions.requiresScreenInspection());
  }

  @Test
  @DisplayName("A layout condition refuses an unknown check, no check and a non-list ignore")
  void layoutConditionRefusesUnknownCheckAndMalformedIgnore() {
    this.assertRefused("{\"all\":[{\"layoutClean\":{\"checks\":[\"colour\"]}}]}");
    this.assertRefused("{\"all\":[{\"layoutClean\":{\"checks\":[]}}]}");
    this.assertRefused("{\"all\":[{\"layoutClean\":{\"checks\":\"overlap\"}}]}");
    this.assertRefused("{\"all\":[{\"layoutClean\":{\"ignore\":\"w:3\"}}]}");
    this.assertRefused("{\"all\":[{\"layoutClean\":true}]}");
  }

  @Test
  @DisplayName("A blank screen id is refused")
  void blankScreenIdIsRefused() {
    this.assertRefused("{\"all\":[{\"screenNot\":\"\"}]}");
    this.assertRefused("{\"all\":[{\"screen\":\" \"}]}");
  }

  @Test
  @DisplayName("A screen class condition is parsed and refuses a blank class name")
  void screenInstanceOfIsParsed() {
    Assertions.assertEquals(
        new StateCondition.ScreenInstanceOf("com.example.ConfigScreen"),
        this.parse("{\"all\":[{\"screenInstanceOf\":\"com.example.ConfigScreen\"}]}")
            .conditions()
            .get(0));
    this.assertRefused("{\"all\":[{\"screenInstanceOf\":\"\"}]}");
  }

  @Test
  @DisplayName("A condition name ignores case and surrounding spaces")
  void conditionNameIgnoresCaseAndSurroundingSpaces() {
    Assertions.assertEquals(
        List.of(new StateCondition.WorldLoaded(true), new StateCondition.HotbarSlotIs(2)),
        this.parse("{\"all\":[{\" WORLDloaded \":true},{\"HotbarSlot\":2}]}").conditions());
  }

  @Test
  @DisplayName("A number that is not finite is refused")
  void nonFiniteNumberIsRefused() {
    for (double number : new double[] {Double.NaN, Double.POSITIVE_INFINITY}) {
      JsonObject condition = new JsonObject();
      condition.addProperty("healthAtLeast", number);
      JsonArray conditions = new JsonArray();
      conditions.add(condition);
      JsonObject params = new JsonObject();
      params.add("all", conditions);

      IllegalArgumentException exception =
          Assertions.assertThrows(
              IllegalArgumentException.class, () -> ConditionParser.parse(params));
      Assertions.assertEquals(
          "Condition healthAtLeast must be a finite number.", exception.getMessage());
    }
  }

  @Test
  @DisplayName("A block coordinate outside the integer range is refused instead of wrapping")
  void blockCoordinateOutsideTheIntegerRangeIsRefused() {
    IllegalArgumentException exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () ->
                ConditionParser.parse(
                    params(
                        "{\"all\":[{\"blockState\":"
                            + "{\"position\":{\"x\":3000000000,\"y\":64,\"z\":7}}}]}")));
    Assertions.assertEquals(
        "Condition blockState.position.x must be between -2147483648 and 2147483647"
            + " but was 3000000000.",
        exception.getMessage());
  }

  private StateCondition.PositionWithin positionWithin(ConditionSet conditions, int index) {
    return Assertions.assertInstanceOf(
        StateCondition.PositionWithin.class, conditions.conditions().get(index));
  }

  private ConditionSet parse(String params) {
    return ConditionParser.parse(params(params));
  }

  private void assertRefused(String params) {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> ConditionParser.parse(params(params)), params);
  }
}
