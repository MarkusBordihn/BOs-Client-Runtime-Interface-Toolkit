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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldSetupTest {

  @Test
  @DisplayName("The default world is a peaceful creative flat world without seed and rules")
  void defaultWorldIsPeacefulCreativeAndFlat() {
    Assertions.assertEquals(
        Parameters.of()
            .with(WorldSetup.PARAM_TYPE, "flat")
            .with(WorldSetup.PARAM_GAME_MODE, "creative")
            .with(WorldSetup.PARAM_DIFFICULTY, "peaceful"),
        WorldSetup.DEFAULT.toWorldCreate());
  }

  @Test
  @DisplayName("Each game mode factory changes only the game mode of the default world")
  void gameModeFactoriesChangeOnlyTheGameMode() {
    Assertions.assertEquals(WorldSetup.DEFAULT, WorldSetup.creative());
    Assertions.assertEquals(
        WorldSetup.DEFAULT.withGameMode(GameMode.SURVIVAL), WorldSetup.survival());
    Assertions.assertEquals(
        WorldSetup.DEFAULT.withGameMode(GameMode.ADVENTURE), WorldSetup.adventure());
    Assertions.assertEquals(
        WorldSetup.DEFAULT.withGameMode(GameMode.SPECTATOR), WorldSetup.spectator());
  }

  @Test
  @DisplayName("Type, difficulty, seed and game rules reach the world creation")
  void everyFieldReachesTheWorldCreation() {
    WorldSetup setup =
        WorldSetup.survival()
            .withType(WorldType.VOID)
            .withDifficulty(Difficulty.HARD)
            .withSeed(-42L)
            .withGameRule("doMobSpawning", false)
            .withGameRule("randomTickSpeed", 0L);

    Assertions.assertEquals(
        Parameters.of()
            .with(WorldSetup.PARAM_TYPE, "void")
            .with(WorldSetup.PARAM_GAME_MODE, "survival")
            .with(WorldSetup.PARAM_DIFFICULTY, "hard")
            .with(WorldSetup.PARAM_SEED, -42L)
            .with(
                WorldSetup.PARAM_GAME_RULES,
                Parameters.of().with("doMobSpawning", false).with("randomTickSpeed", 0L)),
        setup.toWorldCreate());
  }

  @Test
  @DisplayName("A later value for the same game rule replaces the earlier one")
  void laterGameRuleWins() {
    WorldSetup setup =
        WorldSetup.DEFAULT.withGameRule("doMobSpawning", true).withGameRule("doMobSpawning", false);

    Assertions.assertEquals(Parameters.of().with("doMobSpawning", false), setup.gameRules());
  }

  @Test
  @DisplayName("A game rule without a name is refused")
  void blankGameRuleNameIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> WorldSetup.DEFAULT.withGameRule(" ", true));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> WorldSetup.DEFAULT.withGameRule(null, 3L));
  }

  @Test
  @DisplayName("Game modes read back from their wire name and refuse an unknown one")
  void gameModesRoundTripTheirWireName() {
    for (GameMode gameMode : GameMode.values()) {
      Assertions.assertEquals(gameMode, GameMode.fromWireName(gameMode.wireName()));
    }
    Assertions.assertThrows(IllegalArgumentException.class, () -> GameMode.fromWireName("god"));
  }
}
