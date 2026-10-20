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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoopCommandHandlersTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;
  private static final String GRANT_ID = "grant-1";
  private static final long GAME_TICK = 4_321L;
  private static final CoopAcknowledgement ACKNOWLEDGEMENT = new CoopAcknowledgement(GAME_TICK);
  private static final UUID ENTITY = UUID.fromString("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0");

  private final CapabilityRegistry registry = new CapabilityRegistry();
  private final List<CoopMessage> sent = new ArrayList<>();

  private CoopClientSession session;
  private CoopCommandService coopCommandService;

  @BeforeEach
  void setUp() {
    for (ToolkitCapability capability : ToolkitCapability.values()) {
      this.registry.register(capability.capability());
    }
    this.session = new CoopClientSession(this.registry, true);
    this.coopCommandService = new CoopCommandService(this.session);
  }

  private void connectAndGrant() {
    this.session.connected(this::record);
    this.session.receive(
        CoopPayloadCodec.encode(
            new CoopGrant(
                CoopProtocol.VERSION,
                List.of(
                    ToolkitCapability.WORLD_SETUP.capability().id(),
                    ToolkitCapability.STATE_SERVER_PLAYER.capability().id()),
                GRANT_ID)));
    this.sent.clear();
  }

  private void record(byte[] payload) {
    try {
      this.sent.add(CoopPayloadCodec.decode(payload));
    } catch (CoopProtocolException e) {
      throw new AssertionError("The client sent an unreadable payload.", e);
    }
  }

  private CoopRequestEnvelope sentEnvelope() {
    Assertions.assertEquals(1, this.sent.size(), this.sent.toString());
    return Assertions.assertInstanceOf(CoopRequestEnvelope.class, this.sent.get(0));
  }

  private CoopRequest sentRequest() {
    return this.sentEnvelope().request();
  }

  private CommandResult answered(CommandResult pending, CoopResponse response) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, pending);
    this.session.receive(
        CoopPayloadCodec.encode(
            new CoopResponseEnvelope(this.sentEnvelope().requestId(), response)));

    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  private CommandResult time(JsonObject params) {
    return CommandFixtures.handled(new CoopTimeCommandHandler(this.coopCommandService), params);
  }

  private CommandResult teleport(JsonObject params) {
    return CommandFixtures.handled(new CoopTeleportCommandHandler(this.coopCommandService), params);
  }

  private CommandResult give(JsonObject params) {
    return CommandFixtures.handled(new CoopGiveCommandHandler(this.coopCommandService), params);
  }

  private CommandResult fill(JsonObject params) {
    return CommandFixtures.handled(new CoopFillCommandHandler(this.coopCommandService), params);
  }

  private CommandResult spawn(JsonObject params) {
    return CommandFixtures.handled(new CoopSpawnCommandHandler(this.coopCommandService), params);
  }

  private CommandResult structure(JsonObject params) {
    return CommandFixtures.handled(
        new CoopStructureCommandHandler(this.coopCommandService), params);
  }

  private CommandResult structureSave(JsonObject params) {
    return CommandFixtures.handled(
        new CoopStructureSaveCommandHandler(this.coopCommandService), params);
  }

  private CommandResult remove(JsonObject params) {
    return CommandFixtures.handled(new CoopRemoveCommandHandler(this.coopCommandService), params);
  }

  private CommandResult gameRules(JsonObject params) {
    return CommandFixtures.handled(
        new CoopGameRulesCommandHandler(this.coopCommandService), params);
  }

  private CommandResult gameMode(JsonObject params) {
    return CommandFixtures.handled(new CoopGameModeCommandHandler(this.coopCommandService), params);
  }

  @Test
  @DisplayName("A game rules request carries every rule and answers the values they held before")
  void gameRulesRequestAnswersThePreviousValues() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.gameRules(
            CommandFixtures.params(
                "{\"gameRules\": {\"doMobSpawning\": false, \"randomTickSpeed\": 0}}"));
    Assertions.assertEquals(
        new CoopGameRulesRequest(Map.of("doMobSpawning", "false", "randomTickSpeed", "0")),
        this.sentRequest());

    JsonObject result =
        CommandFixtures.resultOf(
            this.answered(
                pending,
                new CoopGameRulesAcknowledgement(
                    GAME_TICK, Map.of("doMobSpawning", "true", "randomTickSpeed", "3"))));
    JsonObject previousGameRules =
        result.getAsJsonObject(CoopResponses.FIELD_PREVIOUS_GAME_RULES);
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertTrue(previousGameRules.get("doMobSpawning").getAsBoolean());
    Assertions.assertEquals(3, previousGameRules.get("randomTickSpeed").getAsInt());
  }

  @Test
  @DisplayName("A game mode request carries the mode by its wire name")
  void gameModeRequestCarriesTheMode() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.gameMode(
            CommandFixtures.params(CoopGameModeCommandHandler.PARAM_GAME_MODE, "spectator"));

    Assertions.assertEquals(new CoopGameModeRequest(GameMode.SPECTATOR), this.sentRequest());
    Assertions.assertTrue(
        CommandFixtures.resultOf(this.answered(pending, ACKNOWLEDGEMENT))
            .get(CoopResponses.FIELD_APPLIED)
            .getAsBoolean());
  }

  @Test
  @DisplayName("Empty, oversized or malformed game rules never reach the server")
  void malformedGameRulesNeverReachTheServer() {
    this.connectAndGrant();

    for (String params :
        List.of(
            "{}",
            "{\"gameRules\": {}}",
            "{\"gameRules\": {\"doMobSpawning\": \"no\"}}",
            "{\"gameRules\": {\"randomTickSpeed\": 1.5}}",
            "{\"gameRules\": {\"" + "r".repeat(CoopGameRulesRequest.MAX_NAME_BYTES + 1) + "\": 1}}",
            "{\"gameRules\": {\""
                + "ü".repeat(CoopGameRulesRequest.MAX_NAME_BYTES / 2 + 1)
                + "\": 1}}",
            "{\"gameRules\": {\"\": true}}")) {
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS,
          errorCodeOf(this.gameRules(CommandFixtures.params(params))),
          params);
    }
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.gameMode(
                CommandFixtures.params(CoopGameModeCommandHandler.PARAM_GAME_MODE, "hardcore"))));
    Assertions.assertTrue(this.sent.isEmpty(), this.sent.toString());
  }

  @Test
  @DisplayName("Every cooperation control command needs the world setup capability")
  void controlCommandsNeedTheWorldSetupCapability() {
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopTimeCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopTeleportCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopGiveCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopInventoryClearCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopFillCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopSpawnCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopRemoveCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopStructureCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopStructureSaveCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopGameRulesCommandHandler(this.coopCommandService).capability());
    Assertions.assertEquals(
        ToolkitCapability.WORLD_SETUP.capability(),
        new CoopGameModeCommandHandler(this.coopCommandService).capability());
  }

  @Test
  @DisplayName("A time request reports the tick it was applied on and the previous day time")
  void timeRequestIsAppliedOnTheServer() throws Exception {
    this.connectAndGrant();

    CommandResult pending = this.time(CommandFixtures.params("{\"dayTime\": 6000}"));
    Assertions.assertEquals(new CoopTimeRequest(6000L), this.sentRequest());
    Assertions.assertEquals(GRANT_ID, this.sentEnvelope().grantId());

    long previousDayTime = 3L * 24_000L + 18_000L;
    JsonObject result =
        CommandFixtures.resultOf(
            this.answered(pending, new CoopTimeAcknowledgement(GAME_TICK, previousDayTime)));
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertEquals(GAME_TICK, result.get("gameTick").getAsLong());
    Assertions.assertEquals(
        previousDayTime, result.get(CoopResponses.FIELD_PREVIOUS_DAY_TIME).getAsLong());
  }

  @Test
  @DisplayName("A teleport request keeps fractional coordinates")
  void teleportRequestKeepsFractionalCoordinates() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.teleport(CommandFixtures.params("{\"x\": 12.5, \"y\": 64, \"z\": -3.25}"));

    Assertions.assertEquals(new CoopTeleportRequest(12.5d, 64d, -3.25d), this.sentRequest());
    Assertions.assertTrue(
        CommandFixtures.resultOf(this.answered(pending, ACKNOWLEDGEMENT))
            .get(CoopResponses.FIELD_APPLIED)
            .getAsBoolean());
  }

  @Test
  @DisplayName("A give request asks for one item unless a count is named")
  void giveRequestDefaultsToOneItem() {
    this.connectAndGrant();
    this.give(CommandFixtures.params(CoopGiveCommandHandler.PARAM_ITEM, "minecraft:stone"));
    Assertions.assertEquals(new CoopGiveRequest("minecraft:stone", 1), this.sentRequest());

    this.sent.clear();
    this.give(CommandFixtures.params("{\"item\": \"minecraft:stone\", \"count\": 5}"));
    Assertions.assertEquals(new CoopGiveRequest("minecraft:stone", 5), this.sentRequest());
  }

  @Test
  @DisplayName("A give request carries the target slot and the item components as written")
  void giveRequestCarriesSlotAndItemComponents() {
    this.connectAndGrant();

    this.give(
        CommandFixtures.params("{\"item\": \"minecraft:fishing_rod[damage=3]\", \"slot\": 40}"));

    Assertions.assertEquals(
        new CoopGiveRequest("minecraft:fishing_rod[damage=3]", 1, 40), this.sentRequest());
  }

  @Test
  @DisplayName("A clear request reaches the server and reports that it was applied")
  void inventoryClearRequestIsAppliedOnTheServer() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        CommandFixtures.handled(
            new CoopInventoryClearCommandHandler(this.coopCommandService),
            CommandFixtures.params("{}"));

    Assertions.assertEquals(CoopInventoryClearRequest.INSTANCE, this.sentRequest());
    Assertions.assertTrue(
        CommandFixtures.resultOf(this.answered(pending, ACKNOWLEDGEMENT))
            .get(CoopResponses.FIELD_APPLIED)
            .getAsBoolean());
  }

  @Test
  @DisplayName("A fill request carries both corners and the block state as written")
  void fillRequestCarriesCornersAndBlockState() {
    this.connectAndGrant();

    this.fill(
        CommandFixtures.params(
            "{\"from\": {\"x\": 3, \"y\": 64, \"z\": -2},"
                + " \"to\": {\"x\": -1, \"y\": 66, \"z\": 4},"
                + " \"block\": \"minecraft:lever[powered=true]\"}"));

    Assertions.assertEquals(
        new CoopFillRequest(
            new BlockPositionSnapshot(3, 64, -2),
            new BlockPositionSnapshot(-1, 66, 4),
            "minecraft:lever[powered=true]"),
        this.sentRequest());
  }

  @Test
  @DisplayName("A spawn request keeps its position and answers the UUID of the spawned entity")
  void spawnRequestAnswersTheEntity() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.spawn(
            CommandFixtures.params(
                "{\"type\": \"minecraft:zombie\", \"x\": 0.5, \"y\": 64, \"z\": -3.5}"));
    Assertions.assertEquals(
        new CoopSpawnRequest("minecraft:zombie", 0.5d, 64d, -3.5d, false), this.sentRequest());

    JsonObject result =
        CommandFixtures.resultOf(
            this.answered(pending, new CoopEntityAcknowledgement(GAME_TICK, ENTITY)));
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertEquals(ENTITY.toString(), result.get(CoopResponses.FIELD_UUID).getAsString());
  }

  @Test
  @DisplayName("A spawn request passes its rotation and NBT on")
  void spawnRequestPassesRotationAndNbtOn() throws Exception {
    this.connectAndGrant();

    this.spawn(
        CommandFixtures.params(
            "{\"type\": \"minecraft:sheep\", \"x\": 0.5, \"y\": 64, \"z\": -3.5,"
                + " \"yaw\": 90, \"pitch\": -15.5, \"nbt\": \"{Color:14b,Sheared:1b}\"}"));

    Assertions.assertEquals(
        new CoopSpawnRequest(
            "minecraft:sheep", 0.5d, 64d, -3.5d, 90.0f, -15.5f, "{Color:14b,Sheared:1b}", false),
        this.sentRequest());
  }

  @Test
  @DisplayName("A structure request places unrotated and answers the box it placed")
  void structureRequestAnswersTheBox() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.structure(
            CommandFixtures.params(
                "{\"structure\": \"minecraft:igloo/top\","
                    + " \"position\": {\"x\": 3, \"y\": 64, \"z\": -2}}"));
    Assertions.assertEquals(
        new CoopStructureRequest(
            "minecraft:igloo/top",
            new BlockPositionSnapshot(3, 64, -2),
            StructureRotation.NONE,
            StructureMirror.NONE),
        this.sentRequest());

    JsonObject result =
        CommandFixtures.resultOf(
            this.answered(
                pending,
                new CoopStructureAcknowledgement(
                    GAME_TICK,
                    new BlockPositionSnapshot(3, 64, -2),
                    new BlockPositionSnapshot(9, 68, 4))));
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertEquals(
        3, result.getAsJsonObject(CoopResponses.FIELD_FROM).get("x").getAsInt());
    Assertions.assertEquals(68, result.getAsJsonObject(CoopResponses.FIELD_TO).get("y").getAsInt());
  }

  @Test
  @DisplayName("A structure request carries the rotation and mirror it names")
  void structureRequestCarriesRotationAndMirror() {
    this.connectAndGrant();

    this.structure(
        CommandFixtures.params(
            "{\"structure\": \"minecraft:igloo/top\","
                + " \"position\": {\"x\": 0, \"y\": 64, \"z\": 0},"
                + " \"rotation\": \"clockwise_90\", \"mirror\": \"left_right\"}"));

    Assertions.assertEquals(
        new CoopStructureRequest(
            "minecraft:igloo/top",
            new BlockPositionSnapshot(0, 64, 0),
            StructureRotation.CLOCKWISE_90,
            StructureMirror.LEFT_RIGHT),
        this.sentRequest());
  }

  @Test
  @DisplayName("A structure save request carries both corners and answers the box it saved")
  void structureSaveRequestAnswersTheBox() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.structureSave(
            CommandFixtures.params(
                "{\"structure\": \"client_test:stage\","
                    + " \"from\": {\"x\": 9, \"y\": 68, \"z\": 4},"
                    + " \"to\": {\"x\": 3, \"y\": 64, \"z\": -2}}"));
    Assertions.assertEquals(
        new CoopStructureSaveRequest(
            "client_test:stage",
            new BlockPositionSnapshot(9, 68, 4),
            new BlockPositionSnapshot(3, 64, -2)),
        this.sentRequest());

    JsonObject result =
        CommandFixtures.resultOf(
            this.answered(
                pending,
                new CoopStructureAcknowledgement(
                    GAME_TICK,
                    new BlockPositionSnapshot(3, 64, -2),
                    new BlockPositionSnapshot(9, 68, 4))));
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertEquals(
        3, result.getAsJsonObject(CoopResponses.FIELD_FROM).get("x").getAsInt());
    Assertions.assertEquals(68, result.getAsJsonObject(CoopResponses.FIELD_TO).get("y").getAsInt());
  }

  @Test
  @DisplayName("A remove request carries the UUID of the entity")
  void removeRequestCarriesTheEntity() throws Exception {
    this.connectAndGrant();

    CommandResult pending =
        this.remove(CommandFixtures.params(CoopRemoveCommandHandler.PARAM_UUID, ENTITY.toString()));

    Assertions.assertEquals(new CoopRemoveRequest(ENTITY), this.sentRequest());
    Assertions.assertTrue(
        CommandFixtures.resultOf(this.answered(pending, ACKNOWLEDGEMENT))
            .get(CoopResponses.FIELD_APPLIED)
            .getAsBoolean());
  }

  @Test
  @DisplayName("A request with missing or malformed parameters never reaches the server")
  void malformedRequestNeverReachesTheServer() {
    this.connectAndGrant();

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, errorCodeOf(this.time(CommandFixtures.params("{}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.time(CommandFixtures.params("{\"dayTime\": 6000.5}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.teleport(CommandFixtures.params("{\"x\": 1, \"y\": 2}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.give(CommandFixtures.params(CoopGiveCommandHandler.PARAM_COUNT, 2))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.fill(
                CommandFixtures.params(
                    "{\"from\": {\"x\": 0, \"y\": 64, \"z\": 0},"
                        + " \"block\": \"minecraft:stone\"}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.fill(
                CommandFixtures.params(
                    "{\"from\": {\"x\": 0.5, \"y\": 64, \"z\": 0},"
                        + " \"to\": {\"x\": 0, \"y\": 64, \"z\": 0},"
                        + " \"block\": \"minecraft:stone\"}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.spawn(CommandFixtures.params("{\"type\": \"minecraft:zombie\"}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.remove(CommandFixtures.params(CoopRemoveCommandHandler.PARAM_UUID, "zombie"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.structure(CommandFixtures.params("{\"structure\": \"minecraft:igloo/top\"}"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.structure(
                CommandFixtures.params(
                    "{\"structure\": \"minecraft:igloo/top\","
                        + " \"position\": {\"x\": 0, \"y\": 64, \"z\": 0},"
                        + " \"rotation\": \"clockwise_45\"}"))));
    Assertions.assertTrue(this.sent.isEmpty(), this.sent.toString());
  }

  @Test
  @DisplayName("Without a grant a control command is unavailable")
  void withoutAGrantAControlCommandIsUnavailable() throws Exception {
    this.session.connected(this::record);

    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class, this.time(CommandFixtures.params("{\"dayTime\": 0}")));

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)));
  }

  @Test
  @DisplayName("A server refusal keeps its error code, an unknown code becomes a policy denial")
  void serverRefusalKeepsItsErrorCode() throws Exception {
    this.connectAndGrant();
    JsonObject bedrock =
        CommandFixtures.params(CoopGiveCommandHandler.PARAM_ITEM, "minecraft:bedrock");
    CommandResult refused =
        this.answered(
            this.give(bedrock),
            new CoopRefusal(ApiErrorCode.INVALID_PARAMS.name(), "Operator items are refused."));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(refused));

    this.sent.clear();
    CommandResult unknown =
        this.answered(
            this.time(CommandFixtures.params("{\"dayTime\": 0}")),
            new CoopRefusal("NO_SUCH_CODE", "A newer server refused it."));
    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, errorCodeOf(unknown));
  }

  @Test
  @DisplayName("The server player state maps the snapshot the server sent")
  void serverPlayerStateMapsTheSnapshot() throws Exception {
    this.connectAndGrant();
    ServerPlayerSnapshot snapshot =
        new ServerPlayerSnapshot(
            "minecraft:the_nether",
            1.5d,
            70d,
            -8.25d,
            90f,
            -10f,
            true,
            18f,
            17,
            3,
            "survival",
            GAME_TICK);

    CommandResult pending = this.coopCommandService.playerState();
    Assertions.assertEquals(CoopPlayerStateRequest.INSTANCE, this.sentRequest());

    JsonObject result = CommandFixtures.resultOf(this.answered(pending, snapshot));
    Assertions.assertEquals("minecraft:the_nether", result.get("dimension").getAsString());
    Assertions.assertEquals(-8.25d, result.getAsJsonObject("position").get("z").getAsDouble());
    Assertions.assertEquals(90f, result.getAsJsonObject("rotation").get("yaw").getAsFloat());
    Assertions.assertEquals("survival", result.get("gameMode").getAsString());
    Assertions.assertEquals(GAME_TICK, result.get("gameTick").getAsLong());
  }

  @Test
  @DisplayName("An answer of the wrong kind is an internal error")
  void answerOfTheWrongKindIsAnInternalError() throws Exception {
    this.connectAndGrant();

    CommandResult result = this.answered(this.coopCommandService.playerState(), ACKNOWLEDGEMENT);

    Assertions.assertEquals(ApiErrorCode.INTERNAL, errorCodeOf(result));
  }
}
