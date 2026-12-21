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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardTeamAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class CoopRequestValidator {

  public static final double MAX_HORIZONTAL_DISTANCE = 3.0E7d;
  public static final double MAX_VERTICAL_DISTANCE = 1.0E4d;
  public static final float MAX_PITCH_DEGREES = 90.0f;
  public static final int MAX_SCOREBOARD_NAME_LENGTH = 64;
  public static final int MAX_SCORE_HOLDER_LENGTH = 40;
  public static final int MAX_SCOREBOARD_TEXT_LENGTH = 64;

  // Vanilla 1.20.1 reads objective and team names as unquoted strings, so a name outside this
  // set could not be addressed by the slash commands any more.
  private static final Pattern SCOREBOARD_NAME = Pattern.compile("[0-9A-Za-z_\\-.+]+");
  private static final Pattern WHITESPACE = Pattern.compile("\\s");

  private CoopRequestValidator() {}

  public static String refusalFor(CoopRequest request) {
    return switch (request.type()) {
      case TELEPORT -> {
        CoopTeleportRequest teleport = (CoopTeleportRequest) request;
        yield positionRefusal("x, y and z", teleport.x(), teleport.y(), teleport.z());
      }
      case GIVE -> giveRefusal((CoopGiveRequest) request);
      case TIME -> timeRefusal((CoopTimeRequest) request);
      case PLAYER_STATE, REMOVE, INVENTORY_CLEAR, GAME_MODE, DIFFICULTY, BLOCK_BREAK_CHECK -> null;
      case DATA -> dataRefusal((CoopDataRequest) request);
      case GAME_RULES -> gameRulesRefusal((CoopGameRulesRequest) request);
      case FILL -> fillRefusal((CoopFillRequest) request);
      case SPAWN -> spawnRefusal((CoopSpawnRequest) request);
      case STRUCTURE -> structureRefusal((CoopStructureRequest) request);
      case STRUCTURE_SAVE -> structureSaveRefusal((CoopStructureSaveRequest) request);
      case SCOREBOARD_OBJECTIVE ->
          scoreboardObjectiveRefusal((CoopScoreboardObjectiveRequest) request);
      case SCOREBOARD_DISPLAY -> scoreboardDisplayRefusal((CoopScoreboardDisplayRequest) request);
      case SCOREBOARD_SCORE -> scoreboardScoreRefusal((CoopScoreboardScoreRequest) request);
      case SCOREBOARD_TEAM -> scoreboardTeamRefusal((CoopScoreboardTeamRequest) request);
      case WEATHER -> weatherRefusal((CoopWeatherRequest) request);
      case ENTITY_CLEAR -> entityClearRefusal((CoopEntityClearRequest) request);
      case SCENE_RESET -> sceneResetRefusal((CoopSceneResetRequest) request);
      case COMMAND -> commandRefusal((CoopCommandRequest) request);
    };
  }

  private static String positionRefusal(String subject, double x, double y, double z) {
    if (withinHorizontal(x) && withinVertical(y) && withinHorizontal(z)) {
      return null;
    }

    return subject
        + " must stay within "
        + MAX_HORIZONTAL_DISTANCE
        + " blocks horizontally and "
        + MAX_VERTICAL_DISTANCE
        + " blocks vertically of the origin.";
  }

  private static String positionRefusal(String subject, BlockPositionSnapshot position) {
    return positionRefusal(subject, position.x(), position.y(), position.z());
  }

  private static boolean withinHorizontal(double coordinate) {
    return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_HORIZONTAL_DISTANCE;
  }

  private static boolean withinVertical(double coordinate) {
    return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_VERTICAL_DISTANCE;
  }

  private static String giveRefusal(CoopGiveRequest give) {
    if (give.itemId().isBlank()) {
      return "itemId must not be blank.";
    }

    if (give.count() < 1 || give.count() > CoopGiveRequest.MAX_COUNT) {
      return "count must be between 1 and " + CoopGiveRequest.MAX_COUNT + ".";
    }

    if (give.slot() != CoopGiveRequest.ANY_SLOT
        && (give.slot() < 0 || give.slot() > CoopGiveRequest.LAST_INVENTORY_SLOT)) {
      return "slot must be between 0 and " + CoopGiveRequest.LAST_INVENTORY_SLOT + ".";
    }

    return null;
  }

  private static String timeRefusal(CoopTimeRequest time) {
    if (time.dayTime() < 0) {
      return "dayTime must not be negative.";
    }

    return null;
  }

  private static String gameRulesRefusal(CoopGameRulesRequest request) {
    if (request.gameRules().isEmpty()) {
      return "gameRules must name at least one rule.";
    }

    for (Map.Entry<String, String> gameRule : request.gameRules().entrySet()) {
      if (gameRule.getKey().isBlank() || gameRule.getValue().isBlank()) {
        return "gameRules must not hold a blank name or value.";
      }
    }

    return null;
  }

  private static String dataRefusal(CoopDataRequest data) {
    if (data.arguments().isBlank()) {
      return "arguments must not be blank.";
    }

    if (data.arguments().getBytes(StandardCharsets.UTF_8).length
        > CoopDataRequest.MAX_ARGUMENTS_BYTES) {
      return "arguments must be at most " + CoopDataRequest.MAX_ARGUMENTS_BYTES + " bytes.";
    }

    return null;
  }

  private static String commandRefusal(CoopCommandRequest request) {
    try {
      GameCommandRequest normalized =
          GameCommandRequest.of(request.command(), CoopCommandRequest.MAX_COMMAND_LENGTH);
      if (!normalized.command().equals(request.command())) {
        return "command must not carry a leading slash or surrounding whitespace.";
      }

      return null;
    } catch (IllegalArgumentException e) {
      return e.getMessage();
    }
  }

  private static String fillRefusal(CoopFillRequest fill) {
    if (fill.block().isBlank()) {
      return "block must not be blank.";
    }

    return areaRefusal(fill.from(), fill.to());
  }

  private static String areaRefusal(BlockPositionSnapshot from, BlockPositionSnapshot to) {
    String fromRefusal = positionRefusal("from", from);
    if (fromRefusal != null) {
      return fromRefusal;
    }

    double blockCount = span(from.x(), to.x()) * span(from.y(), to.y()) * span(from.z(), to.z());
    if (blockCount > CoopProtocol.MAX_BLOCKS_PER_REQUEST) {
      return "The area must hold at most " + CoopProtocol.MAX_BLOCKS_PER_REQUEST + " blocks.";
    }

    return positionRefusal("to", to);
  }

  private static String spawnRefusal(CoopSpawnRequest spawn) {
    if (spawn.entityType().isBlank()) {
      return "type must not be blank.";
    }

    if (!Float.isFinite(spawn.yaw())
        || !Float.isFinite(spawn.pitch())
        || Math.abs(spawn.pitch()) > MAX_PITCH_DEGREES) {
      return "yaw must be finite and pitch within -90 and 90 degrees.";
    }

    if (spawn.nbt().getBytes(StandardCharsets.UTF_8).length > CoopProtocol.MAX_NBT_BYTES) {
      return "nbt must be at most " + CoopProtocol.MAX_NBT_BYTES + " bytes.";
    }

    return positionRefusal("x, y and z", spawn.x(), spawn.y(), spawn.z());
  }

  private static String structureRefusal(CoopStructureRequest structure) {
    if (structure.structure().isBlank()) {
      return "structure must not be blank.";
    }

    return positionRefusal("position", structure.position());
  }

  private static String structureSaveRefusal(CoopStructureSaveRequest structure) {
    if (structure.structure().isBlank()) {
      return "structure must not be blank.";
    }

    return areaRefusal(structure.from(), structure.to());
  }

  private static String scoreboardObjectiveRefusal(CoopScoreboardObjectiveRequest objective) {
    String nameRefusal = scoreboardNameRefusal("name", objective.name());
    if (nameRefusal != null) {
      return nameRefusal;
    }

    if (objective.criterion().isBlank()) {
      return "criterion must not be blank.";
    }

    String displayNameRefusal = textRefusal("displayName", objective.displayName());
    if (displayNameRefusal != null) {
      return displayNameRefusal;
    }

    boolean setsOptions = objective.displayName() != null || objective.renderType() != null;
    if (objective.action() == ScoreboardObjectiveAction.MODIFY && !setsOptions) {
      return "modify needs displayName or renderType.";
    }

    if (objective.action() == ScoreboardObjectiveAction.REMOVE && setsOptions) {
      return "remove takes no displayName or renderType.";
    }

    return null;
  }

  private static String scoreboardDisplayRefusal(CoopScoreboardDisplayRequest display) {
    if (display.teamColor() != null && display.slot() != ScoreboardDisplaySlot.SIDEBAR) {
      return "teamColor is only valid for the sidebar slot.";
    }

    if (display.objective() == null) {
      return null;
    }

    return scoreboardNameRefusal("objective", display.objective());
  }

  private static String scoreboardScoreRefusal(CoopScoreboardScoreRequest score) {
    if (score.objective() == null && score.action() != ScoreboardScoreAction.RESET) {
      return "objective is required unless the action is reset.";
    }

    if (score.objective() != null) {
      String objectiveRefusal = scoreboardNameRefusal("objective", score.objective());
      if (objectiveRefusal != null) {
        return objectiveRefusal;
      }
    }

    if (score.target() == null) {
      return null;
    }

    return scoreHolderRefusal("target", score.target());
  }

  private static String scoreboardTeamRefusal(CoopScoreboardTeamRequest team) {
    String nameRefusal = teamNameRefusal(team);
    if (nameRefusal != null) {
      return nameRefusal;
    }

    String membersRefusal = membersRefusal(team);
    if (membersRefusal != null) {
      return membersRefusal;
    }

    String textRefusal =
        firstRefusal(
            textRefusal("displayName", team.displayName()),
            textRefusal("prefix", team.prefix()),
            textRefusal("suffix", team.suffix()));
    if (textRefusal != null) {
      return textRefusal;
    }

    return switch (team.action()) {
      case ADD -> null;
      case MODIFY -> team.setsOptions() ? null : "modify needs at least one team option.";
      case REMOVE, JOIN, LEAVE ->
          team.setsOptions()
              ? team.action().wireName() + " takes no team options, use add or modify."
              : null;
    };
  }

  private static String teamNameRefusal(CoopScoreboardTeamRequest team) {
    if (team.action() == ScoreboardTeamAction.LEAVE) {
      return team.name() == null ? null : "leave takes no name, it leaves the current team.";
    }

    if (team.name() == null) {
      return "name is required unless the action is leave.";
    }

    return scoreboardNameRefusal("name", team.name());
  }

  private static String membersRefusal(CoopScoreboardTeamRequest team) {
    boolean takesMembers =
        team.action() == ScoreboardTeamAction.JOIN || team.action() == ScoreboardTeamAction.LEAVE;
    if (!takesMembers && !team.members().isEmpty()) {
      return "members are only valid for join and leave.";
    }

    if (team.members().size() > CoopScoreboardTeamRequest.MAX_MEMBERS) {
      return "members must name at most " + CoopScoreboardTeamRequest.MAX_MEMBERS + " entries.";
    }

    for (String member : team.members()) {
      String memberRefusal = scoreHolderRefusal("members", member);
      if (memberRefusal != null) {
        return memberRefusal;
      }
    }

    return null;
  }

  private static String scoreboardNameRefusal(String field, String name) {
    if (name.length() > MAX_SCOREBOARD_NAME_LENGTH) {
      return field + " must be at most " + MAX_SCOREBOARD_NAME_LENGTH + " characters.";
    }

    if (!SCOREBOARD_NAME.matcher(name).matches()) {
      return field + " may only hold letters, digits and _ - . +";
    }

    return null;
  }

  private static String scoreHolderRefusal(String field, String holder) {
    if (holder.isBlank() || holder.length() > MAX_SCORE_HOLDER_LENGTH) {
      return field + " must hold names of 1 to " + MAX_SCORE_HOLDER_LENGTH + " characters.";
    }

    if (WHITESPACE.matcher(holder).find()) {
      return field + " must not contain whitespace.";
    }

    return null;
  }

  private static String textRefusal(String field, String text) {
    if (text != null && text.length() > MAX_SCOREBOARD_TEXT_LENGTH) {
      return field + " must be at most " + MAX_SCOREBOARD_TEXT_LENGTH + " characters.";
    }

    return null;
  }

  private static String firstRefusal(String... refusals) {
    for (String refusal : refusals) {
      if (refusal != null) {
        return refusal;
      }
    }

    return null;
  }

  private static String weatherRefusal(CoopWeatherRequest weather) {
    if (weather.durationTicks() < 1
        || weather.durationTicks() > CoopWeatherRequest.MAX_DURATION_TICKS) {
      return "durationTicks must be between 1 and " + CoopWeatherRequest.MAX_DURATION_TICKS + ".";
    }

    return null;
  }

  private static String entityClearRefusal(CoopEntityClearRequest clear) {
    if (clear.entityType().isBlank()) {
      return "type must not be blank.";
    }

    if (clear.radius() < 1 || clear.radius() > CoopEntityClearRequest.MAX_RADIUS) {
      return "radius must be between 1 and " + CoopEntityClearRequest.MAX_RADIUS + ".";
    }

    return null;
  }

  private static String sceneResetRefusal(CoopSceneResetRequest reset) {
    if (reset.radius() < 1 || reset.radius() > CoopSceneResetRequest.MAX_RADIUS) {
      return "radius must be between 1 and " + CoopSceneResetRequest.MAX_RADIUS + ".";
    }

    return firstRefusal(
        entriesRefusal("entityTypes", reset.entityTypes()),
        entriesRefusal("keepTags", reset.keepTags()));
  }

  private static String entriesRefusal(String field, List<String> entries) {
    if (entries.size() > CoopSceneResetRequest.MAX_ENTRIES) {
      return field + " must hold at most " + CoopSceneResetRequest.MAX_ENTRIES + " entries.";
    }

    if (entries.stream().anyMatch(String::isBlank)) {
      return field + " must not hold a blank entry.";
    }

    return null;
  }

  private static double span(int from, int to) {
    return Math.abs((double) to - from) + 1;
  }
}
