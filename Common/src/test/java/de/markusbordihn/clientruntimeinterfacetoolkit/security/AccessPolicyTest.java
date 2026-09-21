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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccessPolicyTest {

  private static final Capability ALWAYS_AVAILABLE =
      new Capability(
          "state.client",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);
  private static final Capability NEEDS_WORLD =
      new Capability(
          "world.query",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.WORLD,
          SubjectScope.SELF,
          CapabilitySource.CLIENT);
  private static final Capability SERVER_GRANTED =
      new Capability(
          "coop.control",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.WORLD,
          SubjectScope.SELF,
          CapabilitySource.SERVER);

  private final CapabilityRegistry registry = new CapabilityRegistry();
  private final AccessPolicy accessPolicy = new AccessPolicy(this.registry);

  @Test
  @DisplayName("Registered capability with a satisfied environment is allowed")
  void registeredCapabilityIsAllowed() {
    this.registry.register(ALWAYS_AVAILABLE);

    Assertions.assertTrue(
        this.accessPolicy.refusalFor(ALWAYS_AVAILABLE, ConnectionMode.MENU).isEmpty());
  }

  @Test
  @DisplayName("Unregistered capability is refused with CAPABILITY_UNAVAILABLE")
  void unregisteredCapabilityIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        this.refusalCode(ALWAYS_AVAILABLE, ConnectionMode.MENU));
  }

  @Test
  @DisplayName("Capability registered under the same id but different details is refused")
  void divergingCapabilityDefinitionIsRefused() {
    this.registry.register(ALWAYS_AVAILABLE);

    Capability impostor =
        new Capability(
            ALWAYS_AVAILABLE.id(),
            "2.0",
            CapabilityStability.STABLE,
            RequiredEnvironment.ANY,
            SubjectScope.SELF,
            CapabilitySource.CLIENT);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE, this.refusalCode(impostor, ConnectionMode.MENU));
  }

  @Test
  @DisplayName("A server capability is refused until the server grants it")
  void serverCapabilityIsRefusedWithoutAGrant() {
    this.registry.register(SERVER_GRANTED);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        this.refusalCode(SERVER_GRANTED, ConnectionMode.MULTIPLAYER));

    this.registry.grantServerCapabilities(List.of(SERVER_GRANTED.id()));

    Assertions.assertTrue(
        this.accessPolicy.refusalFor(SERVER_GRANTED, ConnectionMode.MULTIPLAYER).isEmpty());
  }

  @Test
  @DisplayName("A revoked server capability is refused again")
  void revokedServerCapabilityIsRefusedAgain() {
    this.registry.register(SERVER_GRANTED);
    this.registry.grantServerCapabilities(List.of(SERVER_GRANTED.id()));

    this.registry.revokeServerCapabilities();

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        this.refusalCode(SERVER_GRANTED, ConnectionMode.MULTIPLAYER));
  }

  @Test
  @DisplayName("Capability is refused with POLICY_DENIED while its environment is missing")
  void missingEnvironmentIsRefused() {
    this.registry.register(NEEDS_WORLD);

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED, this.refusalCode(NEEDS_WORLD, ConnectionMode.MENU));
    Assertions.assertTrue(
        this.accessPolicy.refusalFor(NEEDS_WORLD, ConnectionMode.SINGLEPLAYER).isEmpty());
    Assertions.assertTrue(
        this.accessPolicy.refusalFor(NEEDS_WORLD, ConnectionMode.MULTIPLAYER).isEmpty());
  }

  @Test
  @DisplayName("Refusal message never repeats request content beyond the capability id")
  void refusalMessageNamesCapability() {
    this.registry.register(NEEDS_WORLD);

    Optional<ApiError> refusal = this.accessPolicy.refusalFor(NEEDS_WORLD, ConnectionMode.MENU);

    Assertions.assertTrue(refusal.orElseThrow().message().contains(NEEDS_WORLD.id()));
  }

  private ApiErrorCode refusalCode(Capability capability, ConnectionMode connectionMode) {
    return this.accessPolicy.refusalFor(capability, connectionMode).orElseThrow().code();
  }
}
