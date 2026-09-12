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

package de.markusbordihn.clientruntimeinterfacetoolkit.runtime;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.List;

public final class ToolkitCapabilities {

  public static final Capability STATE_CLIENT =
      new Capability(
          "state.client",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final Capability STATE_PLAYER_SELF_BASIC =
      new Capability(
          "state.player.self.basic",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final Capability STATE_HOTBAR_SELF =
      new Capability(
          "state.hotbar.self",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final Capability STATE_PROFILE_SELF =
      new Capability(
          "state.profile.self",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final Capability STATE_SCREEN =
      new Capability(
          "state.screen",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final Capability CAPTURE_SCREENSHOT =
      new Capability(
          "capture.screenshot",
          "1.0",
          CapabilityStability.STABLE,
          RequiredEnvironment.ANY,
          SubjectScope.SELF);

  public static final List<Capability> ALL =
      List.of(
          STATE_CLIENT,
          STATE_PLAYER_SELF_BASIC,
          STATE_HOTBAR_SELF,
          STATE_PROFILE_SELF,
          STATE_SCREEN,
          CAPTURE_SCREENSHOT);

  private ToolkitCapabilities() {}
}
