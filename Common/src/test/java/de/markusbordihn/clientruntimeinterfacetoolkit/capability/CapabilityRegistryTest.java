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

package de.markusbordihn.clientruntimeinterfacetoolkit.capability;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CapabilityRegistryTest {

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
  private static final Capability NEEDS_SINGLEPLAYER =
      new Capability(
          "world.command",
          "1.0",
          CapabilityStability.EXPERIMENTAL,
          RequiredEnvironment.SINGLEPLAYER,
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

  @Test
  @DisplayName("Registered capability is found by its id")
  void registeredCapabilityIsFound() {
    this.registry.register(ALWAYS_AVAILABLE);

    Assertions.assertEquals(ALWAYS_AVAILABLE, this.registry.find("state.client").orElseThrow());
    Assertions.assertTrue(this.registry.find("state.unknown").isEmpty());
  }

  @Test
  @DisplayName("Registering the same id twice is refused")
  void duplicateRegistrationIsRefused() {
    this.registry.register(ALWAYS_AVAILABLE);

    Assertions.assertThrows(
        IllegalStateException.class, () -> this.registry.register(ALWAYS_AVAILABLE));
  }

  @Test
  @DisplayName("Active capabilities depend on the connection mode")
  void activeCapabilitiesDependOnConnectionMode() {
    this.registry.register(ALWAYS_AVAILABLE);
    this.registry.register(NEEDS_WORLD);
    this.registry.register(NEEDS_SINGLEPLAYER);

    Assertions.assertEquals(List.of(ALWAYS_AVAILABLE), this.registry.active(ConnectionMode.MENU));
    Assertions.assertEquals(
        List.of(ALWAYS_AVAILABLE, NEEDS_WORLD), this.registry.active(ConnectionMode.MULTIPLAYER));
    Assertions.assertEquals(
        List.of(ALWAYS_AVAILABLE, NEEDS_SINGLEPLAYER, NEEDS_WORLD),
        this.registry.active(ConnectionMode.SINGLEPLAYER));
  }

  @Test
  @DisplayName("Capability listing is sorted by id and immutable")
  void capabilityListingIsSortedAndImmutable() {
    this.registry.register(NEEDS_WORLD);
    this.registry.register(ALWAYS_AVAILABLE);

    Assertions.assertEquals(
        List.of("state.client", "world.query"), List.copyOf(this.registry.all().keySet()));
    Assertions.assertThrows(
        UnsupportedOperationException.class,
        () -> this.registry.all().put("other", ALWAYS_AVAILABLE));
  }

  @Test
  @DisplayName("Capability version must be major.minor")
  void capabilityVersionMustBeMajorMinor() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            new Capability(
                "state.client",
                "1",
                CapabilityStability.STABLE,
                RequiredEnvironment.ANY,
                SubjectScope.SELF,
                CapabilitySource.CLIENT));
  }

  @Test
  @DisplayName("A server capability stays inactive until the server grants it")
  void serverCapabilityNeedsAGrant() {
    this.registry.register(SERVER_GRANTED);

    Assertions.assertFalse(this.registry.isActive(SERVER_GRANTED));
    Assertions.assertEquals(
        List.of("coop.control"), this.registry.grantServerCapabilities(List.of("coop.control")));
    Assertions.assertTrue(this.registry.isActive(SERVER_GRANTED));
    Assertions.assertEquals(
        List.of(SERVER_GRANTED), this.registry.active(ConnectionMode.MULTIPLAYER));
  }

  @Test
  @DisplayName("Revoking ends every server grant")
  void revokingEndsEveryServerGrant() {
    this.registry.register(SERVER_GRANTED);
    this.registry.grantServerCapabilities(List.of("coop.control"));

    this.registry.revokeServerCapabilities();

    Assertions.assertFalse(this.registry.isActive(SERVER_GRANTED));
  }

  @Test
  @DisplayName("A grant covers neither an unknown nor a client capability")
  void grantCoversOnlyRegisteredServerCapabilities() {
    this.registry.register(SERVER_GRANTED);
    this.registry.register(ALWAYS_AVAILABLE);

    Assertions.assertEquals(
        List.of("coop.control"),
        this.registry.grantServerCapabilities(
            List.of("coop.control", "coop.unknown", "state.client")));
  }

  @Test
  @DisplayName("A later grant replaces the previous one")
  void laterGrantReplacesThePreviousOne() {
    this.registry.register(SERVER_GRANTED);
    this.registry.grantServerCapabilities(List.of("coop.control"));

    this.registry.grantServerCapabilities(List.of());

    Assertions.assertFalse(this.registry.isActive(SERVER_GRANTED));
  }
}
