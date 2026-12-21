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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlCommandRunResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlEntityClearResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlEntityRemoveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlEntitySpawnResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlHotbarSelectResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlInventoryClearResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlInventoryGiveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerGameModeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerMoveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerTeleportResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlPlayerWalkResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlReleaseAllResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlScoreboardDisplayResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlScoreboardObjectiveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlScoreboardScoreResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlScoreboardTeamResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldDataResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldDifficultyResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldFillResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldGameRulesResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldResetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldStructurePlaceResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldStructureSaveResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldTimeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ControlWorldWeatherResult;

public final class ControlApi {

  public static final String COMMAND_COMMAND_RUN = "control.command.run";
  public static final String COMMAND_ENTITY_CLEAR = "control.entity.clear";
  public static final String COMMAND_ENTITY_REMOVE = "control.entity.remove";
  public static final String COMMAND_ENTITY_SPAWN = "control.entity.spawn";
  public static final String COMMAND_HOTBAR_SELECT = "control.hotbar.select";
  public static final String COMMAND_INVENTORY_CLEAR = "control.inventory.clear";
  public static final String COMMAND_INVENTORY_GIVE = "control.inventory.give";
  public static final String COMMAND_PLAYER_GAME_MODE = "control.player.gameMode";
  public static final String COMMAND_PLAYER_MOVE = "control.player.move";
  public static final String COMMAND_PLAYER_TELEPORT = "control.player.teleport";
  public static final String COMMAND_PLAYER_WALK = "control.player.walk";
  public static final String COMMAND_RELEASE_ALL = "control.releaseAll";
  public static final String COMMAND_SCOREBOARD_DISPLAY = "control.scoreboard.display";
  public static final String COMMAND_SCOREBOARD_OBJECTIVE = "control.scoreboard.objective";
  public static final String COMMAND_SCOREBOARD_SCORE = "control.scoreboard.score";
  public static final String COMMAND_SCOREBOARD_TEAM = "control.scoreboard.team";
  public static final String COMMAND_WORLD_DATA = "control.world.data";
  public static final String COMMAND_WORLD_DIFFICULTY = "control.world.difficulty";
  public static final String COMMAND_WORLD_FILL = "control.world.fill";
  public static final String COMMAND_WORLD_GAME_RULES = "control.world.gameRules";
  public static final String COMMAND_WORLD_RESET = "control.world.reset";
  public static final String COMMAND_WORLD_STRUCTURE_PLACE = "control.world.structure.place";
  public static final String COMMAND_WORLD_STRUCTURE_SAVE = "control.world.structure.save";
  public static final String COMMAND_WORLD_TIME = "control.world.time";
  public static final String COMMAND_WORLD_WEATHER = "control.world.weather";

  private final GameClient client;

  ControlApi(GameClient client) {
    this.client = client;
  }

  public ControlCommandRunResult commandRun(Parameters parameters) {
    return ControlCommandRunResult.from(this.client.run(COMMAND_COMMAND_RUN, parameters));
  }

  public ControlEntityClearResult entityClear(Parameters parameters) {
    return ControlEntityClearResult.from(this.client.run(COMMAND_ENTITY_CLEAR, parameters));
  }

  public ControlEntityRemoveResult entityRemove(Parameters parameters) {
    return ControlEntityRemoveResult.from(this.client.run(COMMAND_ENTITY_REMOVE, parameters));
  }

  public ControlEntitySpawnResult entitySpawn(Parameters parameters) {
    return ControlEntitySpawnResult.from(this.client.run(COMMAND_ENTITY_SPAWN, parameters));
  }

  public ControlHotbarSelectResult hotbarSelect(Parameters parameters) {
    return ControlHotbarSelectResult.from(this.client.run(COMMAND_HOTBAR_SELECT, parameters));
  }

  public ControlInventoryClearResult inventoryClear(Parameters parameters) {
    return ControlInventoryClearResult.from(this.client.run(COMMAND_INVENTORY_CLEAR, parameters));
  }

  public ControlInventoryClearResult inventoryClear() {
    return this.inventoryClear(Parameters.of());
  }

  public ControlInventoryGiveResult inventoryGive(Parameters parameters) {
    return ControlInventoryGiveResult.from(this.client.run(COMMAND_INVENTORY_GIVE, parameters));
  }

