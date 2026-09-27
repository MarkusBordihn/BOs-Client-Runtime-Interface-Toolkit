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

package de.markusbordihn.clientruntimeinterfacetoolkit.client;

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ClientScenario;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.scenario.ScenarioSlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ClientScenarioRunner {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final int SETTLE_TICKS = 40;
  private static final int CHANGE_INTERVAL_TICKS = 40;

  private static ClientScenario scenario = ClientScenario.EMPTY;
  private static Stage stage = Stage.DISABLED;
  private static int stageTicks;
  private static boolean alternatingCycle;

  private ClientScenarioRunner() {}

  public static void start() {
    scenario = ClientScenarios.requested();
    stage = scenario.id().isEmpty() ? Stage.DISABLED : Stage.AWAITING_MENU;
    stageTicks = 0;

    if (stage != Stage.DISABLED) {
      log.info("Preparing the client test scenario {} ...", scenario.id());
    }
  }

  public static void stop() {
    scenario = ClientScenario.EMPTY;
    stage = Stage.DISABLED;
    stageTicks = 0;
  }

  public static boolean isActive() {
    return stage != Stage.DISABLED;
  }

  public static void tick() {
    stageTicks++;

    switch (stage) {
      case AWAITING_MENU -> createScenarioLevel();
      case AWAITING_WORLD -> awaitLoadedWorld();
      case SEEDING -> seedHotbar();
      case CHANGING -> produceObservableChange();
      default -> {}
    }
  }

  private static void createScenarioLevel() {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.screen instanceof AccessibilityOnboardingScreen onboardingScreen) {
      log.info("Skipping the accessibility onboarding screen of a fresh client ...");
      onboardingScreen.onClose();
      return;
    }

    if (!(minecraft.screen instanceof TitleScreen)) {
      return;
    }

    enter(Stage.AWAITING_WORLD);
    deletePreviousScenarioLevel(minecraft);

    log.info("Creating the scenario level {} ...", scenario.levelName());
    minecraft
        .createWorldOpenFlows()
        .createFreshLevel(
            scenario.levelName(),
            new LevelSettings(
                scenario.levelName(),
                GameType.SURVIVAL,
                false,
                Difficulty.PEACEFUL,
                true,
                new GameRules(),
                WorldDataConfiguration.DEFAULT),
            new WorldOptions(scenario.levelSeed(), false, false),
            registryAccess ->
                registryAccess
                    .registryOrThrow(Registries.WORLD_PRESET)
                    .getHolderOrThrow(WorldPresets.FLAT)
                    .value()
                    .createWorldDimensions(),
            minecraft.screen);
  }

  private static void deletePreviousScenarioLevel(Minecraft minecraft) {
    LevelStorageSource levelSource = minecraft.getLevelSource();
    if (!levelSource.levelExists(scenario.levelName())) {
      return;
    }

    try (LevelStorageSource.LevelStorageAccess access =
        levelSource.createAccess(scenario.levelName())) {
      access.deleteLevel();
    } catch (IOException e) {
      log.error("Unable to delete the previous scenario level {}:", scenario.levelName(), e);
    }
  }

  private static void awaitLoadedWorld() {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) {
      return;
    }

    enter(Stage.SEEDING);
  }

  private static void seedHotbar() {
    if (stageTicks < SETTLE_TICKS) {
      return;
    }

    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null || player.connection == null) {
      return;
    }

    for (ScenarioSlot slot : scenario.hotbar()) {
      player.connection.sendCommand(ClientScenarios.hotbarCommand(slot));
    }

    player.getInventory().selected = scenario.selectedSlot();
    player.connection.send(new ServerboundSetCarriedItemPacket(scenario.selectedSlot()));

    enter(scenario.observableChanges() ? Stage.CHANGING : Stage.IDLE);
    log.info("Seeded the hotbar of the client test scenario {}.", scenario.id());
  }

  private static void produceObservableChange() {
    if (stageTicks < CHANGE_INTERVAL_TICKS) {
      return;
    }

    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null || player.connection == null) {
      return;
    }

    alternatingCycle = !alternatingCycle;
    player.connection.sendCommand(
        alternatingCycle
            ? ClientScenarios.STEP_FORWARD_COMMAND
            : ClientScenarios.STEP_BACK_COMMAND);
    player.connection.sendCommand(
        alternatingCycle
            ? ClientScenarios.NON_LETHAL_DAMAGE_COMMAND
            : ClientScenarios.FULL_HEAL_COMMAND);
    toggleContainerScreen(player);
    stageTicks = 0;
  }

  private static void toggleContainerScreen(LocalPlayer player) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.screen instanceof InventoryScreen) {
      minecraft.setScreen(null);
      return;
    }

    if (minecraft.screen == null) {
      minecraft.setScreen(new InventoryScreen(player));
    }
  }

  private static void enter(Stage nextStage) {
    stage = nextStage;
    stageTicks = 0;
  }

  private enum Stage {
    DISABLED,
    AWAITING_MENU,
    AWAITING_WORLD,
    SEEDING,
    CHANGING,
    IDLE
  }
}
