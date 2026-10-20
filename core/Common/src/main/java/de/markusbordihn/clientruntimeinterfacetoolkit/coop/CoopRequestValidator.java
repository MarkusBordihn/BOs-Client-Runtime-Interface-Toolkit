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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class CoopRequestValidator {

  public static final double MAX_HORIZONTAL_DISTANCE = 3.0E7d;
  public static final double MAX_VERTICAL_DISTANCE = 1.0E4d;
  public static final float MAX_PITCH_DEGREES = 90.0f;

  private CoopRequestValidator() {}

  public static String refusalFor(CoopRequest request) {
    return switch (request.type()) {
      case TELEPORT -> {
        CoopTeleportRequest teleport = (CoopTeleportRequest) request;
        yield positionRefusal("x, y and z", teleport.x(), teleport.y(), teleport.z());
      }
      case GIVE -> giveRefusal((CoopGiveRequest) request);
      case TIME -> timeRefusal((CoopTimeRequest) request);
      case PLAYER_STATE, REMOVE, INVENTORY_CLEAR, GAME_MODE -> null;
      case GAME_RULES -> gameRulesRefusal((CoopGameRulesRequest) request);
      case FILL -> fillRefusal((CoopFillRequest) request);
      case SPAWN -> spawnRefusal((CoopSpawnRequest) request);
      case STRUCTURE -> structureRefusal((CoopStructureRequest) request);
      case STRUCTURE_SAVE -> structureSaveRefusal((CoopStructureSaveRequest) request);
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

  private static double span(int from, int to) {
    return Math.abs((double) to - from) + 1;
  }
}
