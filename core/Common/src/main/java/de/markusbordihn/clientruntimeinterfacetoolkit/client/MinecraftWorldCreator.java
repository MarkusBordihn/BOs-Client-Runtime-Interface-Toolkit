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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldCreation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.WorldStem;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.util.FileUtil;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorPresets;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.validation.ContentValidationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class MinecraftWorldCreator {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private MinecraftWorldCreator() {}

  public static String startCreatingInFreeFolder(WorldCreation creation) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level != null) {
      throw new IllegalStateException("A world is loaded, leave it before creating another one.");
    }

    if (minecraft.gui.overlay() != null) {
      throw new IllegalStateException("The client is still loading its resources.");
    }

    GameRules gameRules = gameRulesOf(creation.gameRules());
    String levelId = freeFolderOf(minecraft, creation.levelName());

    // WorldOpenFlows.createFreshLevel blocks until the world is loaded, far past the task deadline.
    minecraft.schedule(() -> createFresh(minecraft, levelId, creation, gameRules));
    return levelId;
  }

  static void createFresh(Minecraft minecraft, String levelId, WorldCreation creation) {
    createFresh(minecraft, levelId, creation, gameRulesOf(creation.gameRules()));
  }

  // 26.1 WorldOpenFlows.createFreshLevel no longer takes game rules, the integrated server does.
  private static void createFresh(
      Minecraft minecraft, String levelId, WorldCreation creation, GameRules gameRules) {
    openFreshLevel(minecraft, levelId, creation, gameRules);
    if (minecraft.hasSingleplayerServer()) {
      return;
    }

    log.warn("Creating the world {} failed, see the warning above, retrying once.", levelId);
    openFreshLevel(minecraft, levelId, creation, gameRulesOf(creation.gameRules()));
  }

  private static void openFreshLevel(
      Minecraft minecraft, String levelId, WorldCreation creation, GameRules gameRules) {
    Screen parentScreen = minecraft.gui.screen();
    minecraft.setScreenAndShow(
        new GenericMessageScreen(Component.translatable("selectWorld.data_read")));
    LevelStorageSource.LevelStorageAccess levelAccess;
    try {
      levelAccess = minecraft.getLevelSource().validateAndCreateAccess(levelId);
    } catch (IOException | ContentValidationException e) {
      log.warn("Unable to create the level folder {}:", levelId, e);
      minecraft.gui.setScreen(parentScreen);
      return;
    }

    LevelSettings levelSettings =
        new LevelSettings(
            creation.levelName(),
            gameTypeOf(creation),
            new LevelSettings.DifficultySettings(difficultyOf(creation), false, false),
            creation.allowCheats(),
            WorldDataConfiguration.DEFAULT);
    WorldOptions worldOptions =
        new WorldOptions(creation.seed(), creation.worldType() == WorldType.NORMAL, false);
    PackRepository packRepository = ServerPacksSource.createPackRepository(levelAccess);
    try {
      WorldStem worldStem =
          loadWorldStem(
              minecraft, packRepository, levelSettings, worldOptions, creation.worldType());
      minecraft.doWorldLoad(levelAccess, packRepository, worldStem, Optional.of(gameRules), true);
    } catch (Exception e) {
      log.warn("Unable to load the data packs of the new level {}:", levelId, e);
      levelAccess.safeClose();
      minecraft.gui.setScreen(parentScreen);
    }
  }

  private static WorldStem loadWorldStem(
      Minecraft minecraft,
      PackRepository packRepository,
      LevelSettings levelSettings,
      WorldOptions worldOptions,
      WorldType worldType)
      throws Exception {
    WorldLoader.InitConfig initConfig =
        new WorldLoader.InitConfig(
            new WorldLoader.PackConfig(
                packRepository, levelSettings.dataConfiguration(), false, false),
            Commands.CommandSelection.INTEGRATED,
            LevelBasedPermissionSet.GAMEMASTER);
    CompletableFuture<WorldStem> worldStem =
        WorldLoader.load(
            initConfig,
            context -> {
              WorldDimensions dimensions = dimensionsOf(context.datapackWorldRegistries(), worldType);
              WorldDimensions.Complete completeDimensions =
                  dimensions.bake(
                      context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM));
              return new WorldLoader.DataLoadOutput<>(
                  new LevelDataAndDimensions.WorldDataAndGenSettings(
                      new PrimaryLevelData(
                          levelSettings,
                          completeDimensions.specialWorldProperty(),
                          completeDimensions.lifecycle()),
                      new WorldGenSettings(worldOptions, dimensions)),
                  completeDimensions.dimensionsRegistryAccess());
            },
            WorldStem::new,
            Util.backgroundExecutor(),
            minecraft);
    minecraft.managedBlock(worldStem::isDone);
    return worldStem.get();
  }

  private static String freeFolderOf(Minecraft minecraft, String levelName) {
    try {
      return FileUtil.findAvailableName(minecraft.getLevelSource().getBaseDir(), levelName, "");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static WorldDimensions dimensionsOf(
      HolderLookup.Provider registries, WorldType worldType) {
    WorldDimensions dimensions =
        registries
            .lookupOrThrow(Registries.WORLD_PRESET)
            .getOrThrow(worldType == WorldType.NORMAL ? WorldPresets.NORMAL : WorldPresets.FLAT)
            .value()
            .createWorldDimensions();
    if (worldType != WorldType.VOID) {
      return dimensions;
    }

    return dimensions.replaceOverworldGenerator(
        registries,
        new FlatLevelSource(
            registries
                .lookupOrThrow(Registries.FLAT_LEVEL_GENERATOR_PRESET)
                .getOrThrow(FlatLevelGeneratorPresets.THE_VOID)
                .value()
                .settings()));
  }

  private static GameRules gameRulesOf(Map<String, String> values) {
    GameRules gameRules = new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures());
    Set<GameRule<?>> availableRules = gameRules.availableRules().collect(Collectors.toSet());
    for (Map.Entry<String, String> value : values.entrySet()) {
      Identifier ruleId = Identifier.tryParse(value.getKey());
      GameRule<?> rule = ruleId == null ? null : BuiltInRegistries.GAME_RULE.getValue(ruleId);
      if (rule == null || !availableRules.contains(rule)) {
        throw new IllegalArgumentException("Unknown game rule " + value.getKey() + ".");
      }

      setRule(gameRules, rule, value.getKey(), value.getValue());
    }

    return gameRules;
  }

  private static <T> void setRule(
      GameRules gameRules, GameRule<T> rule, String ruleName, String value) {
    T parsedValue =
        rule.deserialize(value)
            .result()
            .orElseThrow(
                () ->
                    new IllegalArgumentException(
                        "Game rule " + ruleName + " must be " + expectationOf(rule) + "."));
    gameRules.set(rule, parsedValue, null);
  }

  private static String expectationOf(GameRule<?> rule) {
    return rule.gameRuleType() == GameRuleType.BOOL
        ? "true or false"
        : "a whole number in its allowed range";
  }

  private static GameType gameTypeOf(WorldCreation creation) {
    return switch (creation.gameMode()) {
      case SURVIVAL -> GameType.SURVIVAL;
      case CREATIVE -> GameType.CREATIVE;
      case ADVENTURE -> GameType.ADVENTURE;
      case SPECTATOR -> GameType.SPECTATOR;
    };
  }

  private static Difficulty difficultyOf(WorldCreation creation) {
    return switch (creation.difficulty()) {
      case PEACEFUL -> Difficulty.PEACEFUL;
      case EASY -> Difficulty.EASY;
      case NORMAL -> Difficulty.NORMAL;
      case HARD -> Difficulty.HARD;
    };
  }
}
