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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.gametest;

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraCheckCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraKeyframeCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraMoveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraService;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraShot;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.CaptureStatsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraOffsetSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraSightBlock;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionHost;
import de.markusbordihn.clientruntimeinterfacetoolkit.gametest.GameTestHelpers;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ExtensionTestHelper {

  private static final Contributor ADDON = Contributor.extension(Constants.MOD_ID);
  private static final List<Capability> ADDON_CAPABILITIES =
      List.of(
          CaptureStatsCommandHandler.CAPABILITY,
          CameraService.CAPABILITY,
          TimelineService.CAPABILITY);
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
          TimelineAwaitCommandHandler.CONTRACT.command(),
          TimelineCancelCommandHandler.CONTRACT.command(),
          TimelinePauseCommandHandler.CONTRACT.command(),
          TimelineResumeCommandHandler.CONTRACT.command(),
          TimelineStateCommandHandler.CONTRACT.command());

  private ExtensionTestHelper() {}

  public static void extensionInstallsEveryCommandAndCapability(GameTestHelper helper) {
    CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
    CommandDispatcher commandDispatcher =
        new CommandDispatcher(new AccessPolicy(capabilityRegistry));
    new ExtensionHost(
            List.of(new ToolkitAddonExtension(new DedicatedServerCameraView())),
            ToolkitConfig.DEFAULT,
            new ClientTaskExecutor(),
            Path.of("config"))
        .installCommands(commandDispatcher, capabilityRegistry);

    List<CommandDescriptor> installed = commandDispatcher.describe();
    GameTestHelpers.assertEquals(
        helper,
        "The core installed another set of add-on commands",
        ADDON_COMMANDS,
        installed.stream()
            .filter(descriptor -> descriptor.contributor().equals(ADDON))
            .map(descriptor -> descriptor.contract().command())
            .collect(Collectors.toSet()));
    Set<String> capabilityIds =
        ADDON_CAPABILITIES.stream().map(Capability::id).collect(Collectors.toSet());
    for (CommandDescriptor descriptor : installed) {
      GameTestHelpers.assertTrue(
          helper,
          descriptor.contract().command() + " runs under a capability of another contributor",
          capabilityIds.contains(descriptor.capability().id()));
    }
    List<CapabilityDescriptor> described = capabilityRegistry.describe();
    for (Capability capability : ADDON_CAPABILITIES) {
      GameTestHelpers.assertTrue(
          helper,
          "The core does not list the add-on capability " + capability.id(),
          described.contains(new CapabilityDescriptor(capability, ADDON)));
    }
    helper.succeed();
  }

  private static final class DedicatedServerCameraView implements CameraView {

    private static final String NO_CLIENT = "A dedicated server has no client camera.";

    @Override
    public void showOnClientThread(CameraShot shot, List<PositionSnapshot> requiredPositions) {
      throw new UnsupportedOperationException(NO_CLIENT);
    }

    @Override
    public void release() {}

    @Override
    public CameraShot shot() {
      return null;
    }

    @Override
    public boolean isWorldTicking() {
      return true;
    }

    @Override
    public CameraKeyframe captureOnClientThread() {
      throw new UnsupportedOperationException(NO_CLIENT);
    }

    @Override
    public List<CameraSightBlock> blocksBetweenOnClientThread(
        PositionSnapshot eye, PositionSnapshot target) {
      throw new UnsupportedOperationException(NO_CLIENT);
    }

    @Override
    public Optional<PositionSnapshot> locate(CameraEntityTarget target, float partialTick) {
      return Optional.empty();
    }

    @Override
    public Optional<Float> yawDegrees(CameraEntityTarget target, CameraOffsetSpace space) {
      return Optional.empty();
    }

    @Override
    public PositionSnapshot unblockedEye(PositionSnapshot anchor, PositionSnapshot eye) {
      return eye;
    }

    @Override
    public CompletableFuture<UUID> findEntityTagged(String tag) {
      return CompletableFuture.failedFuture(new UnsupportedOperationException(NO_CLIENT));
    }

    @Override
    public void renderFrameStarting(float partialTick) {}
  }
}
