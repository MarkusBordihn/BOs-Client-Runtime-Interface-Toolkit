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

import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraDetachCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraKeyframeCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraPlayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraReleaseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraService;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.CaptureStatsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsSettingsReader;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.replaymod.ReplayModBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.replaymod.ReplayModProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ClientTickHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionCommand;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RenderFrameHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class ToolkitAddonExtension implements ToolkitExtension {

  public static final String COMMAND_PREFIX = "addon";

  private final CameraService cameraService;
  private ExtensionContext obsContext;
  private ObsWebSocketProvider obsProvider;

  public ToolkitAddonExtension(CameraView cameraView) {
    this.cameraService = new CameraService(cameraView);
  }

  @Override
  public String modId() {
    return Constants.MOD_ID;
  }

  @Override
  public String commandPrefix() {
    return COMMAND_PREFIX;
  }

  @Override
  public Set<String> claimedConfigKeys() {
    return Arrays.stream(ObsConfigKey.values())
        .map(ObsConfigKey::wireName)
        .collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public List<Capability> capabilities(ExtensionContext context) {
    return List.of(CaptureStatsCommandHandler.CAPABILITY, CameraService.CAPABILITY);
  }

  @Override
  public List<ExtensionCommand> commands(ExtensionContext context) {
    return List.of(
        new ExtensionCommand(
            CaptureStatsCommandHandler.CONTRACT,
            new CaptureStatsCommandHandler(this.obsProvider(context))),
        new ExtensionCommand(
            CameraDetachCommandHandler.CONTRACT,
            new CameraDetachCommandHandler(this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraPlayCommandHandler.CONTRACT,
            new CameraPlayCommandHandler(this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraKeyframeCaptureCommandHandler.CONTRACT,
            new CameraKeyframeCaptureCommandHandler(
                this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraReleaseCommandHandler.CONTRACT,
            new CameraReleaseCommandHandler(this.cameraService)),
        new ExtensionCommand(
            CameraStateCommandHandler.CONTRACT, new CameraStateCommandHandler(this.cameraService)));
  }

  @Override
  public RunLifecycleListener runLifecycleListener(ExtensionContext context) {
    return this.cameraService;
  }

  @Override
  public ToolkitLifecycleListener toolkitLifecycleListener(ExtensionContext context) {
    return this.cameraService;
  }

  @Override
  public ClientTickHook clientTickHook(ExtensionContext context) {
    return this.cameraService;
  }

  @Override
  public RenderFrameHook renderFrameHook(ExtensionContext context) {
    return this.cameraService.view();
  }

  @Override
  public List<RecordingProvider> recordingProviders(ExtensionContext context) {
    List<RecordingProvider> providers = new ArrayList<>();
    ObsWebSocketProvider provider = this.obsProvider(context);
    if (provider != null) {
      providers.add(provider);
    }
    providers.add(
        new ReplayModProvider(
            ReplayModBridge.discover().orElse(null), context.clientTaskExecutor()));

    return providers;
  }

  // The core asks for providers and commands separately, both must share one OBS connection.
  private synchronized ObsWebSocketProvider obsProvider(ExtensionContext context) {
    if (context != this.obsContext) {
      this.obsContext = context;
      ObsSettings obsSettings = ObsSettingsReader.read(context.config());
      this.obsProvider =
          obsSettings == null
              ? null
              : ObsWebSocketProvider.create(
                  obsSettings, context.configDirectory(), context.runNotes());
    }

    return this.obsProvider;
  }
}
