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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.capability;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability.EXPERIMENTAL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilityStability.STABLE;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment.ANY;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment.WORLD;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability.Access.CONTROL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability.Access.OBSERVE;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SubjectScope;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// The order of the constants is the order the toolkit offers them in, observing ones first, so a
// session that reads the list top down sees what it may read before what it may drive.
public enum ToolkitCapability {
  STATE_CLIENT(OBSERVE),
  STATE_BUNDLE(OBSERVE),
  STATE_PLAYER_SELF_BASIC(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  STATE_HOTBAR_SELF(OBSERVE),
  STATE_INVENTORY_SELF(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  STATE_TARGET_SELF(OBSERVE, WORLD, STABLE, CapabilitySource.CLIENT, "1.1"),
  STATE_WORLD_BASIC(OBSERVE, WORLD, STABLE, CapabilitySource.CLIENT, "1.1"),
  STATE_PROFILE_SELF(OBSERVE),
  STATE_SCREEN(OBSERVE),
  STATE_GUI(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.2"),
  STATE_ITEM_MODEL(OBSERVE),
  STATE_RESOURCE_PACKS(OBSERVE),
  CAPTURE_SCREENSHOT(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.2"),
  EVENTS(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  COMPANION(OBSERVE),
  WAIT(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.3"),
  CONTRACT(OBSERVE),
  DIAGNOSTICS(OBSERVE),
  SESSION(OBSERVE),
  BROWSER(OBSERVE),
  ASSERT(OBSERVE, ANY, STABLE, CapabilitySource.CLIENT, "1.3"),
  STATE_SERVER_PLAYER(OBSERVE, WORLD, STABLE, CapabilitySource.SERVER, "1.1"),
  STATE_BLOCK(OBSERVE, WORLD, STABLE, CapabilitySource.SERVER),
  STATE_ENTITIES(OBSERVE, WORLD, STABLE, CapabilitySource.SERVER, "1.1"),
  INPUT_KEY(CONTROL, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  INPUT_TEXT(CONTROL),
  INPUT_MOUSE(CONTROL, ANY, STABLE, CapabilitySource.CLIENT, "1.2"),
  CAMERA_LOOK(CONTROL),
  CONTROL_PLAYER(CONTROL, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  CONTROL_HOTBAR(CONTROL),
  GUI_INTERACT(CONTROL, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  CONTROL_RELEASE(CONTROL),
  COMMAND_RUN(CONTROL, WORLD, EXPERIMENTAL),
  RENDER_PROFILE(CONTROL, ANY, EXPERIMENTAL, CapabilitySource.CLIENT, "1.3"),
  RESOURCE_PACKS(CONTROL, ANY, EXPERIMENTAL),
  WINDOW(CONTROL, ANY, EXPERIMENTAL),
  RUN(CONTROL),
  RECORDING(CONTROL),
  CLIENT_LIFECYCLE(CONTROL, ANY, STABLE, CapabilitySource.CLIENT, "1.1"),
  COOP_CONTROL(CONTROL, WORLD, STABLE, CapabilitySource.SERVER),
  WORLD_SETUP(CONTROL, WORLD, STABLE, CapabilitySource.SERVER, "1.2");

  public static final List<Capability> OBSERVING = offeredFor(OBSERVE);
  public static final List<Capability> ALL =
      Arrays.stream(values()).map(ToolkitCapability::capability).toList();
  public static final List<String> SERVER_GRANTED =
      ALL.stream()
          .filter(capability -> capability.source() == CapabilitySource.SERVER)
          .map(Capability::id)
          .toList();
  private static final String INITIAL_VERSION = "1.0";
  private final Access access;
  private final Capability capability;

  ToolkitCapability(Access access) {
    this(access, ANY, STABLE, CapabilitySource.CLIENT);
  }

  ToolkitCapability(Access access, RequiredEnvironment environment) {
    this(access, environment, STABLE, CapabilitySource.CLIENT);
  }

  ToolkitCapability(Access access, RequiredEnvironment environment, CapabilityStability stability) {
    this(access, environment, stability, CapabilitySource.CLIENT);
  }

  ToolkitCapability(
      Access access,
      RequiredEnvironment environment,
      CapabilityStability stability,
      CapabilitySource source) {
    this(access, environment, stability, source, INITIAL_VERSION);
  }

  ToolkitCapability(
      Access access,
      RequiredEnvironment environment,
      CapabilityStability stability,
      CapabilitySource source,
      String version) {
    this.access = access;
    this.capability =
        new Capability(
            this.name().toLowerCase(Locale.ROOT).replace('_', '.'),
            version,
            stability,
            environment,
            SubjectScope.SELF,
            source);
  }

  public static List<Capability> forConfig(
      ControlAccess controlAccess,
      boolean diagnosticsEnabled,
      boolean evidenceEnabled,
      boolean cooperationAccepted) {
    List<Capability> offered = controlAccess == ControlAccess.NONE ? OBSERVING : ALL;

    return offered.stream()
        .filter(capability -> diagnosticsEnabled || capability != DIAGNOSTICS.capability)
        .filter(capability -> evidenceEnabled || !recordsEvidence(capability))
        .filter(capability -> cooperationAccepted || capability.source() == CapabilitySource.CLIENT)
        .toList();
  }

  private static boolean recordsEvidence(Capability capability) {
    return capability == RUN.capability || capability == RECORDING.capability;
  }

  private static List<Capability> offeredFor(Access access) {
    return Arrays.stream(values())
        .filter(candidate -> candidate.access == access)
        .map(ToolkitCapability::capability)
        .toList();
  }

  public Capability capability() {
    return this.capability;
  }

  enum Access {
    OBSERVE,
    CONTROL
  }
}
