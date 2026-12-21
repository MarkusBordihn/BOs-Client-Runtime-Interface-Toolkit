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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraCheckCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraKeyframeCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraMoveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraService;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.FakeCameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.CaptureStatsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineAwaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineCancelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelinePauseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineResumeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineService;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CapabilityDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionHost;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolkitAddonExtensionTest {

  private static final Contributor ADDON = Contributor.extension(Constants.MOD_ID);
  private static final Set<String> ADDON_COMMANDS =
      Set.of(
          CaptureStatsCommandHandler.CONTRACT.command(),
          CameraDetachCommandHandler.CONTRACT.command(),
          CameraPlayCommandHandler.CONTRACT.command(),
          CameraMoveCommandHandler.CONTRACT.command(),
          CameraCheckCommandHandler.CONTRACT.command(),
          CameraKeyframeCaptureCommandHandler.CONTRACT.command(),
          CameraReleaseCommandHandler.CONTRACT.command(),
          CameraStateCommandHandler.CONTRACT.command(),
          TimelineStartCommandHandler.CONTRACT.command(),
          TimelineCancelCommandHandler.CONTRACT.command(),
          TimelinePauseCommandHandler.CONTRACT.command(),
          TimelineResumeCommandHandler.CONTRACT.command(),
          TimelineStateCommandHandler.CONTRACT.command(),
          TimelineAwaitCommandHandler.CONTRACT.command());

  private final CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
  private final CommandDispatcher commandDispatcher =
      new CommandDispatcher(new AccessPolicy(this.capabilityRegistry));

  private void install() {
    new ExtensionHost(
            List.of(new ToolkitAddonExtension(new FakeCameraView())),
            ToolkitConfig.DEFAULT,
            new ClientTaskExecutor(),
            Path.of("config"))
        .installCommands(this.commandDispatcher, this.capabilityRegistry);
  }

  @Test
  @DisplayName("The core installs every command of the add-on under its prefix")
  void coreInstallsEveryCommandUnderThePrefix() {
    this.install();

    Set<String> installed =
        this.commandDispatcher.describe().stream()
            .filter(descriptor -> descriptor.contributor().equals(ADDON))
            .map(descriptor -> descriptor.contract().command())
            .collect(Collectors.toSet());

    Assertions.assertEquals(ADDON_COMMANDS, installed);
    Assertions.assertTrue(
        installed.stream()
            .allMatch(command -> command.startsWith(ToolkitAddonExtension.COMMAND_PREFIX + ".")));
  }

  @Test
  @DisplayName("The core lists every add-on capability with the add-on as contributor")
  void coreListsEveryCapability() {
    this.install();

    List<CapabilityDescriptor> described = this.capabilityRegistry.describe();

    for (Capability capability :
        List.of(
            CaptureStatsCommandHandler.CAPABILITY,
            CameraService.CAPABILITY,
            TimelineService.CAPABILITY)) {
      Assertions.assertTrue(
          described.contains(new CapabilityDescriptor(capability, ADDON)), capability.id());
    }
  }

  @Test
  @DisplayName("Every add-on command runs under one of the add-on capabilities")
  void everyCommandRunsUnderAnAddonCapability() {
    this.install();

    Set<String> addonCapabilities =
        Set.of(
            CaptureStatsCommandHandler.CAPABILITY.id(),
            CameraService.CAPABILITY.id(),
            TimelineService.CAPABILITY.id());
    for (CommandDescriptor descriptor : this.commandDispatcher.describe()) {
      Assertions.assertTrue(
          addonCapabilities.contains(descriptor.capability().id()),
          descriptor.contract().command());
    }
  }
}
