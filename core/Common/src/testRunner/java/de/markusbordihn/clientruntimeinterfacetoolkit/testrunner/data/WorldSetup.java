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

import java.util.Objects;
import java.util.OptionalLong;

public record WorldSetup(
    WorldType type,
    GameMode gameMode,
    Difficulty difficulty,
    OptionalLong seed,
    Parameters gameRules) {

  public static final String PARAM_TYPE = "type";
  public static final String PARAM_GAME_MODE = "gameMode";
  public static final String PARAM_DIFFICULTY = "difficulty";
  public static final String PARAM_SEED = "seed";
  public static final String PARAM_GAME_RULES = "gameRules";
  public static final WorldSetup DEFAULT =
      new WorldSetup(
          WorldType.FLAT,
          GameMode.CREATIVE,
          Difficulty.PEACEFUL,
          OptionalLong.empty(),
          Parameters.of());

  public WorldSetup {
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(gameMode, "gameMode");
    Objects.requireNonNull(difficulty, "difficulty");
    Objects.requireNonNull(seed, "seed");
    Objects.requireNonNull(gameRules, "gameRules");
  }

  public static WorldSetup creative() {
    return DEFAULT;
  }

  public static WorldSetup survival() {
    return DEFAULT.withGameMode(GameMode.SURVIVAL);
  }

  public static WorldSetup adventure() {
    return DEFAULT.withGameMode(GameMode.ADVENTURE);
  }

  public static WorldSetup spectator() {
    return DEFAULT.withGameMode(GameMode.SPECTATOR);
  }

  private static String requireRuleName(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("A game rule needs a name.");
    }

    return name;
  }

  public WorldSetup withType(WorldType type) {
    return new WorldSetup(type, this.gameMode, this.difficulty, this.seed, this.gameRules);
  }

  public WorldSetup withGameMode(GameMode gameMode) {
    return new WorldSetup(this.type, gameMode, this.difficulty, this.seed, this.gameRules);
  }

  public WorldSetup withDifficulty(Difficulty difficulty) {
    return new WorldSetup(this.type, this.gameMode, difficulty, this.seed, this.gameRules);
  }

  public WorldSetup withSeed(long seed) {
    return new WorldSetup(
        this.type, this.gameMode, this.difficulty, OptionalLong.of(seed), this.gameRules);
  }

  public WorldSetup withGameRule(String name, boolean value) {
    return this.withGameRules(this.gameRules.with(requireRuleName(name), value));
  }

  public WorldSetup withGameRule(String name, long value) {
    return this.withGameRules(this.gameRules.with(requireRuleName(name), value));
  }

  private WorldSetup withGameRules(Parameters gameRules) {
    return new WorldSetup(this.type, this.gameMode, this.difficulty, this.seed, gameRules);
  }

  public Parameters toWorldCreate() {
    Parameters worldCreate =
        Parameters.of()
            .with(PARAM_TYPE, this.type.wireName())
            .with(PARAM_GAME_MODE, this.gameMode.wireName())
            .with(PARAM_DIFFICULTY, this.difficulty.wireName());
    if (this.seed.isPresent()) {
      worldCreate = worldCreate.with(PARAM_SEED, this.seed.getAsLong());
    }
    if (!this.gameRules.isEmpty()) {
      worldCreate = worldCreate.with(PARAM_GAME_RULES, this.gameRules);
    }

    return worldCreate;
  }
}
