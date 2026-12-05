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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

public final class CapabilityRegistry {

  private final Map<String, Capability> capabilities = new ConcurrentSkipListMap<>();
  private final Map<String, Contributor> contributors = new ConcurrentHashMap<>();
  private final Set<String> grantedServerCapabilities = ConcurrentHashMap.newKeySet();
  private final Set<String> consentedServerCapabilities = ConcurrentHashMap.newKeySet();

  public void register(Capability capability) {
    this.register(capability, Contributor.CORE);
  }

  public void register(Capability capability, Contributor contributor) {
    Objects.requireNonNull(contributor, "contributor");
    Capability previous = this.capabilities.putIfAbsent(capability.id(), capability);
    if (previous != null) {
      throw new IllegalStateException("Capability is already registered: " + capability.id());
    }

    this.contributors.put(capability.id(), contributor);
  }

  public List<CapabilityDescriptor> describe() {
    return this.capabilities.values().stream()
        .map(
            capability ->
                new CapabilityDescriptor(
                    capability, this.contributors.getOrDefault(capability.id(), Contributor.CORE)))
        .toList();
  }

  public Optional<Capability> find(String id) {
    return Optional.ofNullable(this.capabilities.get(id));
  }

  public List<String> grantServerCapabilities(Collection<String> ids) {
    List<String> activated = this.serverSourced(ids);
    this.grantedServerCapabilities.clear();
    this.grantedServerCapabilities.addAll(activated);

    return activated;
  }

  public void revokeServerCapabilities() {
    this.grantedServerCapabilities.clear();
  }

  public List<String> grantConsentedCapabilities(Collection<String> ids) {
    List<String> activated = this.serverSourced(ids);
    this.consentedServerCapabilities.clear();
    this.consentedServerCapabilities.addAll(activated);

    return activated;
  }

  public void revokeConsentedCapabilities() {
    this.consentedServerCapabilities.clear();
  }

  private List<String> serverSourced(Collection<String> ids) {
    return ids.stream()
        .distinct()
        .filter(
            id ->
                this.find(id)
                    .filter(capability -> capability.source() == CapabilitySource.SERVER)
                    .isPresent())
        .toList();
  }

  public boolean isActive(Capability capability) {
    Capability registered = this.capabilities.get(capability.id());
    if (registered == null || !registered.equals(capability)) {
      return false;
    }

    return registered.source() == CapabilitySource.CLIENT
        || this.grantedServerCapabilities.contains(registered.id())
        || this.consentedServerCapabilities.contains(registered.id());
  }

  public List<Capability> active(ConnectionMode connectionMode) {
    return this.capabilities.values().stream()
        .filter(this::isActive)
        .filter(capability -> capability.environment().satisfiedBy(connectionMode))
        .toList();
  }

  public Map<String, Capability> all() {
    return Collections.unmodifiableMap(new TreeMap<>(this.capabilities));
  }
}
