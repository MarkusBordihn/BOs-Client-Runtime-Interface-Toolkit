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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.HeldInput;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.TemporaryChange;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.BlockPosition;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.GuiSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ItemStack;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Window;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class WorldInteractionClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String WORLD_SETUP_CAPABILITY = "world.setup";
  private static final String ATTACK_BINDING = "key.attack";
  private static final String INVENTORY_BINDING = "key.inventory";
  private static final String INVENTORY_SCREEN_ID = "minecraft:inventory";
  private static final String BLOCK_DROPS_RULE = "block_drops";
  private static final String AIR_BLOCK = "minecraft:air";
  private static final String DIRT_BLOCK = "minecraft:dirt";
  private static final String STONE_BLOCK = "minecraft:stone";
  private static final String FIXTURE_ENTITY = "minecraft:pig";
  private static final String DIAMOND_SWORD = "minecraft:diamond_sword";

  private static final int TARGET_DISTANCE_BLOCKS = 2;
  private static final int FIXTURE_ENTITY_RADIUS_BLOCKS = 16;
  private static final int DIRT_HOLD_TICKS = 40;
  private static final int TOO_SHORT_DIRT_HOLD_TICKS = 3;
  private static final int USE_HOLD_TICKS = 10;
  private static final int STONE_BY_HAND_HOLD_TICKS = 180;
  private static final long DIRT_BY_HAND_MINING_TICKS = 15L;
  // MultiPlayerGameMode.destroyProgress sums a float, so 150 steps of 1/150 stay just below 1.
  private static final long STONE_BY_HAND_MINING_TICKS = 151L;
  private static final int CRACKED_STAGE = 1;
  private static final double HIDDEN_PIG_DISTANCE_BLOCKS = 3.2d;
  private static final String ENERGY_TAG = "Energy";
  private static final long ENERGY_VALUE = 1234L;
  private static final String CUSTOM_DATA_COMPONENT = "minecraft:custom_data";
  private static final String SHARPNESS_NEEDING_THE_REGISTRIES =
      "enchantments={\"minecraft:sharpness\":1}";
  private static final String CHARGED_DIAMOND_SWORD =
      DIAMOND_SWORD
          + "[custom_data={"
          + ENERGY_TAG
          + ":"
          + ENERGY_VALUE
          + "},"
          + SHARPNESS_NEEDING_THE_REGISTRIES
          + "]";
  private static final int COMMAND_DAMAGE = 3;
  private static final long ATTACK_RECHARGE_TICKS = 25L;
  private static final double FULL_PIG_HEALTH = 10.0d;
  private static final double PIG_HEALTH_AFTER_A_PUNCH = 9.0d;
  private static final double PIG_HEALTH_AFTER_A_DIAMOND_SWORD = 3.0d;
  private static final double PIG_HEALTH_AFTER_THE_COMMAND = 7.0d;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration TOO_SHORT_HOLD_OBSERVATION = Duration.ofMillis(1500);
  private static final Duration DEFAULT_LIMIT_OBSERVATION = Duration.ofSeconds(9);

  private static void inSurvivalWithEmptyHands(Consumer<Position> scenario) {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
    CLIENT.awaitCapability(WORLD_SETUP_CAPABILITY, SCENARIO_TIMEOUT);
    CLIENT.closeAllScreens();
    List<ItemStack> seededStacks =
        CLIENT.inventory().slots().stream().filter(stack -> stack.count() > 0).toList();
    try (TemporaryChange survival = CLIENT.setGameMode(GameMode.SURVIVAL);
        TemporaryChange noDrops = CLIENT.setGameRule(BLOCK_DROPS_RULE, false)) {
      CLIENT.clearInventory();
      scenario.accept(CLIENT.playerPosition());
    } finally {
      CLIENT.cleanUpFixtures();
      for (ItemStack stack : seededStacks) {
        CLIENT.setItemInSlot((int) stack.slot(), stack.item(), (int) stack.count());
      }
    }
  }

  private static BlockPosition placeBlockInReach(Position player, String block) {
    BlockPosition target =
        new BlockPosition(
            (long) Math.floor(player.x()) + TARGET_DISTANCE_BLOCKS,
            (long) Math.floor(player.y()) + 1L,
            (long) Math.floor(player.z()));
    CLIENT.setBlock(target, block);

    return target;
  }

  private static Until isAir(BlockPosition block) {
    return Until.blockState(block, AIR_BLOCK);
  }

  private static UUID spawnPigInReach(Position player) {
    return CLIENT.spawnEntity(
        FIXTURE_ENTITY, player.x() + TARGET_DISTANCE_BLOCKS, player.y(), player.z(), true);
  }

  private static void awaitPigHealthMatching(UUID pig, DoublePredicate healthMatches) {
    CLIENT.awaitEntity(
        Parameters.of("uuid", pig.toString()).with("radius", FIXTURE_ENTITY_RADIUS_BLOCKS),
        found -> found.health().filter(healthMatches::test).isPresent(),
        OBSERVATION_TIMEOUT);
  }

  private static void awaitPigHealth(UUID pig, double expectedHealth) {
    awaitPigHealthMatching(pig, health -> health == expectedHealth);
  }

  private static void awaitHurtPig(UUID pig) {
    awaitPigHealthMatching(pig, health -> health < FULL_PIG_HEALTH);
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("mineBlock breaks a block by holding the attack button")
  void mineBlockBreaksABlock() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition dirt = placeBlockInReach(player, DIRT_BLOCK);

          long miningTicks = CLIENT.mineBlock(dirt, DIRT_HOLD_TICKS);

          CLIENT.assertState(isAir(dirt));
          Assertions.assertEquals(DIRT_BY_HAND_MINING_TICKS, miningTicks);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Mining reports the crack stage, and an aborted mining ends it")
  void anAbortedMiningEndsTheCrackStage() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition stone = placeBlockInReach(player, STONE_BLOCK);
          CLIENT.lookAt(stone);

          try (HeldInput attack = CLIENT.holdAttack(STONE_BY_HAND_HOLD_TICKS)) {
            CLIENT.await(OBSERVATION_TIMEOUT, Until.destroyStageAtLeast(CRACKED_STAGE));
          }

          CLIENT.await(OBSERVATION_TIMEOUT, Until.not(Until.destroyStageAtLeast(0)));
          CLIENT.assertState(Until.not(isAir(stone)));
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The inventory reports the NBT of an item")
  void theInventoryReportsTheNbtOfAnItem() {
    inSurvivalWithEmptyHands(
        player -> {
          CLIENT.giveItem(CHARGED_DIAMOND_SWORD);

          long energy =
              CLIENT
                  .itemStacks(DIAMOND_SWORD)
                  .get(0)
                  .nbt()
                  .orElseThrow()
                  .get(CUSTOM_DATA_COMPONENT)
                  .integer(ENERGY_TAG);

          Assertions.assertEquals(ENERGY_VALUE, energy);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The inventory screen reports the NBT of an item, the hotbar leaves it out")
  void theInventoryScreenReportsTheNbtOfAnItem() {
    inSurvivalWithEmptyHands(
        player -> {
          int slot = CLIENT.giveItem(CHARGED_DIAMOND_SWORD);
          ItemStack hotbarSword =
              CLIENT.state().hotbarGet().hotbar().orElseThrow().slots().stream()
                  .filter(stack -> stack.slot() == slot)
                  .findFirst()
                  .orElseThrow();
          CLIENT.pressBindingAndAwaitScreen(INVENTORY_BINDING, Until.screen(INVENTORY_SCREEN_ID));
          List<GuiSlot> screenSlots = CLIENT.state().guiGet().slots();
          CLIENT.closeAllScreens();

          GuiSlot swordSlot =
              screenSlots.stream()
                  .filter(guiSlot -> guiSlot.item().item().equals(DIAMOND_SWORD))
                  .findFirst()
                  .orElseThrow(() -> new AssertionError("No screen slot holds the sword."));
          Assertions.assertEquals(
              ENERGY_VALUE,
              swordSlot.item().nbt().orElseThrow().get(CUSTOM_DATA_COMPONENT).integer(ENERGY_TAG));
          Assertions.assertEquals(DIAMOND_SWORD, hotbarSword.item());
          Assertions.assertTrue(hotbarSword.nbt().isEmpty(), hotbarSword.toString());
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("holdUse places the held block against the targeted one")
  void holdUsePlacesTheHeldBlock() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition stone = placeBlockInReach(player, STONE_BLOCK);
          BlockPosition facingStone = new BlockPosition(stone.x() - 1L, stone.y(), stone.z());
          CLIENT.setBlock(facingStone, AIR_BLOCK);
          CLIENT.equip(DIRT_BLOCK);
          CLIENT.lookAt(stone);

          try (HeldInput use = CLIENT.holdUse(USE_HOLD_TICKS)) {
            CLIENT.await(OBSERVATION_TIMEOUT, Until.blockState(facingStone, DIRT_BLOCK));
          }

          CLIENT.assertState(Until.not(Until.itemCount(DIRT_BLOCK, 1)));
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A held attack mines without grabbing the operating system cursor")
  void aHeldAttackMinesWithoutGrabbingTheCursor() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition stone = placeBlockInReach(player, STONE_BLOCK);
          CLIENT.lookAt(stone);

          try (HeldInput attack = CLIENT.holdAttack(STONE_BY_HAND_HOLD_TICKS)) {
            CLIENT.await(OBSERVATION_TIMEOUT, Until.destroyStageAtLeast(CRACKED_STAGE));
            Window window = CLIENT.state().screenGet().window();

            Assertions.assertFalse(window.mouseGrabbed(), window.toString());
          }
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("lookAtEntity refuses a mob that another mob hides")
  void lookAtEntityRefusesAHiddenMob() {
    inSurvivalWithEmptyHands(
        player -> {
          UUID hiddenPig =
              CLIENT.spawnEntity(
                  FIXTURE_ENTITY,
                  player.x() + HIDDEN_PIG_DISTANCE_BLOCKS,
                  player.y(),
                  player.z(),
                  true);
          awaitPigHealth(hiddenPig, FULL_PIG_HEALTH);
          awaitPigHealth(spawnPigInReach(player), FULL_PIG_HEALTH);

          IllegalStateException refusal =
              Assertions.assertThrows(
                  IllegalStateException.class, () -> CLIENT.lookAtEntity(hiddenPig));

          Assertions.assertTrue(refusal.getMessage().contains(FIXTURE_ENTITY));
          Assertions.assertTrue(refusal.getMessage().contains(hiddenPig.toString()));
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("Holding the attack binding breaks a block")
  void holdingTheAttackBindingBreaksABlock() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition dirt = placeBlockInReach(player, DIRT_BLOCK);
          CLIENT.lookAt(dirt);

          try (HeldInput attack = CLIENT.holdBinding(ATTACK_BINDING)) {
            CLIENT.await(OBSERVATION_TIMEOUT, isAir(dirt));
          }
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A hold that ends too early leaves the block in place")
  void aTooShortHoldLeavesTheBlock() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition dirt = placeBlockInReach(player, DIRT_BLOCK);
          CLIENT.lookAt(dirt);

          try (HeldInput attack = CLIENT.holdAttack(TOO_SHORT_DIRT_HOLD_TICKS)) {
            CLIENT.assertNever(TOO_SHORT_HOLD_OBSERVATION, isAir(dirt));
          }
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("An explicit hold outlasts the default limit and breaks stone by hand")
  void anExplicitHoldOutlastsTheDefaultLimit() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition stone = placeBlockInReach(player, STONE_BLOCK);

          long miningTicks = CLIENT.mineBlock(stone, STONE_BY_HAND_HOLD_TICKS);

          CLIENT.assertState(isAir(stone));
          Assertions.assertEquals(STONE_BY_HAND_MINING_TICKS, miningTicks);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A forgotten hold ends at the default limit before stone breaks by hand")
  void aForgottenHoldEndsAtTheDefaultLimit() {
    inSurvivalWithEmptyHands(
        player -> {
          BlockPosition stone = placeBlockInReach(player, STONE_BLOCK);
          CLIENT.lookAt(stone);

          try (HeldInput attack = CLIENT.holdBinding(ATTACK_BINDING)) {
            CLIENT.assertNever(DEFAULT_LIMIT_OBSERVATION, isAir(stone));
          }
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("An attack with an empty hand deals one damage to a mob")
  void anEmptyHandDamagesAMob() {
    inSurvivalWithEmptyHands(
        player -> {
          UUID pig = spawnPigInReach(player);
          CLIENT.await(Until.ticksElapsed(ATTACK_RECHARGE_TICKS));

          CLIENT.attackEntity(pig);

          awaitPigHealth(pig, PIG_HEALTH_AFTER_A_PUNCH);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("An attack with a held sword deals the damage of the sword")
  void aHeldSwordDamagesAMob() {
    inSurvivalWithEmptyHands(
        player -> {
          UUID pig = spawnPigInReach(player);
          CLIENT.equip(DIAMOND_SWORD);
          CLIENT.await(Until.ticksElapsed(ATTACK_RECHARGE_TICKS));

          CLIENT.attackEntity(pig);

          awaitPigHealth(pig, PIG_HEALTH_AFTER_A_DIAMOND_SWORD);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("The damage command hurts a mob without any attack")
  void theDamageCommandHurtsAMob() {
    inSurvivalWithEmptyHands(
        player -> {
          UUID pig = spawnPigInReach(player);
          awaitPigHealth(pig, FULL_PIG_HEALTH);

          CLIENT.runCommandSilently("damage " + pig + " " + COMMAND_DAMAGE);

          awaitPigHealth(pig, PIG_HEALTH_AFTER_THE_COMMAND);
        });
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("An attack right after closing a screen still hits")
  void anAttackRightAfterClosingAScreenHits() {
    inSurvivalWithEmptyHands(
        player -> {
          UUID pig = spawnPigInReach(player);
          CLIENT.lookAtEntity(pig);
          CLIENT.pressBindingAndAwaitScreen(INVENTORY_BINDING, Until.screen(INVENTORY_SCREEN_ID));
          CLIENT.closeAllScreens();

          CLIENT.attack();

          awaitHurtPig(pig);
        });
  }
}
