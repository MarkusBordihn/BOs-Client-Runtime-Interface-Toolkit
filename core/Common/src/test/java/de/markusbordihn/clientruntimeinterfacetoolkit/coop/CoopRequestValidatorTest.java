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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CoopRequestValidatorTest {

  private static final int MAX_HORIZONTAL = (int) CoopRequestValidator.MAX_HORIZONTAL_DISTANCE;
  private static final int MAX_VERTICAL = (int) CoopRequestValidator.MAX_VERTICAL_DISTANCE;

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
        structureSave("client_test:stage", 31, 95, 31, 0, 64, 0));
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
        structureSave("client_test:stage", MAX_HORIZONTAL + 1, 64, 0, MAX_HORIZONTAL + 1, 64, 0));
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
