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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ConditionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.WaitConditionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UntilTest {

  private static final Parameters VILLAGERS_NEARBY =
      Parameters.of("type", "minecraft:villager").with("radius", 8);
  private static final Parameters ENTITY_BY_UUID =
      Parameters.of("uuid", "0a1b2c3d-0000-0000-0000-00000000e0c1").with("radius", 32);
  private static final List<Until> EVERY_CONDITION =
      List.of(
          Until.sequenceAbove(12),
          Until.screen("minecraft:pause"),
          Until.noScreen(),
          Until.screenNot("minecraft:pause"),
          Until.screenInstanceOf("net.minecraft.client.gui.screens.PauseScreen"),
          Until.worldLoaded(true),
          Until.resourcesLoaded(),
          Until.chunksRendered(),
          Until.playerAvailable(true),
          Until.positionWithin(1, 2, 3, 4),
          Until.movedBeyond(2),
          Until.rotationWithin(90, -30),
          Until.rotationWithin(90, -30, 5),
          Until.healthAtLeast(10),
          Until.airAtLeast(200),
          Until.onGround(),
          Until.playerStill(5),
          Until.playerOnFire(true),
          Until.playerEffect("minecraft:speed"),
          Until.playerEffectAbsent("minecraft:poison"),
          Until.playerShoulder("minecraft:parrot"),
          Until.playerShoulderEmpty(),
          Until.widgetPresent(By.text("Done")),
          Until.widgetPresent(By.translationKey("gui.done")),
          Until.widgetEnabled(By.text("Done")),
          Until.layoutClean(),
          Until.layoutClean(List.of("overlap"), List.of("w:3")),
          Until.eventReceived("screen.changed"),
          Until.chatMessage("joined the game"),
          Until.chatMessageMatching("^<\\w+> hi$"),
          Until.dimension("minecraft:overworld"),
          Until.hotbarSlot(3),
          Until.targetBlock("minecraft:stone"),
          Until.targetBlockAt(1, 2, 3),
          Until.targetKind("entity"),
          Until.destroyStageAtLeast(0),
          Until.not(Until.screen("minecraft:pause")),
          Until.blockState(1, 2, 3, "minecraft:lever", Map.of("powered", "true")),
          Until.dayTimeWithin(0, 12000),
          Until.itemInSlot(0, "minecraft:stone"),
          Until.itemInSlot(0, "minecraft:stone", 3),
          Until.itemCount("minecraft:stone", 3),
          Until.entityPresent(VILLAGERS_NEARBY),
          Until.entityAbsent(ENTITY_BY_UUID),
          Until.ticksElapsed(20),
          Until.settled(5));

  private static JsonObject requestOf(String mode, List<Until> conditions) {
    Parameters parameters =
        Parameters.of().withObjects(mode, conditions.stream().map(Until::condition).toList());

    return JsonParser.parseString(parameters.toJson()).getAsJsonObject();
  }

  @Test
  @DisplayName("A block position builds the same condition as its coordinates")
  void blockPositionBuildsTheSameConditionAsItsCoordinates() {
    BlockPosition position = new BlockPosition(1L, 2L, 3L);

    Assertions.assertEquals(
        Until.blockState(1, 2, 3, "minecraft:air").condition().toJson(),
        Until.blockState(position, "minecraft:air").condition().toJson());
    Assertions.assertEquals(
        Until.targetBlockAt(1, 2, 3).condition().toJson(),
        Until.targetBlockAt(position).condition().toJson());
  }

  @Test
  @DisplayName("A negation refuses what the client would refuse")
  void negationRefusesWhatTheClientWouldRefuse() {
    Until negated = Until.not(Until.screen("minecraft:pause"));

    Assertions.assertThrows(IllegalArgumentException.class, () -> Until.not(negated));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> Until.not(Until.movedBeyond(2)));
  }

  @Test
  @DisplayName("Every condition this runner can build is one the client accepts")
  void everyConditionIsAcceptedByTheClient() {
    ConditionSet parsed =
        ConditionParser.parse(requestOf(ConditionParser.PARAM_ALL, EVERY_CONDITION));

    Assertions.assertEquals(EVERY_CONDITION.size(), parsed.conditions().size());
    Assertions.assertTrue(parsed.requireAll());
  }

  @Test
  @DisplayName("Every condition the client accepts is one this runner can build")
  void everyClientConditionIsBuildable() {
    Assertions.assertEquals(
        Arrays.stream(WaitConditionField.values())
            .map(WaitConditionField::wireName)
            .collect(Collectors.toSet()),
        EVERY_CONDITION.stream().map(Until::name).collect(Collectors.toSet()));
  }

  @Test
  @DisplayName("An any wait reaches the client as an any condition set")
  void anyWaitKeepsItsMode() {
    ConditionSet parsed =
        ConditionParser.parse(
            requestOf(ConditionParser.PARAM_ANY, List.of(Until.worldLoaded(true))));

    Assertions.assertFalse(parsed.requireAll());
  }

  @Test
  @DisplayName("A condition names exactly one wire key")
  void conditionNamesOneKey() {
    Assertions.assertEquals("screen", Until.screen("minecraft:pause").name());
    Assertions.assertEquals("worldLoaded", Until.worldLoaded(true).name());
    Assertions.assertEquals("positionWithin", Until.positionWithin(1, 2, 3, 4).name());
    Assertions.assertEquals("itemInSlot", Until.itemInSlot(0, "minecraft:stone").name());
  }

  @Test
  @DisplayName("A condition that does not name exactly one key is rejected")
  void onlyOneKeyIsAccepted() {
    Parameters twoKeys = Parameters.of("screen", "minecraft:pause").with("worldLoaded", true);

    Assertions.assertThrows(IllegalArgumentException.class, () -> new Until(twoKeys));
    Assertions.assertThrows(IllegalArgumentException.class, () -> new Until(Parameters.of()));
  }

  @Test
  @DisplayName("No open screen uses the marker the client compares against")
  void noScreenUsesTheMarker() {
    Assertions.assertEquals(StateCondition.NO_SCREEN, Until.NO_SCREEN_ID);
    Assertions.assertEquals("{\"screen\":\"none\"}", Until.noScreen().condition().toJson());
  }

  @Test
  @DisplayName("A widget condition accepts only what the client can look up")
  void widgetConditionAcceptsClientLocators() {
    Assertions.assertEquals(
        "{\"widgetPresent\":{\"text\":\"Done\"}}",
        Until.widgetPresent(By.text("Done")).condition().toJson());
    Assertions.assertEquals(
        "{\"widgetPresent\":{\"id\":\"w:1\",\"enabled\":true}}",
        Until.widgetEnabled(By.id("w:1")).condition().toJson());
    Assertions.assertEquals(
        "{\"widgetPresent\":{\"text\":\"Reset\",\"index\":1}}",
        Until.widgetPresent(By.text("Reset", 1)).condition().toJson());
    Assertions.assertEquals(
        "{\"widgetPresent\":{\"slot\":0}}", Until.widgetPresent(By.slot(0)).condition().toJson());
    Assertions.assertThrows(IllegalArgumentException.class, () -> Until.widgetEnabled(By.slot(0)));
    Assertions.assertThrows(
        UnsupportedOperationException.class, () -> Until.widgetEnabled(By.className("Button")));
  }

  @Test
  @DisplayName("Nested conditions carry the fields the client reads")
  void nestedConditionsCarryTheirFields() {
    Assertions.assertEquals(
        "{\"positionWithin\":{\"x\":1.0,\"y\":2.0,\"z\":3.0,\"radius\":4.0}}",
        Until.positionWithin(1, 2, 3, 4).condition().toJson());
    Assertions.assertEquals(
        "{\"targetBlock\":{\"id\":\"minecraft:stone\"}}",
        Until.targetBlock("minecraft:stone").condition().toJson());
    Assertions.assertEquals(
        "{\"targetBlock\":{\"position\":{\"x\":1,\"y\":2,\"z\":3}}}",
        Until.targetBlockAt(1, 2, 3).condition().toJson());
    Assertions.assertEquals(
        "{\"blockState\":{\"position\":{\"x\":1,\"y\":2,\"z\":3},"
            + "\"properties\":{\"powered\":\"true\"}}}",
        Until.blockState(1, 2, 3, null, Map.of("powered", "true")).condition().toJson());
    Assertions.assertEquals(
        "{\"dayTimeWithin\":{\"from\":0,\"to\":12000}}",
        Until.dayTimeWithin(0, 12000).condition().toJson());
    Assertions.assertEquals(
        "{\"itemInSlot\":{\"slot\":0,\"item\":\"minecraft:stone\",\"count\":3}}",
        Until.itemInSlot(0, "minecraft:stone", 3).condition().toJson());
    Assertions.assertEquals(
        "{\"itemCount\":{\"item\":\"minecraft:stone\",\"atLeast\":3}}",
        Until.itemCount("minecraft:stone", 3).condition().toJson());
    Assertions.assertEquals(
        "{\"entityPresent\":{\"type\":\"minecraft:villager\",\"radius\":8}}",
        Until.entityPresent(VILLAGERS_NEARBY).condition().toJson());
    Assertions.assertEquals(
        "{\"entityPresent\":{\"uuid\":\"0a1b2c3d-0000-0000-0000-00000000e0c1\",\"radius\":32,"
            + "\"present\":false}}",
        Until.entityAbsent(ENTITY_BY_UUID).condition().toJson());
    Assertions.assertEquals("{\"settled\":{\"ticks\":5}}", Until.settled(5).condition().toJson());
    Assertions.assertEquals(
        "{\"rotationWithin\":{\"yaw\":90.0,\"pitch\":-30.0,\"tolerance\":5.0}}",
        Until.rotationWithin(90, -30, 5).condition().toJson());
    Assertions.assertEquals(
        "{\"widgetPresent\":{\"text\":\"Done\",\"enabled\":true}}",
        Until.widgetEnabled(By.text("Done")).condition().toJson());
    Assertions.assertEquals("{\"layoutClean\":{}}", Until.layoutClean().condition().toJson());
    Assertions.assertEquals(
        "{\"layoutClean\":{\"checks\":[\"overlap\"],\"ignore\":[\"w:3\"]}}",
        Until.layoutClean(List.of("overlap"), List.of("w:3")).condition().toJson());
  }

  @Test
  @DisplayName("A moved distance counts from the request and only a wait can observe it")
  void movedBeyondCountsFromTheRequest() {
    Assertions.assertTrue(Until.movedBeyond(2).countsFromTheRequest());
    Assertions.assertTrue(Until.movedBeyond(2).isWaitOnly());
    Assertions.assertTrue(Until.playerStill(5).isWaitOnly());
    Assertions.assertFalse(Until.rotationWithin(90, -30).isWaitOnly());
    Assertions.assertFalse(Until.chunksRendered().isWaitOnly());
  }

  @Test
  @DisplayName("Only a present entity wait waits for an entity to appear")
  void onlyPresentEntityWaitWaitsForAppearance() {
    Assertions.assertTrue(Until.entityPresent(VILLAGERS_NEARBY).waitsForAnEntityToAppear());
    Assertions.assertFalse(Until.entityAbsent(VILLAGERS_NEARBY).waitsForAnEntityToAppear());
    Assertions.assertFalse(Until.worldLoaded(true).waitsForAnEntityToAppear());
  }
}