  public ControlPlayerGameModeResult playerGameMode(Parameters parameters) {
    return ControlPlayerGameModeResult.from(this.client.run(COMMAND_PLAYER_GAME_MODE, parameters));
  }

  public ControlPlayerMoveResult playerMove(Parameters parameters) {
    return ControlPlayerMoveResult.from(this.client.run(COMMAND_PLAYER_MOVE, parameters));
  }

  public ControlPlayerMoveResult playerMove() {
    return this.playerMove(Parameters.of());
  }

  public ControlPlayerTeleportResult playerTeleport(Parameters parameters) {
    return ControlPlayerTeleportResult.from(this.client.run(COMMAND_PLAYER_TELEPORT, parameters));
  }

  public ControlPlayerWalkResult playerWalk(Parameters parameters) {
    return ControlPlayerWalkResult.from(this.client.run(COMMAND_PLAYER_WALK, parameters));
  }

  public ControlReleaseAllResult releaseAll(Parameters parameters) {
    return ControlReleaseAllResult.from(this.client.run(COMMAND_RELEASE_ALL, parameters));
  }

  public ControlReleaseAllResult releaseAll() {
    return this.releaseAll(Parameters.of());
  }

  public ControlScoreboardDisplayResult scoreboardDisplay(Parameters parameters) {
    return ControlScoreboardDisplayResult.from(this.client.run(COMMAND_SCOREBOARD_DISPLAY, parameters));
  }

  public ControlScoreboardDisplayResult scoreboardDisplay() {
    return this.scoreboardDisplay(Parameters.of());
  }

  public ControlScoreboardObjectiveResult scoreboardObjective(Parameters parameters) {
    return ControlScoreboardObjectiveResult.from(this.client.run(COMMAND_SCOREBOARD_OBJECTIVE, parameters));
  }

  public ControlScoreboardScoreResult scoreboardScore(Parameters parameters) {
    return ControlScoreboardScoreResult.from(this.client.run(COMMAND_SCOREBOARD_SCORE, parameters));
  }

  public ControlScoreboardTeamResult scoreboardTeam(Parameters parameters) {
    return ControlScoreboardTeamResult.from(this.client.run(COMMAND_SCOREBOARD_TEAM, parameters));
  }

  public ControlWorldDataResult worldData(Parameters parameters) {
    return ControlWorldDataResult.from(this.client.run(COMMAND_WORLD_DATA, parameters));
  }

  public ControlWorldDifficultyResult worldDifficulty(Parameters parameters) {
    return ControlWorldDifficultyResult.from(this.client.run(COMMAND_WORLD_DIFFICULTY, parameters));
  }

  public ControlWorldFillResult worldFill(Parameters parameters) {
    return ControlWorldFillResult.from(this.client.run(COMMAND_WORLD_FILL, parameters));
  }

  public ControlWorldGameRulesResult worldGameRules(Parameters parameters) {
    return ControlWorldGameRulesResult.from(this.client.run(COMMAND_WORLD_GAME_RULES, parameters));
  }

  public ControlWorldResetResult worldReset(Parameters parameters) {
    return ControlWorldResetResult.from(this.client.run(COMMAND_WORLD_RESET, parameters));
  }

  public ControlWorldResetResult worldReset() {
    return this.worldReset(Parameters.of());
  }

  public ControlWorldStructurePlaceResult worldStructurePlace(Parameters parameters) {
    return ControlWorldStructurePlaceResult.from(this.client.run(COMMAND_WORLD_STRUCTURE_PLACE, parameters));
  }

  public ControlWorldStructureSaveResult worldStructureSave(Parameters parameters) {
    return ControlWorldStructureSaveResult.from(this.client.run(COMMAND_WORLD_STRUCTURE_SAVE, parameters));
  }

  public ControlWorldTimeResult worldTime(Parameters parameters) {
    return ControlWorldTimeResult.from(this.client.run(COMMAND_WORLD_TIME, parameters));
  }

  public ControlWorldWeatherResult worldWeather(Parameters parameters) {
    return ControlWorldWeatherResult.from(this.client.run(COMMAND_WORLD_WEATHER, parameters));
  }
}
