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

import com.mojang.serialization.Dynamic;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldCreation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.FileUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorPresets;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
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

    if (minecraft.getOverlay() != null) {
      throw new IllegalStateException("The client is still loading its resources.");
    }

    GameRules gameRules = gameRulesOf(creation.gameRules());
    String levelId = freeFolderOf(minecraft, creation.levelName());

    // WorldOpenFlows.createFreshLevel blocks until the world is loaded, far past the task deadline.
    minecraft.tell(() -> createFresh(minecraft, levelId, creation, gameRules));
    return levelId;
  }

  static void createFresh(Minecraft minecraft, String levelId, WorldCreation creation) {
    createFresh(minecraft, levelId, creation, gameRulesOf(creation.gameRules()));
  }

  private static void createFresh(
      Minecraft minecraft, String levelId, WorldCreation creation, GameRules gameRules) {
    openFreshLevel(minecraft, levelId, creation, gameRules);
    if (minecraft.hasSingleplayerServer()) {
      return;
    }

    // WorldOpenFlows.createFreshLevel swallows a failed datapack load and stays on the title screen.
    log.warn("Creating the world {} failed, see the warning above, retrying once.", levelId);
    openFreshLevel(minecraft, levelId, creation, gameRulesOf(creation.gameRules()));
  }

  private static void openFreshLevel(
      Minecraft minecraft, String levelId, WorldCreation creation, GameRules gameRules) {
    minecraft
        .createWorldOpenFlows()
        .createFreshLevel(
            levelId,
            new LevelSettings(
                creation.levelName(),
                gameTypeOf(creation),
                false,
                difficultyOf(creation),
                creation.allowCheats(),
                gameRules,
                WorldDataConfiguration.DEFAULT),
            new WorldOptions(creation.seed(), creation.worldType() == WorldType.NORMAL, false),
            registryAccess -> dimensionsOf(registryAccess, creation.worldType()),
            minecraft.screen);
  }

  private static String freeFolderOf(Minecraft minecraft, String levelName) {
    try {
      return FileUtil.findAvailableName(minecraft.getLevelSource().getBaseDir(), levelName, "");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static WorldDimensions dimensionsOf(RegistryAccess registryAccess, WorldType worldType) {
    WorldDimensions dimensions =
        registryAccess
            .registryOrThrow(Registries.WORLD_PRESET)
            .getHolderOrThrow(
                worldType == WorldType.NORMAL ? WorldPresets.NORMAL : WorldPresets.FLAT)
            .value()
            .createWorldDimensions();
    if (worldType != WorldType.VOID) {
      return dimensions;
    }

    return dimensions.replaceOverworldGenerator(
        registryAccess,
        new FlatLevelSource(
            registryAccess
                .registryOrThrow(Registries.FLAT_LEVEL_GENERATOR_PRESET)
                .getHolderOrThrow(FlatLevelGeneratorPresets.THE_VOID)
                .value()
                .settings()));
  }

  private static GameRules gameRulesOf(Map<String, String> values) {
    Map<String, RuleKind> knownRules = knownRules();
    CompoundTag tag = new CompoundTag();
    for (Map.Entry<String, String> value : values.entrySet()) {
      RuleKind kind = knownRules.get(value.getKey());
      if (kind == null) {
        throw new IllegalArgumentException("Unknown game rule " + value.getKey() + ".");
      }

      if (!kind.accepts(value.getValue())) {
        throw new IllegalArgumentException(
            "Game rule " + value.getKey() + " must be " + kind.expectation + ".");
      }
      tag.putString(value.getKey(), value.getValue());
    }

    return new GameRules(new Dynamic<>(NbtOps.INSTANCE, tag));
  }

  private static Map<String, RuleKind> knownRules() {
    Map<String, RuleKind> knownRules = new HashMap<>();
    GameRules.visitGameRuleTypes(
        new GameRules.GameRuleTypeVisitor() {
          @Override
          public void visitBoolean(
              GameRules.Key<GameRules.BooleanValue> key,
              GameRules.Type<GameRules.BooleanValue> type) {
            knownRules.put(key.getId(), RuleKind.BOOLEAN);
          }

          @Override
          public void visitInteger(
              GameRules.Key<GameRules.IntegerValue> key,
              GameRules.Type<GameRules.IntegerValue> type) {
            knownRules.put(key.getId(), RuleKind.INTEGER);
          }
        });
    return knownRules;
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

  private enum RuleKind {
    BOOLEAN("true or false"),
    INTEGER("a whole number");

    private final String expectation;

    RuleKind(String expectation) {
      this.expectation = expectation;
    }

    private boolean accepts(String value) {
      if (this == BOOLEAN) {
        return value.equals("true") || value.equals("false");
      }

      try {
        Integer.parseInt(value);
        return true;
      } catch (NumberFormatException e) {
        return false;
      }
    }
  }
}
