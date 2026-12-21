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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.BlockFace;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WalkOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerWalkResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class SurvivalWalkthroughClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String AIR_BLOCK = "minecraft:air";
  private static final String STONE_BLOCK = "minecraft:stone";
  private static final String GLASS_BLOCK = "minecraft:glass";
  private static final String BEDROCK_BLOCK = "minecraft:bedrock";
  private static final String WATER_BLOCK = "minecraft:water";
  private static final String CHEST_BLOCK = "minecraft:chest";
  private static final String DIAMOND = "minecraft:diamond";
  private static final String DEATH_SCREEN_ID = "minecraft:death";
  private static final int DIAMOND_COUNT = 5;
  private static final int COURSE_SIZE = 8;
  private static final int COURSE_HEIGHT = 4;
  private static final int COURSE_ALTITUDE = 20;
  private static final int POOL_DEPTH = 3;
  private static final int STILL_TICKS = 5;
  private static final double CENTER = 0.5d;
  private static final double CORNER_LANE_Z = 1.75d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration FAST_FAILURE = Duration.ofSeconds(5);

  private List<ItemStack> seededStacks = List.of();
  private GameMode previousGameMode;
  private Position groundPosition;
  private int courseX;
  private int courseY;
  private int courseZ;

  private static Player player() {
    return CLIENT.state().playerGet().player().orElseThrow();
  }

  private Position at(int blocksEast, int blocksUp, int blocksSouth) {
    return new Position(
        this.courseX + blocksEast + CENTER,
        this.courseY + blocksUp,
        this.courseZ + blocksSouth + CENTER);
  }

  private void assertStandsAt(Position expected) {
    CLIENT.await(OBSERVATION_TIMEOUT, Until.playerStill(STILL_TICKS), Until.onGround());
    CLIENT.assertState(Until.positionWithin(expected.x(), expected.y(), expected.z(), 1.0d));
  }

  private void fillBlocks(
      int fromEast, int fromUp, int fromSouth, int toEast, int toUp, int toSouth, String block) {
    CLIENT.fill(
        TestArea.between(
            this.courseX + fromEast,
            this.courseY + fromUp,
            this.courseZ + fromSouth,
            this.courseX + toEast,
            this.courseY + toUp,
            this.courseZ + toSouth),
        block);
  }

  @BeforeEach
  void buildCourse() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);
    CLIENT.closeAllScreens();
    this.seededStacks =
        CLIENT.inventory().slots().stream().filter(stack -> stack.count() > 0).toList();
    this.groundPosition = CLIENT.playerPosition();
    this.courseX = (int) Math.floor(this.groundPosition.x());
    this.courseY = (int) Math.floor(this.groundPosition.y()) + COURSE_ALTITUDE;
    this.courseZ = (int) Math.floor(this.groundPosition.z());
    this.fillBlocks(-1, 0, -1, COURSE_SIZE, COURSE_HEIGHT, COURSE_SIZE, AIR_BLOCK);
    this.fillBlocks(-1, -1, -1, COURSE_SIZE, -1, COURSE_SIZE, STONE_BLOCK);
    CLIENT.teleport(this.at(0, 0, 0));
    this.previousGameMode = CLIENT.gameMode();
    CLIENT.setGameMode(GameMode.SURVIVAL);
    CLIENT.clearInventory();
    CLIENT.await(OBSERVATION_TIMEOUT, Until.onGround(), Until.playerStill(STILL_TICKS));
  }

  @AfterEach
  void restorePlayer() {
    CLIENT.respawn();
    CLIENT.closeAllScreens();
    CLIENT.setGameMode(this.previousGameMode);
    CLIENT.clearInventory();
    for (ItemStack stack : this.seededStacks) {
      CLIENT.setItemInSlot((int) stack.slot(), stack.item(), (int) stack.count());
    }
    CLIENT.teleport(this.groundPosition);
    this.fillBlocks(-1, -POOL_DEPTH - 1, -2, COURSE_SIZE, COURSE_HEIGHT, COURSE_SIZE, AIR_BLOCK);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("walkAlong reaches every point and leaves no key pressed")
  void walkAlongReachesEveryPoint() {
    Position end = this.at(5, 0, 5);

    ControlPlayerWalkResult walk = CLIENT.walkAlong(List.of(this.at(5, 0, 0), end));

    Assertions.assertTrue(walk.ticks() > 20L, walk.toString());
    this.assertStandsAt(end);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A sprinting walk stops at its last point")
  void aSprintingWalkStopsAtItsLastPoint() {
    Position end = this.at(6, 0, 0);

    CLIENT.walkTo(end, WalkOptions.DEFAULT.withSprint(true));

    this.assertStandsAt(end);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A walk jumps up one block")
  void aWalkJumpsUpOneBlock() {
    this.fillBlocks(3, 0, -1, COURSE_SIZE, 0, 1, STONE_BLOCK);
    Position end = this.at(5, 1, 0);

    CLIENT.walkTo(end);

    this.assertStandsAt(end);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A walk steps sideways around a pillar corner in its way")
  void aWalkStepsAroundAPillarCorner() {
    this.fillBlocks(3, 0, 2, 3, 1, COURSE_SIZE, STONE_BLOCK);
    CLIENT.teleport(
        new Position(this.courseX + CENTER, this.courseY, this.courseZ + CORNER_LANE_Z));
    CLIENT.await(OBSERVATION_TIMEOUT, Until.onGround(), Until.playerStill(STILL_TICKS));
    Position end = new Position(this.courseX + 6.5d, this.courseY, this.courseZ + CORNER_LANE_Z);

    CLIENT.walkTo(end);

    this.assertStandsAt(end);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A walk reaches a point above deep water by swimming")
  void aWalkSwimsToAPointAboveWater() {
    this.fillBlocks(1, -POOL_DEPTH - 1, -2, 6, -1, 2, STONE_BLOCK);
    this.fillBlocks(2, -POOL_DEPTH, -1, 5, -1, 1, WATER_BLOCK);
    Position aboveWater = this.at(4, 0, 0);

    CLIENT.walkTo(aboveWater);

    CLIENT.assertState(
        Until.positionWithin(aboveWater.x(), aboveWater.y(), aboveWater.z(), 1.5d));
    Assertions.assertTrue(player().movement().inWater(), player().toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A blocked walk names the point and the block in front")
  void aBlockedWalkNamesTheBlock() {
    this.fillBlocks(3, 0, -1, 3, 2, COURSE_SIZE, GLASS_BLOCK);

    CommandFailedException blocked =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.walkTo(this.at(6, 0, 0)));

    Assertions.assertTrue(blocked.getMessage().contains(GLASS_BLOCK), blocked.getMessage());
    Assertions.assertTrue(blocked.getMessage().contains("point 1 of 1"), blocked.getMessage());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.playerStill(STILL_TICKS));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("lookAt names the block that hides the target within seconds")
  void lookAtNamesTheHidingBlock() {
    this.fillBlocks(2, 0, -1, 2, 2, 1, GLASS_BLOCK);
    this.fillBlocks(3, 1, 0, 3, 1, 0, STONE_BLOCK);
    long startedNanos = System.nanoTime();

    IllegalStateException hidden =
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> CLIENT.lookAt(this.courseX + 3, this.courseY + 1, this.courseZ));

    Duration elapsed = Duration.ofNanos(System.nanoTime() - startedNanos);
    Assertions.assertTrue(hidden.getMessage().contains(GLASS_BLOCK), hidden.getMessage());
    Assertions.assertTrue(elapsed.compareTo(FAST_FAILURE) < 0, elapsed.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("lookAt with a face aims at that side of the block")
  void lookAtWithAFaceAimsAtThatSide() {
    this.fillBlocks(2, 0, 0, 2, 0, 0, STONE_BLOCK);

    CLIENT.lookAt(this.courseX + 2, this.courseY, this.courseZ, BlockFace.UP);

    Assertions.assertEquals(
        BlockFace.UP.wireName(),
        CLIENT.state().targetGet().target().orElseThrow().side().orElseThrow());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("canBreak tells bedrock from stone at once and breaks neither")
  void canBreakTellsBedrockFromStone() {
    this.fillBlocks(2, 0, 0, 2, 0, 0, STONE_BLOCK);
    this.fillBlocks(3, 0, 0, 3, 0, 0, BEDROCK_BLOCK);
    long startedNanos = System.nanoTime();

    CLIENT.assertBreakable(this.courseX + 2, this.courseY, this.courseZ);
    CLIENT.assertUnbreakable(this.courseX + 3, this.courseY, this.courseZ);

    Duration elapsed = Duration.ofNanos(System.nanoTime() - startedNanos);
    Assertions.assertTrue(elapsed.compareTo(FAST_FAILURE) < 0, elapsed.toString());
    Assertions.assertEquals(
        Optional.of("unbreakable_block"),
        CLIENT.canBreak(this.courseX + 3, this.courseY, this.courseZ).reason());
    CLIENT.assertState(
        Until.blockState(this.courseX + 2, this.courseY, this.courseZ, STONE_BLOCK));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("quickMoveSlot and takeItem move a stack into a chest and back")
  void takeItemEmptiesTheContainer() {
    this.fillBlocks(2, 0, 0, 2, 0, 0, CHEST_BLOCK);
    CLIENT.giveItem(DIAMOND, DIAMOND_COUNT);
    CLIENT.openBlockScreen(this.courseX + 2, this.courseY, this.courseZ);
    GuiSlot diamonds =
        CLIENT.menuSlots().stream()
            .filter(slot -> slot.item().item().equals(DIAMOND))
            .findFirst()
            .orElseThrow();

    CLIENT.quickMoveSlot((int) diamonds.index());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.not(Until.itemCount(DIAMOND, 1)));
    int taken = CLIENT.takeItem(DIAMOND);

    Assertions.assertEquals(DIAMOND_COUNT, taken);
    Assertions.assertThrows(IllegalStateException.class, () -> CLIENT.takeItem(DIAMOND));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("respawn brings a dead player back")
  void respawnBringsADeadPlayerBack() {
    CLIENT.runCommand("kill @s");
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(DEATH_SCREEN_ID));

    CLIENT.respawn();

    CLIENT.assertState(Until.noScreen(), Until.healthAtLeast(20.0d));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The player state tells how much air is left under water")
  void thePlayerStateTellsTheAirLeft() {
    this.fillBlocks(-1, 0, -1, 1, 3, 1, GLASS_BLOCK);
    this.fillBlocks(0, 0, 0, 0, 2, 0, WATER_BLOCK);

    Player diving =
        CLIENT.awaitValue(
            "a player losing air",
            SurvivalWalkthroughClientTest::player,
            player -> player.vitals().air() < player.vitals().maxAir(),
            OBSERVATION_TIMEOUT);
    Assertions.assertTrue(diving.movement().inWater(), diving.toString());

    this.fillBlocks(0, 0, 0, 0, 2, 0, AIR_BLOCK);
    Until breathing = Until.airAtLeast((int) diving.vitals().maxAir());

    Assertions.assertSame(
        breathing,
        CLIENT.awaitFirst(OBSERVATION_TIMEOUT, Until.screen(DEATH_SCREEN_ID), breathing));
  }
}
