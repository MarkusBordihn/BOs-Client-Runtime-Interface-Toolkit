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

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGameRulesCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.ConditionNotMetException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EventRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.TemporaryChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.WidgetNotFoundException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.EntitySpawn;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.SceneReset;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.ScreenArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.TestArea;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.WorldSetup;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlCommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldResetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Entity;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Player;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatePlayerGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.World;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.io.TempDir;

class TestRunnerHelpersClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String OPTIONS_SCREEN_ID = "minecraft:options";
  private static final String OPTIONS_BUTTON_KEY = "menu.options";
  private static final String VIDEO_SETTINGS_BUTTON_KEY = "options.video";
  private static final String RETURN_TO_GAME_BUTTON_KEY = "menu.returnToGame";
  private static final String CHAT_BINDING = "key.chat";
  private static final String INVENTORY_BINDING = "key.inventory";
  private static final String SNEAK_KEY = "left_shift";

  private static final String CHAT_SCREEN_CLASS = "net.minecraft.client.gui.screens.ChatScreen";
  private static final String VIDEO_SETTINGS_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.options.VideoSettingsScreen";
  private static final String CONTAINER_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.inventory.ContainerScreen";
  private static final String ABSTRACT_CONTAINER_SCREEN_CLASS =
      "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen";

  private static final String CHEST_BLOCK = "minecraft:chest";
  private static final String GLASS_BLOCK = "minecraft:glass";
  private static final String AIR_BLOCK = "minecraft:air";
  private static final String PLANKS_BLOCK = "minecraft:oak_planks";
  private static final String STRUCTURE_RESOURCE = "/structures/glass_and_planks.nbt";
  private static final String FIXTURE_ENTITY = "minecraft:pig";
  private static final String SHEEP_ENTITY = "minecraft:sheep";
  private static final String SHORN_RED_SHEEP_NBT = "{Color:14b,Sheared:1b}";
  private static final String GIVEN_ITEM = "minecraft:oak_planks";
  private static final String FIRST_HOTBAR_ITEM = "minecraft:stone";
  private static final String DAMAGED_FISHING_ROD = "minecraft:fishing_rod[damage=3]";
  private static final String COMMAND_OUTSIDE_THE_ALLOWLIST = "weather clear";
  private static final String COMMAND_FAILING_INTO_THE_CHAT =
      "summon " + FIXTURE_ENTITY + " ~ 30000000 ~";
  private static final String COMMAND_WITHOUT_A_TARGET = "kill @e[tag=client_test_absent]";
  private static final String FAILURE_OF_THE_SUMMON_COMMAND = "Invalid position for summon";
  private static final String VANILLA_PACKAGE = "net.minecraft";
  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String FIELD_ENABLED = "enabled";
  private static final String RANDOM_TICK_SPEED_RULE = "random_tick_speed";
  private static final String MOB_SPAWNING_RULE = "spawn_mobs";
  private static final long PROBED_RANDOM_TICK_SPEED = 0L;
  private static final long RANDOM_TICK_SPEED_STEP = 7L;
  private static final long MIDNIGHT_DAY_TIME = 18000L;
  private static final long MORNING_TIME_OF_DAY = 6000L;
  private static final long LATER_DAY = 5L;
  private static final long TICKS_PER_DAY = 24000L;
  private static final long DAY_TIME_TOLERANCE_TICKS = 200L;

  private static final int GIVEN_ITEM_COUNT = 3;
  private static final int HOTBAR_SIZE = 9;
  private static final int LAST_MAIN_INVENTORY_SLOT = 35;
  private static final int INVENTORY_MENU_SLOT_COUNT = 46;
  private static final int INVENTORY_MENU_FIRST_HOTBAR_INDEX = 36;
  private static final long FISHING_ROD_DAMAGE = 3L;
  private static final float TELEPORT_YAW_DEGREES = 90.0f;
  private static final float TELEPORT_PITCH_DEGREES = 30.0f;
  private static final double ROTATION_TOLERANCE_DEGREES = 0.5d;
  private static final double EAST_YAW_DEGREES = -90.0d;
  private static final double STRAIGHT_DOWN_PITCH_DEGREES = 90.0d;
  private static final double FULL_TURN_DEGREES = 360.0d;
  private static final double LOOK_DISTANCE_BLOCKS = 10.0d;
  private static final int FIRST_SELECTED_HOTBAR_SLOT = 3;
  private static final int SECOND_SELECTED_HOTBAR_SLOT = 5;
  private static final int PIXEL_CHANGE_THRESHOLD = 24;
  private static final int STABLE_FRAME_COUNT = 3;
  private static final int CHEST_DISTANCE_BLOCKS = 2;
  private static final int GLASS_DISTANCE_BLOCKS = 3;
  private static final int STRUCTURE_DISTANCE_BLOCKS = 3;
  private static final int FIXTURE_ENTITY_RADIUS_BLOCKS = 16;
  private static final double FIXTURE_ENTITY_DISTANCE_BLOCKS = 3.0d;
  private static final double TELEPORT_DISTANCE_BLOCKS = 2.0d;
  private static final double POSITION_TOLERANCE_BLOCKS = 0.5d;
  private static final double FALL_OFFSET_BLOCKS = 9.0d;
  private static final double FALL_HEIGHT_BLOCKS = 60.0d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SHORT_TIMEOUT = Duration.ofMillis(500);
  private static final Duration NEVER_DURATION = Duration.ofSeconds(1);

  private static void awaitPlayerOnTheGround() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    awaitPlayer(
        SCENARIO_TIMEOUT,
        player -> player.movement().onGround(),
        "a player standing on the ground, so the chunk below it never reached the client");
  }

  private static void awaitPlayerWithoutScreen() {
    awaitPlayerOnTheGround();
    CLIENT.closeAllScreens();
  }

  private static void awaitPlayerWithWorldSetup() {
    awaitPlayerOnTheGround();
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);
  }

  private static Position playerPositionWithWorldSetup() {
    awaitPlayerWithWorldSetup();

    return player().position();
  }

  private static Parameters fixtureEntity(UUID entity) {
    return Parameters.of("uuid", entity.toString()).with("radius", FIXTURE_ENTITY_RADIUS_BLOCKS);
  }

  private static Parameters spawnFixtureEntityNear(Position position) {
    UUID entity =
        CLIENT.spawnEntity(
            FIXTURE_ENTITY,
            position.x() + FIXTURE_ENTITY_DISTANCE_BLOCKS,
            position.y(),
            position.z(),
            true);
    Parameters spawned = fixtureEntity(entity);
    CLIENT.await(OBSERVATION_TIMEOUT, Until.entityPresent(spawned));

    return spawned;
  }

  private static TestArea cubeAhead(int distanceBlocks) {
    Position position = playerPositionWithWorldSetup();
    int x = blockX(position) + distanceBlocks;
    int y = blockY(position);
    int z = blockZ(position);

    return TestArea.between(x, y, z, x + 1, y + 1, z + 1);
  }

  private static void clearAsFixture(int x, int y, int z) {
    CLIENT.setBlock(x, y, z, AIR_BLOCK);
  }

  private static void awaitCorners(TestArea area, String minCornerBlock, String maxCornerBlock) {
    CLIENT.await(
        OBSERVATION_TIMEOUT,
        Until.blockState(area.minX(), area.minY(), area.minZ(), minCornerBlock),
        Until.blockState(area.maxX(), area.maxY(), area.maxZ(), maxCornerBlock));
  }

  private static void awaitCornersThenCleanUp(
      TestArea area, String minCornerBlock, String maxCornerBlock) {
    awaitCorners(area, minCornerBlock, maxCornerBlock);
    CLIENT.cleanUpFixtures();
    awaitCorners(area, AIR_BLOCK, AIR_BLOCK);
  }

  private static Player player() {
    StatePlayerGetResult state = CLIENT.state().playerGet();
    Assertions.assertTrue(state.available(), state.toString());

    return state.player().orElseThrow();
  }

  private static Player awaitPlayer(
      Duration timeout, Predicate<Player> matches, String expectation) {
    return CLIENT.awaitValue(expectation, TestRunnerHelpersClientTest::player, matches, timeout);
  }

  private static long timeOfDay() {
    return Math.floorMod(CLIENT.state().worldGet().world().orElseThrow().dayTime(), TICKS_PER_DAY);
  }

  private static Until dayTimeNear(long timeOfDay) {
    return Until.dayTimeWithin(
        timeOfDay, Math.floorMod(timeOfDay + DAY_TIME_TOLERANCE_TICKS, TICKS_PER_DAY));
  }

  private static long dayTimeReplacedBy(long dayTime) {
    return CLIENT
        .control()
        .worldTime(Parameters.of().with(CoopTimeCommandHandler.PARAM_DAY_TIME, dayTime))
        .previousDayTime();
  }

  private static long randomTickSpeedReplacedBy(long randomTickSpeed) {
    Parameters gameRules = Parameters.of().with(RANDOM_TICK_SPEED_RULE, randomTickSpeed);

    return CLIENT
        .control()
        .worldGameRules(
            Parameters.of().with(CoopGameRulesCommandHandler.PARAM_GAME_RULES, gameRules))
        .previousGameRules()
        .get(RANDOM_TICK_SPEED_RULE)
        .asLong();
  }

  private static World world() {
    return CLIENT.state().worldGet().world().orElseThrow();
  }

  private static double degreesBetween(double fromDegrees, double toDegrees) {
    return Math.abs(Math.IEEEremainder(toDegrees - fromDegrees, FULL_TURN_DEGREES));
  }

  private static void selectHotbarSlot(int slot) {
    CLIENT.control().hotbarSelect(Parameters.of().with("slot", slot));
    CLIENT.await(Until.hotbarSlot(slot));
  }

  private static String retainSettledFrame() {
    return CLIENT
        .compare(
            CLIENT.retainFrame(),
            CompareOptions.DEFAULT.withAwaitStable(STABLE_FRAME_COUNT).withRetainedFrame(true))
        .comparison()
        .frameId()
        .orElseThrow();
  }

  private static String retainGroundFrameOnHotbarSlot(int slot) {
    awaitPlayerWithWorldSetup();
    CLIENT.closeAllScreens();
    CLIENT.clearInventory();
    CLIENT.renderSettings(Parameters.of().with("hand", false).with("daylightCycle", false));
    CLIENT
        .camera()
        .look(
            Parameters.of("mode", MoveMode.ABSOLUTE.wireName())
                .with("yaw", 0.0d)
                .with("pitch", STRAIGHT_DOWN_PITCH_DEGREES));
    awaitPlayer(
        OBSERVATION_TIMEOUT,
        player ->
            degreesBetween(player.rotation().pitch(), STRAIGHT_DOWN_PITCH_DEGREES)
                <= ROTATION_TOLERANCE_DEGREES,
        "the player looking straight down");
    selectHotbarSlot(slot);

    return retainSettledFrame();
  }

  private static CompareOptions settledComparison() {
    return CompareOptions.DEFAULT
        .withTolerance(PIXEL_CHANGE_THRESHOLD)
        .withAwaitStable(STABLE_FRAME_COUNT);
  }

  private static void subscribeToChat() {
    CLIENT
        .events()
        .subscribe(
            Parameters.of()
                .withStrings("events", List.of(EventName.CHAT_MESSAGE_RECEIVED.wireName())));
  }

  private static String writeChatLine(EventRecorder events) {
    CLIENT.runCommand(COMMAND_FAILING_INTO_THE_CHAT);

    return events
        .await(EventName.CHAT_MESSAGE_RECEIVED.wireName(), OBSERVATION_TIMEOUT)
        .data()
        .string("text");
  }

  private static List<ItemStack> occupiedStacks() {
    return CLIENT.inventory().slots().stream().filter(stack -> stack.count() > 0).toList();
  }

  private static void restoreStacks(List<ItemStack> stacks) {
    for (ItemStack stack : stacks) {
      CLIENT.setItemInSlot((int) stack.slot(), stack.item(), (int) stack.count());
    }
  }

  private static int blockX(Position position) {
    return (int) Math.floor(position.x());
  }

  private static int blockY(Position position) {
    return (int) Math.floor(position.y());
  }

  private static int blockZ(Position position) {
    return (int) Math.floor(position.z());
  }

  private static void openPauseScreen() {
    CLIENT.closeAllScreens();
    CLIENT.pressKey(KeyNames.KEY_ESCAPE);
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("ensureWorld keeps a loaded world instead of creating a new one")
  void ensureWorldKeepsTheLoadedWorld() {
    awaitPlayerOnTheGround();
    World before = CLIENT.state().worldGet().world().orElseThrow();
    GameMode previousGameMode = CLIENT.gameMode();

    try {
      CLIENT.ensureWorld();

      World after = CLIENT.state().worldGet().world().orElseThrow();
      Assertions.assertEquals(before.dimension(), after.dimension());
      Assertions.assertTrue(after.gameTime() >= before.gameTime(), before + " -> " + after);
    } finally {
      CLIENT.ensureWorld(WorldSetup.DEFAULT.withGameMode(previousGameMode));
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("runCommand waits for the effect the command has on the world")
  void runCommandWaitsForItsEffect() {
    Position position = playerPositionWithWorldSetup();
    int x = blockX(position) + GLASS_DISTANCE_BLOCKS;
    int y = blockY(position);
    int z = blockZ(position);
    clearAsFixture(x, y, z);

    CommandRunResult result =
        CLIENT.runCommand(
            "setblock " + x + " " + y + " " + z + " " + GLASS_BLOCK,
            Until.blockState(x, y, z, GLASS_BLOCK));

    Assertions.assertTrue(result.sent(), result.toString());
    CLIENT.assertState(Until.blockState(x, y, z, GLASS_BLOCK));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("runCommand catches the chat answer the command gets right away")
  void runCommandCatchesAnImmediateChatAnswer() {
    awaitPlayerWithWorldSetup();

    CommandRunResult result =
        CLIENT.runCommand(
            COMMAND_FAILING_INTO_THE_CHAT, Until.chatMessage(FAILURE_OF_THE_SUMMON_COMMAND));

    Assertions.assertTrue(result.sent(), result.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("fill places the block and cleanUpFixtures turns the area back into air")
  void fillIsClearedByCleanUpFixtures() {
    TestArea cube = cubeAhead(GLASS_DISTANCE_BLOCKS);

    CLIENT.fill(cube, GLASS_BLOCK);

    awaitCornersThenCleanUp(cube, GLASS_BLOCK, GLASS_BLOCK);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("placeStructure places a structure file and cleanUpFixtures clears its box")
  void placeStructureFromFileIsClearedByCleanUpFixtures(@TempDir Path temporaryDirectory)
      throws IOException {
    TestArea expected = cubeAhead(STRUCTURE_DISTANCE_BLOCKS);
    Path structureFile = temporaryDirectory.resolve("glass_and_planks.nbt");
    try (InputStream structure =
        TestRunnerHelpersClientTest.class.getResourceAsStream(STRUCTURE_RESOURCE)) {
      Files.copy(structure, structureFile);
    }

    TestArea placed =
        CLIENT.placeStructure(structureFile, expected.minX(), expected.minY(), expected.minZ());

    Assertions.assertEquals(expected, placed);
    awaitCornersThenCleanUp(placed, GLASS_BLOCK, PLANKS_BLOCK);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("saveStructure writes a file that placeStructure rebuilds after a clean up")
  void savedStructureIsPlacedAgain(@TempDir Path temporaryDirectory) {
    TestArea cube = cubeAhead(STRUCTURE_DISTANCE_BLOCKS);
    CLIENT.fill(cube, GLASS_BLOCK);
    CLIENT.setBlock(cube.maxX(), cube.maxY(), cube.maxZ(), PLANKS_BLOCK);
    awaitCorners(cube, GLASS_BLOCK, PLANKS_BLOCK);
    Path structureFile = temporaryDirectory.resolve("saved_cube.nbt");

    TestArea saved = CLIENT.saveStructure(cube, structureFile);
    CLIENT.cleanUpFixtures();
    awaitCorners(cube, AIR_BLOCK, AIR_BLOCK);
    TestArea placed = CLIENT.placeStructure(structureFile, cube.minX(), cube.minY(), cube.minZ());

    Assertions.assertEquals(cube, saved);
    Assertions.assertEquals(cube, placed);
    awaitCornersThenCleanUp(placed, GLASS_BLOCK, PLANKS_BLOCK);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("spawnEntity spawns an entity and cleanUpFixtures removes it again")
  void spawnEntityIsRemovedByCleanUpFixtures() {
    Parameters spawned = spawnFixtureEntityNear(playerPositionWithWorldSetup());

    CLIENT.cleanUpFixtures();

    CLIENT.await(OBSERVATION_TIMEOUT, Until.entityAbsent(spawned));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("spawnEntity applies rotation and NBT at a position counted from a test area")
  void spawnEntityAppliesRotationAndNbt() {
    Position player = playerPositionWithWorldSetup();
    TestArea scene = TestArea.block(blockX(player), blockY(player), blockZ(player));
    Position sheepPosition = scene.positionAt(FIXTURE_ENTITY_DISTANCE_BLOCKS + 0.5d, 0.0d, 0.5d);

    UUID entity =
        CLIENT.spawnEntity(
            EntitySpawn.of(SHEEP_ENTITY, sheepPosition)
                .withRotation(TELEPORT_YAW_DEGREES, 0.0f)
                .withNbt(SHORN_RED_SHEEP_NBT)
                .withNoAi(true));
    Entity sheep =
        CLIENT.awaitEntity(
            fixtureEntity(entity),
            spawned ->
                Math.abs(spawned.rotation().yaw() - TELEPORT_YAW_DEGREES)
                    <= ROTATION_TOLERANCE_DEGREES,
            OBSERVATION_TIMEOUT);

    Assertions.assertEquals(SHEEP_ENTITY, sheep.type());
    Assertions.assertEquals(sheepPosition.x(), sheep.position().x(), POSITION_TOLERANCE_BLOCKS);
    CLIENT.cleanUpFixtures();
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("runCommand names the allowlist option when the policy refuses a command")
  void runCommandHintsAtTheAllowlist() {
    awaitPlayerOnTheGround();

    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.runCommand(COMMAND_OUTSIDE_THE_ALLOWLIST));

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED, refused.errorCode().orElseThrow(), refused.getMessage());
    Assertions.assertTrue(
        refused.getMessage().contains("withAllowedCommands(\"weather\")"), refused.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("setGameMode switches the game mode and restores the previous one on close")
  void setGameModeRestoresThePreviousGameMode() {
    awaitPlayerWithWorldSetup();
    GameMode previousGameMode = CLIENT.gameMode();

    try (TemporaryChange adventure = CLIENT.setGameMode(GameMode.ADVENTURE)) {
      Assertions.assertEquals(GameMode.ADVENTURE, CLIENT.gameMode());
    }

    Assertions.assertEquals(previousGameMode, CLIENT.gameMode());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("setDayTime changes the day time and restores the previous one on close")
  void setDayTimeRestoresThePreviousDayTime() {
    awaitPlayerWithWorldSetup();
    long previousTimeOfDay = timeOfDay();

    try (TemporaryChange midnight = CLIENT.setDayTime(MIDNIGHT_DAY_TIME)) {
      CLIENT.assertState(dayTimeNear(MIDNIGHT_DAY_TIME));
    }

    CLIENT.assertState(dayTimeNear(previousTimeOfDay));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("setDayTime restores the absolute day time, the day count included")
  void setDayTimeKeepsTheDayCount() {
    awaitPlayerWithWorldSetup();
    long morningOfALaterDay = LATER_DAY * TICKS_PER_DAY + MORNING_TIME_OF_DAY;

    try (TemporaryChange laterDay = CLIENT.setDayTime(morningOfALaterDay)) {
      try (TemporaryChange midnight = CLIENT.setDayTime(MIDNIGHT_DAY_TIME)) {
        CLIENT.assertState(dayTimeNear(MIDNIGHT_DAY_TIME));
      }

      long restoredDayTime = dayTimeReplacedBy(morningOfALaterDay);
      Assertions.assertEquals(
          LATER_DAY, restoredDayTime / TICKS_PER_DAY, "restored day time " + restoredDayTime);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The input scenario world does not spawn mobs on its own")
  void inputScenarioWorldDoesNotSpawnMobs() {
    awaitPlayerWithWorldSetup();
    Parameters gameRules = Parameters.of().with(MOB_SPAWNING_RULE, false);

    Assertions.assertFalse(
        CLIENT
            .control()
            .worldGameRules(
                Parameters.of().with(CoopGameRulesCommandHandler.PARAM_GAME_RULES, gameRules))
            .previousGameRules()
            .get(MOB_SPAWNING_RULE)
            .asBoolean());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("setGameRule changes a game rule and restores the previous value on close")
  void setGameRuleRestoresThePreviousValue() {
    awaitPlayerWithWorldSetup();
    long originalRandomTickSpeed = randomTickSpeedReplacedBy(PROBED_RANDOM_TICK_SPEED);
    long raisedRandomTickSpeed = originalRandomTickSpeed + RANDOM_TICK_SPEED_STEP;

    try (TemporaryChange raised =
        CLIENT.setGameRule(RANDOM_TICK_SPEED_RULE, raisedRandomTickSpeed)) {
      Assertions.assertEquals(
          raisedRandomTickSpeed, randomTickSpeedReplacedBy(raisedRandomTickSpeed));
    }

    Assertions.assertEquals(
        PROBED_RANDOM_TICK_SPEED, randomTickSpeedReplacedBy(originalRandomTickSpeed));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("ensureWorld aligns the game mode and game rules of the loaded world")
  void ensureWorldAlignsTheLoadedWorld() {
    awaitPlayerWithWorldSetup();
    World before = world();
    GameMode previousGameMode = CLIENT.gameMode();
    long originalRandomTickSpeed = randomTickSpeedReplacedBy(PROBED_RANDOM_TICK_SPEED);
    long alignedRandomTickSpeed = originalRandomTickSpeed + RANDOM_TICK_SPEED_STEP;

    try {
      CLIENT.ensureWorld(
          WorldSetup.adventure().withGameRule(RANDOM_TICK_SPEED_RULE, alignedRandomTickSpeed));

      World after = world();
      Assertions.assertEquals(before.dimension(), after.dimension());
      Assertions.assertTrue(after.gameTime() >= before.gameTime(), before + " -> " + after);
      Assertions.assertEquals(GameMode.ADVENTURE, CLIENT.gameMode());
      Assertions.assertEquals(
          alignedRandomTickSpeed, randomTickSpeedReplacedBy(alignedRandomTickSpeed));
      Player settled = player();
      Assertions.assertTrue(
          settled.movement().onGround()
              || settled.movement().swimming()
              || settled.movement().flying(),
          settled.toString());
    } finally {
      CLIENT.ensureWorld(
          WorldSetup.DEFAULT
              .withGameMode(previousGameMode)
              .withGameRule(RANDOM_TICK_SPEED_RULE, originalRandomTickSpeed));
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("ensureWorld puts a falling player back on its first settled position")
  void ensureWorldReturnsAFallingPlayerToItsFirstSettledPosition() {
    Position start = playerPositionWithWorldSetup();
    GameMode previousGameMode = CLIENT.gameMode();
    double fallX = start.x() + FALL_OFFSET_BLOCKS;

    try {
      CLIENT.ensureWorld(WorldSetup.DEFAULT.withGameMode(GameMode.CREATIVE));
      CLIENT.teleport(fallX, start.y() + FALL_HEIGHT_BLOCKS, start.z() + FALL_OFFSET_BLOCKS);

      CLIENT.ensureWorld(WorldSetup.DEFAULT.withGameMode(GameMode.CREATIVE));

      Player settled = player();
      Assertions.assertTrue(settled.movement().onGround(), settled.toString());
      Assertions.assertTrue(
          Math.abs(settled.position().x() - fallX) > POSITION_TOLERANCE_BLOCKS,
          "The player landed below the fall instead of on its first settled position: " + settled);
    } finally {
      CLIENT.teleport(start.x(), start.y(), start.z());
      CLIENT.ensureWorld(WorldSetup.DEFAULT.withGameMode(previousGameMode));
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("playerPosition and playerHealth read the current player state")
  void playerPositionAndHealthMatchThePlayerState() {
    awaitPlayerOnTheGround();
    Position expected = player().position();

    Position position = CLIENT.playerPosition();

    Assertions.assertEquals(expected.x(), position.x(), POSITION_TOLERANCE_BLOCKS);
    Assertions.assertEquals(expected.y(), position.y(), POSITION_TOLERANCE_BLOCKS);
    Assertions.assertEquals(expected.z(), position.z(), POSITION_TOLERANCE_BLOCKS);
    Assertions.assertTrue(CLIENT.playerHealth() > 0.0d, player().toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("lookAtPoint turns the player towards a point east of it")
  void lookAtPointFacesThePoint() {
    awaitPlayerOnTheGround();
    Position position = CLIENT.playerPosition();

    CLIENT.lookAtPoint(position.x() + LOOK_DISTANCE_BLOCKS, position.y(), position.z());

    awaitPlayer(
        OBSERVATION_TIMEOUT,
        player ->
            degreesBetween(player.rotation().yaw(), EAST_YAW_DEGREES)
                <= ROTATION_TOLERANCE_DEGREES,
        "the player facing east");
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("isScreenInstanceOf follows the open screen and its superclasses")
  void isScreenInstanceOfFollowsTheOpenScreen() {
    awaitPlayerWithoutScreen();
    Assertions.assertFalse(CLIENT.isScreenInstanceOf(CHAT_SCREEN_CLASS));

    CLIENT.pressBindingAndAwaitScreen(CHAT_BINDING, Until.screenInstanceOf(CHAT_SCREEN_CLASS));
    Assertions.assertTrue(CLIENT.isScreenInstanceOf(CHAT_SCREEN_CLASS));

    CLIENT.closeAllScreens();
    Assertions.assertFalse(CLIENT.isScreenInstanceOf(CHAT_SCREEN_CLASS));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A session hides the chat and toasts unless it asks for them")
  void sessionHidesChatAndToastsByDefault() {
    awaitPlayerOnTheGround();

    RenderSettings settings = CLIENT.render().settingsGet().settings();

    Assertions.assertEquals(Optional.of(false), settings.chat(), settings.toString());
    Assertions.assertEquals(Optional.of(false), settings.toasts(), settings.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("assertChangedIn locates a hotbar selection change in the bottom middle area")
  void assertChangedInLocatesTheHotbarSelection() {
    String baseline = retainGroundFrameOnHotbarSlot(FIRST_SELECTED_HOTBAR_SLOT);

    selectHotbarSlot(SECOND_SELECTED_HOTBAR_SLOT);

    Assertions.assertEquals(
        Set.of(ScreenArea.BOTTOM),
        CLIENT.assertChangedIn(baseline, settledComparison(), ScreenArea.BOTTOM));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("assertChangedIn fails without a change and for a change outside its areas")
  void assertChangedInRejectsMissingAndMisplacedChanges() {
    String baseline = retainGroundFrameOnHotbarSlot(FIRST_SELECTED_HOTBAR_SLOT);

    AssertionError unchanged =
        Assertions.assertThrows(
            AssertionError.class,
            () -> CLIENT.assertChangedIn(baseline, settledComparison(), ScreenArea.BOTTOM));
    Assertions.assertTrue(unchanged.getMessage().contains("no area"), unchanged.getMessage());

    selectHotbarSlot(SECOND_SELECTED_HOTBAR_SLOT);

    AssertionError misplaced =
        Assertions.assertThrows(
            AssertionError.class,
            () -> CLIENT.assertChangedIn(baseline, settledComparison(), ScreenArea.TOP_RIGHT));
    Assertions.assertTrue(
        misplaced.getMessage().contains(ScreenArea.BOTTOM.name()), misplaced.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("closeAllScreens closes stacked screens until none is open")
  void closeAllScreensClosesStackedScreens() {
    awaitPlayerOnTheGround();
    openPauseScreen();
    CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY), Until.screen(OPTIONS_SCREEN_ID));

    CLIENT.closeAllScreens();

    Assertions.assertEquals(Until.NO_SCREEN_ID, CLIENT.screenId());
  }

  @Test
  @DisplayName("clickAndAwait refuses a click without a condition to wait for")
  void clickAndAwaitNeedsACondition() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY)));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("menuSlot reads an equipped hotbar item through the open inventory menu")
  void menuSlotShowsTheEquippedHotbarItem() {
    awaitPlayerWithWorldSetup();
    CLIENT.closeAllScreens();
    int hotbarSlot = CLIENT.equip(FIRST_HOTBAR_ITEM);

    CLIENT.pressBindingAndAwaitScreen(
        INVENTORY_BINDING, Until.screenInstanceOf(ABSTRACT_CONTAINER_SCREEN_CLASS));

    Assertions.assertEquals(INVENTORY_MENU_SLOT_COUNT, CLIENT.menuSlots().size());
    Assertions.assertEquals(
        FIRST_HOTBAR_ITEM,
        CLIENT.menuSlot(INVENTORY_MENU_FIRST_HOTBAR_INDEX + hotbarSlot).item().item());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("holdKey keeps the player sneaking until the held key is released")
  void holdKeySneaksUntilReleased() {
    awaitPlayerWithoutScreen();

    try (HeldInput sneak = CLIENT.holdKey(SNEAK_KEY)) {
      awaitPlayer(OBSERVATION_TIMEOUT, player -> player.movement().sneaking(), "a sneaking player");
    }

    awaitPlayer(
        OBSERVATION_TIMEOUT,
        player -> !player.movement().sneaking(),
        "a player standing up after the key was released");
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("teleport moves the player and waits until the client arrived")
  void teleportMovesThePlayer() {
    Position start = playerPositionWithWorldSetup();

    try {
      CLIENT.teleport(start.x() + TELEPORT_DISTANCE_BLOCKS, start.y(), start.z());

      Position moved = player().position();
      Assertions.assertEquals(
          start.x() + TELEPORT_DISTANCE_BLOCKS,
          moved.x(),
          POSITION_TOLERANCE_BLOCKS,
          moved.toString());
    } finally {
      CLIENT.teleport(start.x(), start.y(), start.z());
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("giveItem and equip put an item into the hand of the player")
  void giveItemAndEquipSelectTheItem() {
    awaitPlayerWithWorldSetup();

    try {
      long countBefore = CLIENT.itemCount(GIVEN_ITEM);
      int givenSlot = CLIENT.giveItem(GIVEN_ITEM, GIVEN_ITEM_COUNT);
      int equippedSlot = CLIENT.equip(GIVEN_ITEM);

      Assertions.assertEquals(countBefore + GIVEN_ITEM_COUNT, CLIENT.itemCount(GIVEN_ITEM));
      Assertions.assertTrue(CLIENT.slotOf(GIVEN_ITEM).isPresent());
      Assertions.assertTrue(
          CLIENT.itemStacks(GIVEN_ITEM).stream().anyMatch(stack -> stack.slot() == givenSlot));
      Assertions.assertEquals(givenSlot, equippedSlot);
      Assertions.assertTrue(equippedSlot < HOTBAR_SIZE, "Slot " + equippedSlot);
      CLIENT.assertState(
          Until.hotbarSlot(equippedSlot), Until.itemInSlot(equippedSlot, GIVEN_ITEM));
    } finally {
      CLIENT.equip(FIRST_HOTBAR_ITEM);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("setItemInSlot replaces the stack in a slot with an item carrying components")
  void setItemInSlotReplacesTheStackWithItsComponents() {
    awaitPlayerWithWorldSetup();

    CLIENT.setItemInSlot(LAST_MAIN_INVENTORY_SLOT, DAMAGED_FISHING_ROD);
    long damage =
        CLIENT.inventory().slots().stream()
            .filter(stack -> stack.slot() == LAST_MAIN_INVENTORY_SLOT)
            .findFirst()
            .orElseThrow()
            .damage();
    Assertions.assertEquals(FISHING_ROD_DAMAGE, damage);

    CLIENT.setItemInSlot(LAST_MAIN_INVENTORY_SLOT, FIRST_HOTBAR_ITEM, GIVEN_ITEM_COUNT);
    CLIENT.assertState(
        Until.itemInSlot(LAST_MAIN_INVENTORY_SLOT, FIRST_HOTBAR_ITEM, GIVEN_ITEM_COUNT));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("clearInventory empties every slot, the seeded hotbar is put back afterwards")
  void clearInventoryEmptiesEverySlot() {
    awaitPlayerWithWorldSetup();

    List<ItemStack> seededStacks = occupiedStacks();
    try {
      CLIENT.setItemInSlot(LAST_MAIN_INVENTORY_SLOT, GIVEN_ITEM, GIVEN_ITEM_COUNT);
      CLIENT.clearInventory();

      Assertions.assertTrue(
          CLIENT.inventory().slots().stream().allMatch(stack -> stack.count() == 0));
    } finally {
      restoreStacks(seededStacks);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("resetScene removes nearby entities and the inventory without a chat line")
  void resetSceneClearsEntitiesAndInventoryWithoutChat() {
    Position position = playerPositionWithWorldSetup();
    List<ItemStack> seededStacks = occupiedStacks();
    subscribeToChat();
    try (EventRecorder events = CLIENT.record()) {
      String chatLine = writeChatLine(events);
      Parameters spawned = spawnFixtureEntityNear(position);
      CLIENT.setItemInSlot(LAST_MAIN_INVENTORY_SLOT, GIVEN_ITEM, GIVEN_ITEM_COUNT);

      ControlWorldResetResult reset =
          CLIENT.resetScene(SceneReset.DEFAULT.withRadius(FIXTURE_ENTITY_RADIUS_BLOCKS));

      Assertions.assertTrue(reset.removed() >= 1L, reset.toString());
      CLIENT.assertState(Until.entityAbsent(spawned));
      Assertions.assertTrue(
          CLIENT.inventory().slots().stream().allMatch(stack -> stack.count() == 0));
      Assertions.assertEquals(chatLine, writeChatLine(events), "resetScene wrote into the chat.");
    } finally {
      CLIENT.events().unsubscribe();
      restoreStacks(seededStacks);
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("runCommandSilently returns the feedback of a failed command instead of chatting")
  void runCommandSilentlyKeepsAFailureOutOfTheChat() {
    awaitPlayerWithWorldSetup();
    subscribeToChat();
    try (EventRecorder events = CLIENT.record()) {
      String chatLine = writeChatLine(events);

      ControlCommandRunResult silent = CLIENT.runCommandSilently(COMMAND_WITHOUT_A_TARGET);

      Assertions.assertEquals(0L, silent.result(), silent.toString());
      Assertions.assertFalse(silent.feedback().isBlank(), silent.toString());
      Assertions.assertEquals(
          chatLine, writeChatLine(events), "runCommandSilently wrote into the chat.");
    } finally {
      CLIENT.events().unsubscribe();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("withChat shows the hidden history unless it clears the history first")
  void withChatClearsTheHiddenHistory() {
    String baseline = retainGroundFrameOnHotbarSlot(FIRST_SELECTED_HOTBAR_SLOT);
    Optional<Boolean> chatBefore = CLIENT.render().settingsGet().settings().chat();
    subscribeToChat();
    try (EventRecorder events = CLIENT.record()) {
      writeChatLine(events);
    } finally {
      CLIENT.events().unsubscribe();
    }

    try (TemporaryChange shownChat = CLIENT.withChat(true, false)) {
      CLIENT.assertChangedIn(
          baseline,
          settledComparison(),
          ScreenArea.BOTTOM_LEFT,
          ScreenArea.BOTTOM,
          ScreenArea.BOTTOM_RIGHT);
    }
    try (TemporaryChange shownCleanChat = CLIENT.withChat(true, true)) {
      Assertions.assertEquals(
          Optional.of(true), CLIENT.render().settingsGet().settings().chat());
      AssertionError unchanged =
          Assertions.assertThrows(
              AssertionError.class,
              () -> CLIENT.assertChangedIn(baseline, settledComparison(), ScreenArea.BOTTOM_LEFT));
      Assertions.assertTrue(unchanged.getMessage().contains("no area"), unchanged.getMessage());
    }

    Assertions.assertEquals(chatBefore, CLIENT.render().settingsGet().settings().chat());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("teleport with yaw and pitch turns the player after moving")
  void teleportWithRotationTurnsThePlayer() {
    Position start = playerPositionWithWorldSetup();

    CLIENT.teleport(start.x(), start.y(), start.z(), TELEPORT_YAW_DEGREES, TELEPORT_PITCH_DEGREES);

    Assertions.assertEquals(
        TELEPORT_YAW_DEGREES, player().rotation().yaw(), ROTATION_TOLERANCE_DEGREES);
    Assertions.assertEquals(
        TELEPORT_PITCH_DEGREES, player().rotation().pitch(), ROTATION_TOLERANCE_DEGREES);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("openBlockScreen aims at a chest, uses it and waits for its container screen")
  void openBlockScreenOpensAChest() {
    Position position = playerPositionWithWorldSetup();
    CLIENT.closeAllScreens();
    int x = blockX(position) + CHEST_DISTANCE_BLOCKS;
    int y = blockY(position);
    int z = blockZ(position);
    CLIENT.setBlock(x, y, z, CHEST_BLOCK);
    CLIENT.await(OBSERVATION_TIMEOUT, Until.blockState(x, y, z, CHEST_BLOCK));

    try {
      CLIENT.openBlockScreen(x, y, z, Until.screenInstanceOf(CONTAINER_SCREEN_CLASS));

      CLIENT.assertState(Until.targetBlockAt(x, y, z));
    } finally {
      CLIENT.closeAllScreens();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("assertNever passes while the violation stays absent")
  void assertNeverPassesWithoutTheViolation() {
    awaitPlayerWithoutScreen();

    CLIENT.assertNever(NEVER_DURATION, Until.screen(PAUSE_SCREEN_ID));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("assertNever fails as soon as the violation holds")
  void assertNeverFailsOnTheViolation() {
    awaitPlayerWithoutScreen();

    AssertionError failure =
        Assertions.assertThrows(
            AssertionError.class, () -> CLIENT.assertNever(NEVER_DURATION, Until.noScreen()));

    Assertions.assertTrue(failure.getMessage().contains(Until.NO_SCREEN_ID), failure.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("tryAwait answers whether the conditions held within the timeout")
  void tryAwaitAnswersWithoutThrowing() {
    awaitPlayerWithoutScreen();

    Assertions.assertTrue(CLIENT.tryAwait(SHORT_TIMEOUT, Until.noScreen()));
    Assertions.assertFalse(CLIENT.tryAwait(SHORT_TIMEOUT, Until.screen(OPTIONS_SCREEN_ID)));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("awaitValue fails with the expectation and the last observed value")
  void awaitValueReportsTheLastObservation() {
    awaitPlayerWithoutScreen();

    AssertionError failure =
        Assertions.assertThrows(
            AssertionError.class,
            () ->
                CLIENT.awaitValue(
                    "the options screen",
                    CLIENT::screenId,
                    OPTIONS_SCREEN_ID::equals,
                    SHORT_TIMEOUT));

    Assertions.assertTrue(failure.getMessage().contains("the options screen"), failure.getMessage());
    Assertions.assertTrue(failure.getMessage().contains(Until.NO_SCREEN_ID), failure.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("isEnabled, isVisible and awaitWidget read the buttons of the pause screen")
  void widgetStateHelpersReadThePauseScreen() {
    awaitPlayerOnTheGround();
    openPauseScreen();

    Assertions.assertTrue(CLIENT.isEnabled(By.translationKey(OPTIONS_BUTTON_KEY)));
    Assertions.assertTrue(CLIENT.isVisible(By.translationKey(OPTIONS_BUTTON_KEY)));
    JsonValue returnToGame =
        CLIENT.awaitWidget(
            By.translationKey(RETURN_TO_GAME_BUTTON_KEY), widget -> widget.flag(FIELD_ENABLED));
    Assertions.assertTrue(returnToGame.flag(FIELD_ENABLED), returnToGame.toString());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("withIndex picks the same widget as the list of all matches")
  void withIndexPicksTheNthMatch() {
    awaitPlayerOnTheGround();
    openPauseScreen();
    List<JsonValue> vanillaWidgets = CLIENT.findWidgets(By.fromPackage(VANILLA_PACKAGE));
    Assumptions.assumeTrue(vanillaWidgets.size() > 1, vanillaWidgets.toString());

    JsonValue second = CLIENT.widget(By.fromPackage(VANILLA_PACKAGE).withIndex(1));

    Assertions.assertEquals(vanillaWidgets.get(1).string(By.FIELD_ID), second.string(By.FIELD_ID));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("By.tooltip finds an option of the video settings by its tooltip")
  void tooltipLocatorFindsAVideoOption() {
    awaitPlayerOnTheGround();
    openPauseScreen();
    CLIENT.clickAndAwait(By.translationKey(OPTIONS_BUTTON_KEY), Until.screen(OPTIONS_SCREEN_ID));
    CLIENT.clickAndAwait(
        By.translationKey(VIDEO_SETTINGS_BUTTON_KEY),
        Until.screenInstanceOf(VIDEO_SETTINGS_SCREEN_CLASS));
    List<JsonValue> widgets = CLIENT.widgets();
    JsonValue withTooltip =
        widgets.stream()
            .filter(
                widget ->
                    widget
                        .optionalString(By.FIELD_TOOLTIP)
                        .filter(text -> !text.isBlank())
                        .isPresent())
            .findFirst()
            .orElseGet(() -> Assertions.fail("No video option carries a tooltip: " + widgets));
    String tooltip = withTooltip.string(By.FIELD_TOOLTIP);

    JsonValue located = CLIENT.widget(By.tooltip(tooltip));

    Assertions.assertEquals(withTooltip.string(By.FIELD_ID), located.string(By.FIELD_ID));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A missing widget lists the widgets the screen offered instead")
  void missingWidgetListsTheOfferedWidgets() {
    awaitPlayerOnTheGround();
    openPauseScreen();

    WidgetNotFoundException missing =
        Assertions.assertThrows(
            WidgetNotFoundException.class,
            () -> CLIENT.widget(By.text("No widget carries this text"), SHORT_TIMEOUT));

    Assertions.assertTrue(missing.getMessage().contains(PAUSE_SCREEN_ID), missing.getMessage());
    Assertions.assertTrue(missing.getMessage().contains(OPTIONS_BUTTON_KEY), missing.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A timed-out wait lists the actual value of every condition and the open screen")
  void timedOutWaitListsTheActualValues() {
    awaitPlayerWithoutScreen();

    ConditionNotMetException timedOut =
        Assertions.assertThrows(
            ConditionNotMetException.class,
            () -> CLIENT.await(SHORT_TIMEOUT, Until.screen(OPTIONS_SCREEN_ID)));

    Assertions.assertTrue(timedOut.getMessage().contains("not held"), timedOut.getMessage());
    Assertions.assertTrue(
        timedOut.getMessage().contains("open screen: " + Until.NO_SCREEN_ID),
        timedOut.getMessage());
  }
}
