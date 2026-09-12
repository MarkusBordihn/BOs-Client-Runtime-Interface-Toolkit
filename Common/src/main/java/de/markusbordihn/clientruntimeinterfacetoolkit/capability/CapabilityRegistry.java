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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentSkipListMap;

public final class CapabilityRegistry {

  private final Map<String, Capability> capabilities = new ConcurrentSkipListMap<>();

  public void register(Capability capability) {
    Capability previous = this.capabilities.putIfAbsent(capability.id(), capability);
    if (previous != null) {
      throw new IllegalStateException("Capability is already registered: " + capability.id());
    }
  }

  public Optional<Capability> find(String id) {
    return Optional.ofNullable(this.capabilities.get(id));
  }

  public List<Capability> active(ConnectionMode connectionMode) {
    return this.capabilities.values().stream()
        .filter(capability -> capability.environment().satisfiedBy(connectionMode))
        .toList();
  }

  public Map<String, Capability> all() {
    return Collections.unmodifiableMap(new TreeMap<>(this.capabilities));
  }
}
