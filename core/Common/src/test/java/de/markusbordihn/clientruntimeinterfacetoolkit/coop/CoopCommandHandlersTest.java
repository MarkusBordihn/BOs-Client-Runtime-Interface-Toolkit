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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import java.util.ArrayList;
import java.util.List;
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
  }

  @Test
  @DisplayName("A time request reaches the server and reports the tick it was applied on")
  void timeRequestIsAppliedOnTheServer() throws Exception {
    this.connectAndGrant();

    CommandResult pending = this.time(CommandFixtures.params("{\"dayTime\": 6000}"));
    Assertions.assertEquals(new CoopTimeRequest(6000L), this.sentRequest());
    Assertions.assertEquals(GRANT_ID, this.sentEnvelope().grantId());

    JsonObject result = CommandFixtures.resultOf(this.answered(pending, ACKNOWLEDGEMENT));
    Assertions.assertTrue(result.get(CoopResponses.FIELD_APPLIED).getAsBoolean());
    Assertions.assertEquals(GAME_TICK, result.get("gameTick").getAsLong());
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
