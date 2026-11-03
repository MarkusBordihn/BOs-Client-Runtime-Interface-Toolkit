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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDataRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDifficultyRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardDisplayRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardObjectiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardScoreRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardTeamRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardDisplaySlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardObjectiveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardRenderType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardTeamAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.TeamColor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CoopRequestValidatorTest {

  private static final int MAX_HORIZONTAL = (int) CoopRequestValidator.MAX_HORIZONTAL_DISTANCE;
  private static final int MAX_VERTICAL = (int) CoopRequestValidator.MAX_VERTICAL_DISTANCE;
  private static final int MAX_SCOREBOARD_NAME = CoopRequestValidator.MAX_SCOREBOARD_NAME_LENGTH;
  private static final int MAX_SCOREBOARD_TEXT = CoopRequestValidator.MAX_SCOREBOARD_TEXT_LENGTH;
  private static final int MAX_SCORE_HOLDER = CoopRequestValidator.MAX_SCORE_HOLDER_LENGTH;

  private static CoopFillRequest fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
    return new CoopFillRequest(
        new BlockPositionSnapshot(fromX, fromY, fromZ),
        new BlockPositionSnapshot(toX, toY, toZ),
        "minecraft:stone");
  }

  private static CoopFillRequest singleBlock(String block) {
    BlockPositionSnapshot position = new BlockPositionSnapshot(0, 64, 0);
    return new CoopFillRequest(position, position, block);
  }

  private static CoopSpawnRequest spawn(float yaw, float pitch, String nbt) {
    return new CoopSpawnRequest("minecraft:sheep", 0.5d, 64.0d, 0.5d, yaw, pitch, nbt, false);
  }

  private static CoopStructureRequest structure(String structure, int x, int y, int z) {
    return new CoopStructureRequest(
        structure,
        new BlockPositionSnapshot(x, y, z),
        StructureRotation.NONE,
        StructureMirror.NONE);
  }

  private static CoopStructureSaveRequest structureSave(
      String structure, int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
    return new CoopStructureSaveRequest(
        structure,
        new BlockPositionSnapshot(fromX, fromY, fromZ),
        new BlockPositionSnapshot(toX, toY, toZ));
  }

  private static CoopScoreboardObjectiveRequest objective(
      ScoreboardObjectiveAction action, String name, String displayName) {
    return new CoopScoreboardObjectiveRequest(
        action, name, CoopScoreboardObjectiveRequest.DEFAULT_CRITERION, displayName, null);
  }

  private static CoopScoreboardTeamRequest team(
      ScoreboardTeamAction action, String name, List<String> members) {
    return new CoopScoreboardTeamRequest(
        action, name, members, null, null, null, null, null, null);
  }

  private static CoopScoreboardTeamRequest coloredTeam(ScoreboardTeamAction action, String name) {
    return new CoopScoreboardTeamRequest(
        action, name, List.of(), null, TeamColor.BLUE, null, null, null, null);
  }

  private static Stream<CoopRequest> acceptedRequests() {
    return Stream.of(
        CoopPlayerStateRequest.INSTANCE,
        CoopInventoryClearRequest.INSTANCE,
        new CoopTeleportRequest(0.0d, 0.0d, 0.0d),
        new CoopTeleportRequest(
            CoopRequestValidator.MAX_HORIZONTAL_DISTANCE,
            CoopRequestValidator.MAX_VERTICAL_DISTANCE,
            -CoopRequestValidator.MAX_HORIZONTAL_DISTANCE),
        new CoopGiveRequest("minecraft:stone", 1),
        new CoopGiveRequest("minecraft:stone", CoopGiveRequest.MAX_COUNT),
        new CoopGiveRequest("minecraft:stone", 1, 0),
        new CoopGiveRequest("minecraft:stone", 1, CoopGiveRequest.LAST_INVENTORY_SLOT),
        new CoopGiveRequest("minecraft:fishing_rod{Damage:3}", 1, CoopGiveRequest.ANY_SLOT),
        new CoopTimeRequest(0L),
        new CoopTimeRequest(23_999L),
        new CoopTimeRequest(10L * 24_000L + 6_000L),
        new CoopGameRulesRequest(Map.of("doMobSpawning", "false", "randomTickSpeed", "0")),
        new CoopGameModeRequest(GameMode.SPECTATOR),
        new CoopDifficultyRequest(Difficulty.PEACEFUL),
        new CoopDataRequest("merge block 0 64 0 {Command:\"say hi\"}"),
        new CoopDataRequest("a".repeat(CoopDataRequest.MAX_ARGUMENTS_BYTES)),
        new CoopCommandRequest("kill @e[type=minecraft:arrow]"),
        new CoopCommandRequest("a".repeat(GameCommandRequest.MAX_LENGTH)),
        fill(0, 64, 0, 0, 64, 0),
        fill(31, 95, 31, 0, 64, 0),
        fill(
            MAX_HORIZONTAL,
            MAX_VERTICAL,
            -MAX_HORIZONTAL,
            MAX_HORIZONTAL,
            MAX_VERTICAL,
            1 - MAX_HORIZONTAL),
        singleBlock("minecraft:air"),
        new CoopSpawnRequest("minecraft:zombie", 0.5d, 64.0d, -0.5d, false),
        new CoopSpawnRequest(
            "minecraft:armor_stand",
            CoopRequestValidator.MAX_HORIZONTAL_DISTANCE,
            -CoopRequestValidator.MAX_VERTICAL_DISTANCE,
            -CoopRequestValidator.MAX_HORIZONTAL_DISTANCE,
            true),
        spawn(-180.0f, -CoopRequestValidator.MAX_PITCH_DEGREES, "{Color:14b,Sheared:1b}"),
        spawn(
            540.0f,
            CoopRequestValidator.MAX_PITCH_DEGREES,
            "a".repeat(CoopProtocol.MAX_NBT_BYTES)),
        new CoopRemoveRequest(new UUID(0L, 1L)),
        structure("minecraft:igloo/top", 0, 64, 0),
        structure("minecraft:igloo/top", -MAX_HORIZONTAL, MAX_VERTICAL, MAX_HORIZONTAL),
        structureSave("client_test:stage", 0, 64, 0, 0, 64, 0),
        structureSave("client_test:stage", 31, 95, 31, 0, 64, 0),
        objective(ScoreboardObjectiveAction.ADD, "kills", null),
        objective(ScoreboardObjectiveAction.ADD, "a".repeat(MAX_SCOREBOARD_NAME), "Kills"),
        objective(ScoreboardObjectiveAction.MODIFY, "kills.total-2+", "Kills"),
        objective(ScoreboardObjectiveAction.REMOVE, "kills", null),
        new CoopScoreboardObjectiveRequest(
            ScoreboardObjectiveAction.MODIFY, "kills", "dummy", null, ScoreboardRenderType.HEARTS),
        new CoopScoreboardDisplayRequest(ScoreboardDisplaySlot.SIDEBAR, TeamColor.RED, "kills"),
        new CoopScoreboardDisplayRequest(ScoreboardDisplaySlot.LIST, null, null),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.SET, "kills", null, 3),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.ADD, "kills", "#total", -3),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.RESET, null, "Dev", 0),
        coloredTeam(ScoreboardTeamAction.ADD, "red"),
        team(ScoreboardTeamAction.ADD, "red", List.of()),
        coloredTeam(ScoreboardTeamAction.MODIFY, "red"),
        team(ScoreboardTeamAction.JOIN, "red", List.of()),
        team(ScoreboardTeamAction.JOIN, "red", List.of("Dev", "#total")),
        team(ScoreboardTeamAction.LEAVE, null, List.of()),
        team(ScoreboardTeamAction.REMOVE, "red", List.of()),
        new CoopWeatherRequest(WeatherKind.CLEAR, 1),
        new CoopWeatherRequest(WeatherKind.THUNDER, CoopWeatherRequest.MAX_DURATION_TICKS),
        new CoopEntityClearRequest("minecraft:item", 1),
        new CoopEntityClearRequest("minecraft:item", CoopEntityClearRequest.MAX_RADIUS),
        sceneReset(CoopSceneResetRequest.DEFAULT_RADIUS, List.of(), List.of()),
        sceneReset(
            CoopSceneResetRequest.MAX_RADIUS, List.of("minecraft:arrow"), List.of("keep")));
  }

  private static CoopSceneResetRequest sceneReset(
      int radius, List<String> entityTypes, List<String> keepTags) {
    return new CoopSceneResetRequest(
        radius, true, entityTypes, keepTags, true, true, true, true, true, true, false);
  }

  private static Stream<CoopRequest> refusedRequests() {
    return Stream.of(
        new CoopTeleportRequest(CoopRequestValidator.MAX_HORIZONTAL_DISTANCE + 1.0d, 0.0d, 0.0d),
        new CoopTeleportRequest(0.0d, 0.0d, -CoopRequestValidator.MAX_HORIZONTAL_DISTANCE - 1.0d),
        new CoopTeleportRequest(0.0d, CoopRequestValidator.MAX_VERTICAL_DISTANCE + 1.0d, 0.0d),
        new CoopTeleportRequest(Double.NaN, 0.0d, 0.0d),
        new CoopTeleportRequest(0.0d, Double.POSITIVE_INFINITY, 0.0d),
        new CoopTeleportRequest(0.0d, 0.0d, Double.NEGATIVE_INFINITY),
        new CoopGiveRequest("   ", 1),
        new CoopGiveRequest("minecraft:stone", 0),
        new CoopGiveRequest("minecraft:stone", CoopGiveRequest.MAX_COUNT + 1),
        new CoopGiveRequest("minecraft:stone", 1, CoopGiveRequest.ANY_SLOT - 1),
        new CoopGiveRequest("minecraft:stone", 1, CoopGiveRequest.LAST_INVENTORY_SLOT + 1),
        new CoopTimeRequest(-1L),
        new CoopTimeRequest(Long.MIN_VALUE),
        new CoopGameRulesRequest(Map.of()),
        new CoopGameRulesRequest(Map.of(" ", "true")),
        new CoopGameRulesRequest(Map.of("doMobSpawning", " ")),
        new CoopDataRequest(" "),
        new CoopDataRequest("ä".repeat(CoopDataRequest.MAX_ARGUMENTS_BYTES / 2 + 1)),
        new CoopCommandRequest(" "),
        new CoopCommandRequest("/kill @e[type=minecraft:arrow]"),
        new CoopCommandRequest(" time set day"),
        new CoopCommandRequest("say §cred"),
        new CoopCommandRequest("a".repeat(GameCommandRequest.MAX_LENGTH + 1)),
        fill(0, 64, 0, 32, 95, 31),
        fill(Integer.MIN_VALUE, 64, 0, Integer.MIN_VALUE, 64, 0),
        fill(MAX_HORIZONTAL + 1, 64, 0, MAX_HORIZONTAL + 1, 64, 0),
        fill(0, -MAX_VERTICAL - 1, 0, 0, -MAX_VERTICAL - 1, 0),
        fill(-MAX_HORIZONTAL, 64, 0, MAX_HORIZONTAL, 64, 0),
        singleBlock(" "),
        new CoopSpawnRequest(" ", 0.0d, 64.0d, 0.0d, false),
        new CoopSpawnRequest("minecraft:zombie", Double.NaN, 64.0d, 0.0d, false),
        new CoopSpawnRequest(
            "minecraft:zombie",
            0.0d,
            CoopRequestValidator.MAX_VERTICAL_DISTANCE + 1.0d,
            0.0d,
            false),
        new CoopSpawnRequest(
            "minecraft:zombie",
            0.0d,
            64.0d,
            CoopRequestValidator.MAX_HORIZONTAL_DISTANCE + 1.0d,
            false),
        spawn(Float.NaN, 0.0f, CoopSpawnRequest.NO_NBT),
        spawn(0.0f, Float.POSITIVE_INFINITY, CoopSpawnRequest.NO_NBT),
        spawn(0.0f, CoopRequestValidator.MAX_PITCH_DEGREES + 0.5f, CoopSpawnRequest.NO_NBT),
        spawn(0.0f, -CoopRequestValidator.MAX_PITCH_DEGREES - 0.5f, CoopSpawnRequest.NO_NBT),
        spawn(0.0f, 0.0f, "ä".repeat(CoopProtocol.MAX_NBT_BYTES / 2 + 1)),
        structure(" ", 0, 64, 0),
        structure("minecraft:igloo/top", MAX_HORIZONTAL + 1, 64, 0),
        structure("minecraft:igloo/top", 0, -MAX_VERTICAL - 1, 0),
        structureSave(" ", 0, 64, 0, 0, 64, 0),
        structureSave("client_test:stage", 0, 64, 0, 32, 95, 31),
        structureSave("client_test:stage", MAX_HORIZONTAL + 1, 64, 0, MAX_HORIZONTAL + 1, 64, 0),
        objective(ScoreboardObjectiveAction.ADD, "a".repeat(MAX_SCOREBOARD_NAME + 1), null),
        objective(ScoreboardObjectiveAction.ADD, "zombie kills", null),
        objective(ScoreboardObjectiveAction.ADD, "", null),
        objective(ScoreboardObjectiveAction.ADD, "kills", "a".repeat(MAX_SCOREBOARD_TEXT + 1)),
        objective(ScoreboardObjectiveAction.MODIFY, "kills", null),
        objective(ScoreboardObjectiveAction.REMOVE, "kills", "Kills"),
        new CoopScoreboardObjectiveRequest(ScoreboardObjectiveAction.ADD, "kills", " ", null, null),
        new CoopScoreboardDisplayRequest(ScoreboardDisplaySlot.LIST, TeamColor.RED, "kills"),
        new CoopScoreboardDisplayRequest(ScoreboardDisplaySlot.SIDEBAR, null, "zombie kills"),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.SET, null, "Dev", 3),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.SET, "kills", "Dev Two", 3),
        new CoopScoreboardScoreRequest(ScoreboardScoreAction.SET, "kills", " ", 3),
        new CoopScoreboardScoreRequest(
            ScoreboardScoreAction.SET, "kills", "a".repeat(MAX_SCORE_HOLDER + 1), 3),
        team(ScoreboardTeamAction.ADD, null, List.of()),
        team(ScoreboardTeamAction.LEAVE, "red", List.of()),
        team(ScoreboardTeamAction.ADD, "red", List.of("Dev")),
        team(ScoreboardTeamAction.MODIFY, "red", List.of()),
        team(
            ScoreboardTeamAction.JOIN,
            "red",
            IntStream.rangeClosed(0, CoopScoreboardTeamRequest.MAX_MEMBERS)
                .mapToObj(index -> "Player" + index)
                .toList()),
        coloredTeam(ScoreboardTeamAction.JOIN, "red"),
        coloredTeam(ScoreboardTeamAction.REMOVE, "red"),
        new CoopWeatherRequest(WeatherKind.RAIN, 0),
        new CoopWeatherRequest(WeatherKind.RAIN, CoopWeatherRequest.MAX_DURATION_TICKS + 1),
        new CoopEntityClearRequest(" ", CoopEntityClearRequest.DEFAULT_RADIUS),
        new CoopEntityClearRequest("minecraft:item", 0),
        new CoopEntityClearRequest("minecraft:item", CoopEntityClearRequest.MAX_RADIUS + 1),
        sceneReset(0, List.of(), List.of()),
        sceneReset(CoopSceneResetRequest.MAX_RADIUS + 1, List.of(), List.of()),
        sceneReset(CoopSceneResetRequest.DEFAULT_RADIUS, List.of(" "), List.of()),
        sceneReset(CoopSceneResetRequest.DEFAULT_RADIUS, List.of(), List.of("")),
        sceneReset(
            CoopSceneResetRequest.DEFAULT_RADIUS,
            Collections.nCopies(CoopSceneResetRequest.MAX_ENTRIES + 1, "minecraft:arrow"),
            List.of()));
  }

  @ParameterizedTest
  @MethodSource("acceptedRequests")
  @DisplayName("A request within its bounds is accepted")
  void requestWithinItsBoundsIsAccepted(CoopRequest request) {
    Assertions.assertNull(CoopRequestValidator.refusalFor(request));
  }

  @ParameterizedTest
  @MethodSource("refusedRequests")
  @DisplayName("A request outside its bounds is refused")
  void requestOutsideItsBoundsIsRefused(CoopRequest request) {
    Assertions.assertNotNull(CoopRequestValidator.refusalFor(request));
  }

  @Test
  @DisplayName("A refusal names the field to correct and never the value that was sent")
  void refusalNamesTheField() {
    String refusal = CoopRequestValidator.refusalFor(new CoopGiveRequest("minecraft:stone", 99));

    Assertions.assertTrue(refusal.contains("count"));
    Assertions.assertFalse(refusal.contains("99"));
  }
}
