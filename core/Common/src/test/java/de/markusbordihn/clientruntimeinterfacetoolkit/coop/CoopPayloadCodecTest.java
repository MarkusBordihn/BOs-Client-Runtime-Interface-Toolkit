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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class CoopPayloadCodecTest {

  private static final ServerPlayerSnapshot SNAPSHOT =
      new ServerPlayerSnapshot(
          "minecraft:overworld",
          1.5d,
          64.0d,
          -2.5d,
          90.0f,
          -12.5f,
          true,
          18.5f,
          17,
          3,
          "survival",
          4242L);

  private static final UUID ENTITY = UUID.fromString("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0");

  private static Stream<CoopMessage> messages() {
    return Stream.of(
        new CoopHello(CoopProtocol.VERSION),
        CoopGrant.NOTHING,
        new CoopGrant(CoopProtocol.VERSION, List.of("coop.control", "world.setup"), "secret"),
        new CoopRevocation("secret", "The server is stopping."),
        new CoopRequestEnvelope("secret", 7, new CoopTeleportRequest(1.5d, 64.0d, -2.5d)),
        new CoopRequestEnvelope("secret", 8, new CoopGiveRequest("minecraft:stone", 64)),
        new CoopRequestEnvelope(
            "secret", 8, new CoopGiveRequest("minecraft:fishing_rod{Damage:3}", 1, 40)),
        new CoopRequestEnvelope("secret", 9, new CoopTimeRequest(6000L)),
        new CoopRequestEnvelope("secret", 10, CoopPlayerStateRequest.INSTANCE),
        new CoopRequestEnvelope("secret", 10, CoopInventoryClearRequest.INSTANCE),
        new CoopRequestEnvelope(
            "secret",
            11,
            new CoopFillRequest(
                new BlockPositionSnapshot(-3, -64, 5),
                new BlockPositionSnapshot(4, 70, -2),
                "minecraft:oak_stairs[facing=east]")),
        new CoopRequestEnvelope(
            "secret", 12, new CoopSpawnRequest("minecraft:zombie", 1.5d, 64.0d, -2.5d, true)),
        new CoopRequestEnvelope(
            "secret",
            12,
            new CoopSpawnRequest(
                "minecraft:sheep",
                0.5d,
                64.0d,
                0.5d,
                90.0f,
                -12.5f,
                "{Color:14b,Sheared:1b}",
                false)),
        new CoopRequestEnvelope(
            "secret",
            12,
            new CoopSpawnRequest(
                "minecraft:sheep",
                0.5d,
                64.0d,
                0.5d,
                0.0f,
                0.0f,
                "a".repeat(CoopProtocol.MAX_NBT_BYTES),
                false)),
        new CoopRequestEnvelope("secret", 13, new CoopRemoveRequest(ENTITY)),
        new CoopRequestEnvelope(
            "secret",
            14,
            new CoopStructureRequest(
                "minecraft:igloo/top",
                new BlockPositionSnapshot(-3, -64, 5),
                StructureRotation.CLOCKWISE_90,
                StructureMirror.FRONT_BACK)),
        new CoopRequestEnvelope(
            "secret",
            15,
            new CoopStructureSaveRequest(
                "client_test:stage",
                new BlockPositionSnapshot(4, 70, -2),
                new BlockPositionSnapshot(-3, -64, 5))),
        new CoopRequestEnvelope(
            "secret",
            16,
            new CoopGameRulesRequest(Map.of("doMobSpawning", "false", "randomTickSpeed", "0"))),
        new CoopRequestEnvelope("secret", 17, new CoopGameModeRequest(GameMode.SPECTATOR)),
        new CoopRequestEnvelope("secret", 18, new CoopTimeRequest(10L * 24_000L + 6_000L)),
        new CoopResponseEnvelope(
            16,
            new CoopGameRulesAcknowledgement(
                4242L, Map.of("doMobSpawning", "true", "randomTickSpeed", "3"))),
        new CoopResponseEnvelope(18, new CoopTimeAcknowledgement(4242L, 3L * 24_000L + 18_000L)),
        new CoopResponseEnvelope(7, new CoopAcknowledgement(4242L)),
        new CoopResponseEnvelope(12, new CoopEntityAcknowledgement(4242L, ENTITY)),
        new CoopResponseEnvelope(
            14,
            new CoopStructureAcknowledgement(
                4242L,
                new BlockPositionSnapshot(-3, -64, 5),
                new BlockPositionSnapshot(3, -60, 11))),
        new CoopResponseEnvelope(8, new CoopRefusal("POLICY_DENIED", "Not granted.")),
        new CoopResponseEnvelope(9, SNAPSHOT));
  }

  @ParameterizedTest
  @MethodSource("messages")
  @DisplayName("Every message survives a round trip through the wire codec")
  void everyMessageSurvivesARoundTrip(CoopMessage message) throws CoopProtocolException {
    Assertions.assertEquals(message, CoopPayloadCodec.decode(CoopPayloadCodec.encode(message)));
  }

  @Test
  @DisplayName("An unknown message type is refused")
  void unknownMessageTypeIsRefused() {
    Assertions.assertThrows(
        CoopProtocolException.class, () -> CoopPayloadCodec.decode(new byte[] {(byte) 0xFF}));
  }

  @Test
  @DisplayName("A truncated message is refused")
  void truncatedMessageIsRefused() {
    byte[] payload = CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION));

    Assertions.assertThrows(
        CoopProtocolException.class,
        () -> CoopPayloadCodec.decode(Arrays.copyOf(payload, payload.length - 1)));
  }

  @Test
  @DisplayName("Trailing bytes after a message are refused")
  void trailingBytesAreRefused() {
    byte[] payload = CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION));

    Assertions.assertThrows(
        CoopProtocolException.class,
        () -> CoopPayloadCodec.decode(Arrays.copyOf(payload, payload.length + 1)));
  }

  @Test
  @DisplayName("A payload beyond the limit is refused before it is read")
  void oversizedPayloadIsRefused() {
    Assertions.assertThrows(
        CoopProtocolException.class,
        () -> CoopPayloadCodec.decode(new byte[CoopProtocol.MAX_PAYLOAD_BYTES + 1]));
  }

  @Test
  @DisplayName("Text beyond the limit is refused before it is written")
  void oversizedTextIsRefused() {
    String tooLong = "a".repeat(CoopProtocol.MAX_STRING_BYTES + 1);

    Assertions.assertThrows(
        IllegalStateException.class,
        () -> CoopPayloadCodec.encode(new CoopRevocation("secret", tooLong)));
  }

  @Test
  @DisplayName("Entity NBT beyond its limit is refused before it is written")
  void oversizedEntityNbtIsRefused() {
    String tooLong = "a".repeat(CoopProtocol.MAX_NBT_BYTES + 1);

    Assertions.assertThrows(
        IllegalStateException.class,
        () ->
            CoopPayloadCodec.encode(
                new CoopRequestEnvelope(
                    "secret",
                    12,
                    new CoopSpawnRequest(
                        "minecraft:sheep", 0.5d, 64.0d, 0.5d, 0.0f, 0.0f, tooLong, false))));
  }

  @Test
  @DisplayName("Game rules at every limit still fit into one payload")
  void gameRulesAtEveryLimitFitIntoOnePayload() throws CoopProtocolException {
    CoopRequestEnvelope envelope =
        new CoopRequestEnvelope(
            "secret", 16, new CoopGameRulesRequest(gameRules(CoopGameRulesRequest.MAX_GAME_RULES)));

    Assertions.assertEquals(
        envelope, CoopPayloadCodec.decode(CoopPayloadCodec.encode(envelope)));
  }

  @Test
  @DisplayName("More game rules than the limit are refused before they are written")
  void oversizedGameRuleMapIsRefused() {
    Map<String, String> tooMany = gameRules(CoopGameRulesRequest.MAX_GAME_RULES + 1);

    Assertions.assertThrows(
        IllegalStateException.class,
        () ->
            CoopPayloadCodec.encode(
                new CoopRequestEnvelope("secret", 16, new CoopGameRulesRequest(tooMany))));
  }

  private static Map<String, String> gameRules(int count) {
    Map<String, String> gameRules = new HashMap<>();
    for (int i = 0; i < count; i++) {
      String index = String.valueOf(i);
      gameRules.put(
          index + "r".repeat(CoopGameRulesRequest.MAX_NAME_BYTES - index.length()),
          "1".repeat(CoopGameRulesRequest.MAX_VALUE_BYTES));
    }
    return gameRules;
  }

  @Test
  @DisplayName("More capabilities than the limit are refused before they are written")
  void oversizedCapabilityListIsRefused() {
    List<String> tooMany =
        IntStream.rangeClosed(0, CoopProtocol.MAX_CAPABILITIES)
            .mapToObj(index -> "coop.capability." + index)
            .collect(Collectors.toList());

    Assertions.assertThrows(
        IllegalStateException.class,
        () -> CoopPayloadCodec.encode(new CoopGrant(CoopProtocol.VERSION, tooMany, "secret")));
  }
}
