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

package de.markusbordihn.clientruntimeinterfacetoolkit.security;

import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.MultiplayerConsentSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ServerIdentity;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MultiplayerConsentTest {

  private static final Capability ENTITIES_STATE = ToolkitCapability.STATE_ENTITIES.capability();

  private final CapabilityRegistry registry = new CapabilityRegistry();

  private boolean serverGrantsControl;

  private static ServerIdentity remoteServer(String plainMotd) {
    return new ServerIdentity(plainMotd, false, true, "Alice");
  }

  @BeforeEach
  void setUp() {
    List.of(
            ToolkitCapability.STATE_BLOCK,
            ToolkitCapability.STATE_ENTITIES,
            ToolkitCapability.COOP_CONTROL)
        .forEach(capability -> this.registry.register(capability.capability()));
  }

  @Test
  @DisplayName("A server without marker, grant or loopback setting gets no control")
  void serverWithoutConsentGetsNoControl() {
    MultiplayerConsent consent = this.consent(true);
    consent.serverObserved(remoteServer("A Minecraft Server"));

    Assertions.assertEquals(MultiplayerConsentSource.NONE, consent.source());
    Assertions.assertFalse(consent.controlConsented());
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        new AccessPolicy(this.registry)
            .refusalFor(ENTITIES_STATE, ConnectionMode.MULTIPLAYER)
            .orElseThrow()
            .code());
  }

  @Test
  @DisplayName("The MOTD marker without names lets every player be controlled")
  void markerWithoutNamesAdmitsEveryPlayer() {
    MultiplayerConsent consent = this.consent(false);
    consent.serverObserved(
        remoteServer("Test server [Client_Runtime_Interface_Toolkit:Allow] for plugin tests"));

    Assertions.assertEquals(MultiplayerConsentSource.SERVER_MARKER, consent.source());
    Assertions.assertTrue(this.registry.isActive(ENTITIES_STATE));
  }

  @Test
  @DisplayName("The MOTD marker with names admits only the listed players")
  void markerWithNamesAdmitsOnlyListedPlayers() {
    Assertions.assertTrue(
        MultiplayerConsent.markerAdmits(
            "[client_runtime_interface_toolkit:allow=Bob, alice]", "Alice"));
    Assertions.assertFalse(
        MultiplayerConsent.markerAdmits("[client_runtime_interface_toolkit:allow=Bob]", "Alice"));
    Assertions.assertFalse(
        MultiplayerConsent.markerAdmits("[client_runtime_interface_toolkit:allow=]", "Alice"));
    Assertions.assertFalse(
        MultiplayerConsent.markerAdmits("client_runtime_interface_toolkit:allow", "Alice"));
  }

  @Test
  @DisplayName("A server on this machine consents unless allow_multiplayer_control is false")
  void loopbackServerConsentsUnlessSwitchedOff() {
    ServerIdentity loopbackServer = new ServerIdentity("A Minecraft Server", true, false, "Alice");

    Assertions.assertEquals(
        MultiplayerConsentSource.LOOPBACK_SERVER,
        MultiplayerConsent.localSourceOf(loopbackServer, true));
    Assertions.assertEquals(
        MultiplayerConsentSource.NONE, MultiplayerConsent.localSourceOf(loopbackServer, false));
    Assertions.assertEquals(
        MultiplayerConsentSource.NONE,
        MultiplayerConsent.localSourceOf(remoteServer("A Minecraft Server"), true));
  }

  @Test
  @DisplayName(
      "An encrypted loopback connection, such as a relay to an online server, gets no control")
  void encryptedLoopbackConnectionGetsNoControl() {
    ServerIdentity relayedServer = new ServerIdentity("A Minecraft Server", true, true, "Alice");

    Assertions.assertEquals(
        MultiplayerConsentSource.NONE, MultiplayerConsent.localSourceOf(relayedServer, true));
  }

  @Test
  @DisplayName("Leaving a consenting server withdraws the consented capabilities")
  void leavingWithdrawsTheConsentedCapabilities() {
    MultiplayerConsent consent = this.consent(false);
    consent.serverObserved(remoteServer(MultiplayerConsent.MARKER));
    consent.serverObserved(ServerIdentity.NONE);

    Assertions.assertEquals(MultiplayerConsentSource.NONE, consent.source());
    Assertions.assertFalse(this.registry.isActive(ENTITIES_STATE));
  }

  @Test
  @DisplayName("A server grant consents without marker or setting")
  void serverGrantConsents() {
    this.serverGrantsControl = true;
    MultiplayerConsent consent = this.consent(false);
    consent.serverObserved(remoteServer("A Minecraft Server"));

    Assertions.assertEquals(MultiplayerConsentSource.SERVER_GRANT, consent.source());
    Assertions.assertTrue(consent.controlConsented());
  }

  @Test
  @DisplayName("A revoked server grant leaves the capabilities the marker activated")
  void revokedGrantLeavesMarkerCapabilities() {
    MultiplayerConsent consent = this.consent(false);
    consent.serverObserved(remoteServer(MultiplayerConsent.MARKER));
    this.registry.grantServerCapabilities(List.of(ENTITIES_STATE.id()));
    this.registry.revokeServerCapabilities();

    Assertions.assertTrue(this.registry.isActive(ENTITIES_STATE));
  }

  private MultiplayerConsent consent(boolean allowMultiplayerControl) {
    return new MultiplayerConsent(
        this.registry, allowMultiplayerControl, () -> this.serverGrantsControl);
  }
}
