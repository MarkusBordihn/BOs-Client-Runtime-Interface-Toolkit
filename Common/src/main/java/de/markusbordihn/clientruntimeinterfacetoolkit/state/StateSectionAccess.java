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

package de.markusbordihn.clientruntimeinterfacetoolkit.state;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class StateSectionAccess {

  private static final Map<StateSection, Capability> SECTION_CAPABILITIES =
      Map.of(
          StateSection.PLAYER, ToolkitCapability.STATE_PLAYER_SELF_BASIC.capability(),
          StateSection.HOTBAR, ToolkitCapability.STATE_HOTBAR_SELF.capability(),
          StateSection.INVENTORY, ToolkitCapability.STATE_INVENTORY_SELF.capability(),
          StateSection.TARGET, ToolkitCapability.STATE_TARGET_SELF.capability(),
          StateSection.WORLD, ToolkitCapability.STATE_WORLD_BASIC.capability(),
          StateSection.SCREEN, ToolkitCapability.STATE_SCREEN.capability(),
          StateSection.PROFILE, ToolkitCapability.STATE_PROFILE_SELF.capability());

  private StateSectionAccess() {}

  public static Capability capabilityFor(StateSection section) {
    return SECTION_CAPABILITIES.get(section);
  }

  public static Optional<ApiError> refusalFor(
      Set<StateSection> sections, AccessPolicy accessPolicy, ConnectionMode connectionMode) {
    for (StateSection section : sections) {
      Optional<ApiError> refusal =
          accessPolicy.refusalFor(SECTION_CAPABILITIES.get(section), connectionMode);
      if (refusal.isPresent()) {
        return refusal;
      }
    }

    return Optional.empty();
  }
}
