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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.Objects;
import java.util.Optional;

public final class AccessPolicy {

  private final CapabilityRegistry registry;

  public AccessPolicy(CapabilityRegistry registry) {
    this.registry = Objects.requireNonNull(registry, "registry");
  }

  public Optional<ApiError> refusalFor(Capability capability, ConnectionMode connectionMode) {
    return this.refusalFor(capability, connectionMode, SessionAccessScope.FULL);
  }

  public Optional<ApiError> refusalFor(
      Capability capability, ConnectionMode connectionMode, SessionAccessScope accessScope) {
    if (accessScope == SessionAccessScope.OBSERVING
        && !ToolkitCapability.OBSERVING.contains(capability)) {
      return Optional.of(
          ApiError.policyDenied(
              "This session may only read the client, so it cannot use " + capability.id() + "."));
    }

    if (this.registry.find(capability.id()).filter(capability::equals).isEmpty()) {
      return Optional.of(ApiError.capabilityUnavailable(capability.id()));
    }

    if (!capability.environment().satisfiedBy(connectionMode)) {
      return Optional.of(
          ApiError.policyDenied(
              "Capability "
                  + capability.id()
                  + " requires environment "
                  + capability.environment()
                  + ", current connection mode is "
                  + connectionMode
                  + "."));
    }

    if (capability.scope() != SubjectScope.SELF) {
      return Optional.of(
          ApiError.policyDenied("Only the SELF subject scope is available: " + capability.id()));
    }

    return Optional.empty();
  }
}
