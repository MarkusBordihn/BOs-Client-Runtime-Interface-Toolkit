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

import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ProfileStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;

public record ToolkitServices(
    CapabilityRegistry capabilityRegistry,
    RuntimeStateService runtimeStateService,
    LocalProfileService localProfileService,
    StatusHandler statusHandler,
    CommandDispatcher commandDispatcher,
    CaptureSchedule captureSchedule) {

  public static ToolkitServices create() {
    CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
    ToolkitCapabilities.ALL.forEach(capabilityRegistry::register);

    RuntimeStateService runtimeStateService = new RuntimeStateService();
    LocalProfileService localProfileService = new LocalProfileService();
    StatusHandler statusHandler = new StatusHandler(capabilityRegistry, runtimeStateService);

    CommandDispatcher commandDispatcher =
        new CommandDispatcher(new AccessPolicy(capabilityRegistry));
    commandDispatcher.register(
        StatusCommandHandler.COMMAND, new StatusCommandHandler(statusHandler));
    commandDispatcher.register(
        PlayerStateCommandHandler.COMMAND, new PlayerStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        HotbarStateCommandHandler.COMMAND, new HotbarStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        ProfileStateCommandHandler.COMMAND, new ProfileStateCommandHandler(localProfileService));

    return new ToolkitServices(
        capabilityRegistry,
        runtimeStateService,
        localProfileService,
        statusHandler,
        commandDispatcher,
        new CaptureSchedule());
  }

  public boolean captureDue(int connectedSessions) {
    return this.captureSchedule.captureDue(
        connectedSessions, this.runtimeStateService.nanosSinceLastRead());
  }

  public void tick(RuntimeSnapshot snapshot, ProfileSource profileSource) {
    this.runtimeStateService.publish(snapshot);
    this.localProfileService.update(profileSource);
  }

  public ConnectionMode connectionMode() {
    return this.runtimeStateService.latest().connectionMode();
  }

  public void stop() {
    this.localProfileService.stop();
  }
}
