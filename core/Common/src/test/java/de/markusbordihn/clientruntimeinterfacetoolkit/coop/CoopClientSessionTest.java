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

import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrantState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoopClientSessionTest {

  private static final String CONTROL = ToolkitCapability.COOP_CONTROL.capability().id();
  private static final String SETUP = ToolkitCapability.WORLD_SETUP.capability().id();
  private static final String PLAYER_STATE =
      ToolkitCapability.STATE_SERVER_PLAYER.capability().id();
  private static final String GRANT_ID = "grant-1";

  private final CapabilityRegistry registry = new CapabilityRegistry();
  private final List<CoopMessage> sent = new ArrayList<>();
  private final List<CoopGrantState> grantStates = new ArrayList<>();

  private CoopClientSession session;

  @BeforeEach
  void setUp() {
    for (ToolkitCapability capability : ToolkitCapability.values()) {
      this.registry.register(capability.capability());
    }
    this.session = new CoopClientSession(this.registry, true, this.grantStates::add);
  }

  @Test
  @DisplayName("A joining client offers its protocol version to the server")
  void joiningClientSaysHello() {
    this.session.connected(this::record);

    Assertions.assertEquals(List.of(new CoopHello(CoopProtocol.VERSION)), this.sent);
  }

  @Test
  @DisplayName("A client that refuses cooperation never says hello")
  void refusingClientStaysSilent() {
    new CoopClientSession(this.registry, false).connected(this::record);

    Assertions.assertTrue(this.sent.isEmpty());
  }

  @Test
  @DisplayName("A grant activates exactly the capabilities the server names")
  void grantActivatesTheNamedCapabilities() {
    this.connectAndGrant(List.of(PLAYER_STATE, CONTROL));

    Assertions.assertTrue(this.session.controlGranted());
    Assertions.assertTrue(this.session.granted(PLAYER_STATE));
    Assertions.assertFalse(this.session.granted(SETUP));
    Assertions.assertTrue(this.registry.isActive(ToolkitCapability.COOP_CONTROL.capability()));
    Assertions.assertFalse(this.registry.isActive(ToolkitCapability.WORLD_SETUP.capability()));
  }

  @Test
  @DisplayName("A grant of another protocol version activates nothing")
  void protocolMismatchActivatesNothing() {
    this.session.connected(this::record);

    this.session.receive(
        CoopPayloadCodec.encode(
            new CoopGrant(CoopProtocol.VERSION + 1, List.of(CONTROL), GRANT_ID)));

    Assertions.assertFalse(this.session.controlGranted());
    Assertions.assertFalse(this.registry.isActive(ToolkitCapability.COOP_CONTROL.capability()));
  }

  @Test
  @DisplayName("An empty grant leaves the client without any server capability")
  void emptyGrantActivatesNothing() {
    this.connectAndGrant(List.of(CONTROL));

    this.session.receive(CoopPayloadCodec.encode(CoopGrant.NOTHING));

    Assertions.assertFalse(this.session.controlGranted());
    Assertions.assertFalse(this.registry.isActive(ToolkitCapability.COOP_CONTROL.capability()));
  }

  @Test
  @DisplayName("A revocation of the current grant ends every server capability")
  void revocationEndsTheGrant() {
    this.connectAndGrant(List.of(CONTROL));

    this.session.receive(
        CoopPayloadCodec.encode(new CoopRevocation(GRANT_ID, "The operator withdrew it.")));

    Assertions.assertFalse(this.session.controlGranted());
    Assertions.assertFalse(this.registry.isActive(ToolkitCapability.COOP_CONTROL.capability()));
  }

  @Test
  @DisplayName("A revocation naming another grant is ignored")
  void revocationOfAnotherGrantIsIgnored() {
    this.connectAndGrant(List.of(CONTROL));

    this.session.receive(CoopPayloadCodec.encode(new CoopRevocation("grant-2", "Not this one.")));

    Assertions.assertTrue(this.session.controlGranted());
  }

  @Test
  @DisplayName("An unreadable server message leaves the grant untouched")
  void unreadableMessageLeavesTheGrantUntouched() {
    this.connectAndGrant(List.of(CONTROL));

    this.session.receive(new byte[] {(byte) 0xFF});

    Assertions.assertTrue(this.session.controlGranted());
  }

  @Test
  @DisplayName("A request without a grant is refused without reaching the server")
  void requestWithoutAGrantIsRefused() throws Exception {
    this.session.connected(this::record);
    this.sent.clear();

    CoopRefusal refusal =
        Assertions.assertInstanceOf(
            CoopRefusal.class, this.session.request(CoopPlayerStateRequest.INSTANCE).get());

    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), refusal.errorCode());
    Assertions.assertTrue(this.sent.isEmpty());
  }

  @Test
  @DisplayName("The answer of the server completes the request it belongs to")
  void answerCompletesTheRequest() throws Exception {
    this.connectAndGrant(List.of(PLAYER_STATE));
    this.sent.clear();

    CompletableFuture<CoopResponse> answer = this.session.request(CoopPlayerStateRequest.INSTANCE);
    CoopRequestEnvelope envelope =
        Assertions.assertInstanceOf(CoopRequestEnvelope.class, this.sent.get(0));
    Assertions.assertEquals(GRANT_ID, envelope.grantId());

    this.session.receive(
        CoopPayloadCodec.encode(
            new CoopResponseEnvelope(envelope.requestId(), new CoopAcknowledgement(99L))));

    Assertions.assertEquals(new CoopAcknowledgement(99L), answer.get());
  }

  @Test
  @DisplayName("A request too large for the protocol is refused without reaching the server")
  void oversizedRequestIsRefused() throws Exception {
    this.connectAndGrant(List.of(CONTROL));
    this.sent.clear();

    CoopRefusal refusal =
        Assertions.assertInstanceOf(
            CoopRefusal.class,
            this.session
                .request(
                    new CoopGiveRequest("ä".repeat(CoopProtocol.MAX_STRING_BYTES), 1, 0))
                .get());

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS.name(), refusal.errorCode());
    Assertions.assertTrue(this.sent.isEmpty());
  }

  @Test
  @DisplayName("Leaving the server refuses every request still waiting for an answer")
  void leavingRefusesEveryWaitingRequest() throws Exception {
    this.connectAndGrant(List.of(PLAYER_STATE));

    CompletableFuture<CoopResponse> answer = this.session.request(CoopPlayerStateRequest.INSTANCE);
    this.session.disconnected();

    CoopRefusal refusal = Assertions.assertInstanceOf(CoopRefusal.class, answer.get());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE.name(), refusal.errorCode());
    Assertions.assertFalse(this.registry.isActive(ToolkitCapability.COOP_CONTROL.capability()));
  }

  @Test
  @DisplayName("A client that refuses cooperation ignores a grant the server sends anyway")
  void refusingClientIgnoresAGrant() throws ExecutionException, InterruptedException {
    CoopClientSession refusing = new CoopClientSession(this.registry, false);
    refusing.connected(this::record);

    refusing.receive(
        CoopPayloadCodec.encode(new CoopGrant(CoopProtocol.VERSION, List.of(CONTROL), GRANT_ID)));

    Assertions.assertFalse(refusing.controlGranted());
    Assertions.assertInstanceOf(
        CoopRefusal.class, refusing.request(CoopPlayerStateRequest.INSTANCE).get());
  }

  @Test
  @DisplayName("A grant and its revocation are reported once each")
  void grantAndRevocationAreReportedOnceEach() {
    this.connectAndGrant(List.of(CONTROL));
    this.session.receive(
        CoopPayloadCodec.encode(new CoopRevocation(GRANT_ID, "The operator withdrew it.")));

    Assertions.assertEquals(
        List.of(
            new CoopGrantState(true, GRANT_ID, 1, List.of(CONTROL), ""),
            new CoopGrantState(true, "", 1, List.of(), "The operator withdrew it.")),
        this.grantStates);
  }

  @Test
  @DisplayName("A client without a grant reports none and names no reason")
  void clientWithoutAGrantReportsNone() {
    Assertions.assertEquals(CoopGrantState.NONE, this.session.grantState());
    Assertions.assertEquals(
        CoopGrantState.REFUSED, new CoopClientSession(this.registry, false).grantState());
  }

  @Test
  @DisplayName("A second grant carries its own id and a higher grant number")
  void secondGrantCarriesItsOwnIdAndAHigherNumber() {
    this.connectAndGrant(List.of(CONTROL));
    this.session.receive(
        CoopPayloadCodec.encode(new CoopGrant(CoopProtocol.VERSION, List.of(SETUP), "grant-2")));

    Assertions.assertEquals("grant-2", this.session.grantState().grantId());
    Assertions.assertEquals(2, this.session.grantState().grantNumber());
  }

  private void connectAndGrant(List<String> capabilities) {
    this.session.connected(this::record);
    this.session.receive(
        CoopPayloadCodec.encode(new CoopGrant(CoopProtocol.VERSION, capabilities, GRANT_ID)));
  }

  private void record(byte[] payload) {
    try {
      this.sent.add(CoopPayloadCodec.decode(payload));
    } catch (CoopProtocolException e) {
      throw new AssertionError("The client sent an unreadable payload.", e);
    }
  }
}
