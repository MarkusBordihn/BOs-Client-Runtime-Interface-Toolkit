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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.CooperationConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoopServerCoordinatorTest {

  private static final String CONTROL = ToolkitCapability.COOP_CONTROL.capability().id();
  private static final String SETUP = ToolkitCapability.WORLD_SETUP.capability().id();
  private static final String PLAYER_STATE =
      ToolkitCapability.STATE_SERVER_PLAYER.capability().id();
  private static final String BLOCK_STATE = ToolkitCapability.STATE_BLOCK.capability().id();
  private static final String ENTITIES_STATE = ToolkitCapability.STATE_ENTITIES.capability().id();
  private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
  private static final UUID OTHER_PLAYER = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
  private static final CooperationConfig ENABLED =
      new CooperationConfig(true, List.of(PLAYER), List.of(), true, false);

  private final List<UUID> receivers = new ArrayList<>();
  private final List<CoopMessage> sent = new ArrayList<>();
  private final RecordingBridge bridge = new RecordingBridge();

  @Test
  @DisplayName("A listed player is granted the player and block state and control")
  void listedPlayerIsGranted() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);

    this.hello(coordinator, PLAYER);

    Assertions.assertEquals(
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL, SETUP),
        this.grant().capabilities());
    Assertions.assertTrue(coordinator.hasGrant(PLAYER));
  }

  @Test
  @DisplayName("World setup is granted only while the server allows it")
  void worldSetupNeedsItsOwnSetting() {
    this.hello(
        this.coordinator(new CooperationConfig(true, List.of(PLAYER), List.of(), false, false)),
        PLAYER);

    Assertions.assertEquals(
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL), this.grant().capabilities());
  }

  @Test
  @DisplayName("A server with cooperation switched off grants nothing")
  void disabledCooperationGrantsNothing() {
    CoopServerCoordinator coordinator = this.coordinator(CooperationConfig.DEFAULT);

    this.hello(coordinator, PLAYER);

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
    Assertions.assertFalse(coordinator.hasGrant(PLAYER));
  }

  @Test
  @DisplayName("The host is granted everything although cooperation is switched off")
  void disabledCooperationStillGrantsTheHost() {
    this.bridge.host = PLAYER;
    CoopServerCoordinator coordinator = this.coordinator(CooperationConfig.DEFAULT);

    this.hello(coordinator, PLAYER);

    Assertions.assertEquals(
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL, SETUP),
        this.grant().capabilities());
    Assertions.assertTrue(coordinator.hasGrant(PLAYER));
  }

  @Test
  @DisplayName("A guest is granted nothing while only the host is served")
  void disabledCooperationGrantsAGuestNothing() {
    this.bridge.host = PLAYER;

    this.hello(this.coordinator(CooperationConfig.DEFAULT), OTHER_PLAYER);

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
  }

  @Test
  @DisplayName("A player outside the allow list is granted nothing")
  void unlistedPlayerIsGrantedNothing() {
    this.hello(this.coordinator(ENABLED), OTHER_PLAYER);

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
  }

  @Test
  @DisplayName("A player listed by name is granted although its UUID is unknown")
  void playerListedByNameIsGranted() {
    CooperationConfig byName =
        new CooperationConfig(true, List.of(), List.of("tester"), true, false);

    this.hello(this.coordinator(byName), OTHER_PLAYER, "Tester");

    Assertions.assertEquals(
        List.of(PLAYER_STATE, BLOCK_STATE, ENTITIES_STATE, CONTROL, SETUP),
        this.grant().capabilities());
  }

  @Test
  @DisplayName("A player whose name is not listed is granted nothing")
  void playerWithAnotherNameIsGrantedNothing() {
    CooperationConfig byName =
        new CooperationConfig(true, List.of(), List.of("Tester"), true, false);

    this.hello(this.coordinator(byName), OTHER_PLAYER, "Somebody");

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
  }

  @Test
  @DisplayName("A guest of an offline mode server is granted nothing")
  void offlineModeGrantsAGuestNothing() {
    this.bridge.onlineMode = false;

    this.hello(this.coordinator(ENABLED), PLAYER);

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
  }

  @Test
  @DisplayName("The host of an offline mode server is still granted")
  void offlineModeStillGrantsTheHost() {
    this.bridge.onlineMode = false;
    this.bridge.host = OTHER_PLAYER;

    this.hello(this.coordinator(ENABLED), OTHER_PLAYER);

    Assertions.assertTrue(this.grant().grantsAnything());
  }

  @Test
  @DisplayName("An offline mode server grants a listed player once it is allowed explicitly")
  void offlineModeGrantsWhenAllowedExplicitly() {
    this.bridge.onlineMode = false;

    this.hello(
        this.coordinator(new CooperationConfig(true, List.of(PLAYER), List.of(), true, true)),
        PLAYER);

    Assertions.assertTrue(this.grant().grantsAnything());
  }

  @Test
  @DisplayName("A client speaking another protocol version is granted nothing")
  void protocolMismatchGrantsNothing() {
    this.coordinator(ENABLED)
        .receive(
            PLAYER, "Tester", CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION + 1)));

    Assertions.assertEquals(CoopGrant.NOTHING, this.grant());
  }

  @Test
  @DisplayName("A request without a matching grant is refused as UNAUTHORIZED")
  void requestWithoutAMatchingGrantIsRefused() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);

    this.request(coordinator, PLAYER, "forged", 1, CoopPlayerStateRequest.INSTANCE);

    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.name(), this.refusal().errorCode());
    Assertions.assertTrue(this.bridge.calls.isEmpty());
  }

  @Test
  @DisplayName("A request naming the grant of another player is refused as UNAUTHORIZED")
  void requestReusingAnotherGrantIsRefused() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.hello(coordinator, PLAYER);
    String grantId = this.grant().grantId();
    this.bridge.host = OTHER_PLAYER;
    this.hello(coordinator, OTHER_PLAYER);

    this.request(coordinator, OTHER_PLAYER, grantId, 1, CoopPlayerStateRequest.INSTANCE);

    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.name(), this.refusal().errorCode());
  }

  @Test
  @DisplayName("A capability the server did not grant is refused as POLICY_DENIED")
  void ungrantedCapabilityIsRefused() {
    CoopServerCoordinator coordinator =
        this.coordinator(new CooperationConfig(true, List.of(PLAYER), List.of(), false, false));

    this.grantedRequest(coordinator, new CoopTimeRequest(6000L));

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED.name(), this.refusal().errorCode());
    Assertions.assertTrue(this.bridge.calls.isEmpty());
  }

  @Test
  @DisplayName("An out of range request is refused as INVALID_PARAMS")
  void outOfRangeRequestIsRefused() {
    this.grantedRequest(this.coordinator(ENABLED), new CoopGiveRequest("minecraft:stone", 0));

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS.name(), this.refusal().errorCode());
    Assertions.assertTrue(this.bridge.calls.isEmpty());
  }

  @Test
  @DisplayName("More requests than the budget allows are refused as RATE_LIMITED")
  void pastTheBudgetRequestsAreRefused() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.hello(coordinator, PLAYER);
    String grantId = this.grant().grantId();

    for (int i = 0; i <= CoopProtocol.MAX_REQUESTS_PER_SECOND; i++) {
      this.request(coordinator, PLAYER, grantId, i, CoopPlayerStateRequest.INSTANCE);
    }

    Assertions.assertEquals(ApiErrorCode.RATE_LIMITED.name(), this.refusal().errorCode());
    Assertions.assertEquals(CoopProtocol.MAX_REQUESTS_PER_SECOND, this.bridge.calls.size());
  }

  @Test
  @DisplayName("A failing server action is reported as INTERNAL without its cause")
  void failingActionIsReportedAsInternal() {
    this.bridge.failure = new IllegalStateException("secret detail");

    this.grantedRequest(this.coordinator(ENABLED), CoopPlayerStateRequest.INSTANCE);

    CoopRefusal refusal = this.refusal();
    Assertions.assertEquals(ApiErrorCode.INTERNAL.name(), refusal.errorCode());
    Assertions.assertFalse(refusal.message().contains("secret detail"));
  }

  @Test
  @DisplayName("The server acts on the requesting player and never on anybody else")
  void serverActsOnlyOnTheRequestingPlayer() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.bridge.host = OTHER_PLAYER;
    this.hello(coordinator, OTHER_PLAYER);
    String grantId = this.grant().grantId();

    this.request(coordinator, OTHER_PLAYER, grantId, 1, new CoopTimeRequest(6000L));

    Assertions.assertEquals(Set.of(OTHER_PLAYER), Set.copyOf(this.bridge.calls));
  }

  @Test
  @DisplayName("A revoked grant denies the next request")
  void revokedGrantDeniesTheNextRequest() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.hello(coordinator, PLAYER);
    String grantId = this.grant().grantId();

    coordinator.revoke(PLAYER, "The operator withdrew it.");

    Assertions.assertEquals(
        new CoopRevocation(grantId, "The operator withdrew it."), this.lastMessage());
    Assertions.assertFalse(coordinator.hasGrant(PLAYER));

    this.request(coordinator, PLAYER, grantId, 2, CoopPlayerStateRequest.INSTANCE);

    Assertions.assertEquals(ApiErrorCode.UNAUTHORIZED.name(), this.refusal().errorCode());
  }

  @Test
  @DisplayName("A stopping server revokes the grant of every player")
  void stoppingServerRevokesEveryGrant() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.bridge.host = OTHER_PLAYER;
    this.hello(coordinator, PLAYER);
    this.hello(coordinator, OTHER_PLAYER);

    coordinator.revokeAll("The server is stopping.");

    Assertions.assertFalse(coordinator.hasGrant(PLAYER));
    Assertions.assertFalse(coordinator.hasGrant(OTHER_PLAYER));
    Assertions.assertEquals(
        Set.of(PLAYER, OTHER_PLAYER),
        Set.copyOf(this.receivers.subList(this.receivers.size() - 2, this.receivers.size())));
  }

  @Test
  @DisplayName("A leaving player loses the grant without being sent a revocation")
  void leavingPlayerLosesTheGrant() {
    CoopServerCoordinator coordinator = this.coordinator(ENABLED);
    this.hello(coordinator, PLAYER);
    int messages = this.sent.size();

    coordinator.playerLeft(PLAYER);

    Assertions.assertFalse(coordinator.hasGrant(PLAYER));
    Assertions.assertEquals(messages, this.sent.size());
  }

  @Test
  @DisplayName("An unreadable client message is dropped without an answer")
  void unreadableMessageIsDropped() {
    this.coordinator(ENABLED).receive(PLAYER, "Tester", new byte[] {(byte) 0xFF});

    Assertions.assertTrue(this.sent.isEmpty());
  }

  private CoopServerCoordinator coordinator(CooperationConfig config) {
    return new CoopServerCoordinator(config, this.bridge, this::record);
  }

  private void hello(CoopServerCoordinator coordinator, UUID player) {
    this.hello(coordinator, player, "Tester");
  }

  private void hello(CoopServerCoordinator coordinator, UUID player, String playerName) {
    coordinator.receive(
        player, playerName, CoopPayloadCodec.encode(new CoopHello(CoopProtocol.VERSION)));
  }

  private void grantedRequest(CoopServerCoordinator coordinator, CoopRequest request) {
    this.hello(coordinator, PLAYER);
    this.request(coordinator, PLAYER, this.grant().grantId(), 1, request);
  }

  private void request(
      CoopServerCoordinator coordinator,
      UUID player,
      String grantId,
      int requestId,
      CoopRequest request) {
    coordinator.receive(
        player,
        "Tester",
        CoopPayloadCodec.encode(new CoopRequestEnvelope(grantId, requestId, request)));
  }

  private CoopGrant grant() {
    return Assertions.assertInstanceOf(CoopGrant.class, this.lastMessage());
  }

  private CoopRefusal refusal() {
    CoopResponseEnvelope envelope =
        Assertions.assertInstanceOf(CoopResponseEnvelope.class, this.lastMessage());

    return Assertions.assertInstanceOf(CoopRefusal.class, envelope.response());
  }

  private CoopMessage lastMessage() {
    Assertions.assertFalse(this.sent.isEmpty(), "The server answered nothing.");

    return this.sent.get(this.sent.size() - 1);
  }

  private void record(UUID player, byte[] payload) {
    this.receivers.add(player);
    try {
      this.sent.add(CoopPayloadCodec.decode(payload));
    } catch (CoopProtocolException e) {
      throw new AssertionError("The server sent an unreadable payload.", e);
    }
  }

  private static final class RecordingBridge implements CoopServerBridge {

    private final List<UUID> calls = new ArrayList<>();

    private boolean onlineMode = true;
    private UUID host;
    private RuntimeException failure;

    @Override
    public boolean onlineMode() {
      return this.onlineMode;
    }

    @Override
    public boolean isHost(UUID player) {
      return player.equals(this.host);
    }

    @Override
    public CoopResponse apply(UUID player, CoopRequest request) {
      this.calls.add(player);
      if (this.failure != null) {
        throw this.failure;
      }

      return new CoopAcknowledgement(1L);
    }
  }
}
