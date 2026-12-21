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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera.CameraView;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.CaptureStatsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsSettingsReader;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.capture.obs.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.capture.ObsSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineAwaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineCancelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelinePauseCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineResumeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineService;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.timeline.TimelineStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ClientTickHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionCommand;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RenderFrameHook;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.RunLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitLifecycleListener;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvider;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ToolkitAddonExtension implements ToolkitExtension {

  public static final String COMMAND_PREFIX = "addon";
  public static final String TIMELINE_DIRECTORY_NAME = "timelines";

  private final CameraService cameraService;
  private ExtensionContext boundContext;
  private ObsWebSocketProvider obsProvider;
  private TimelineService timelineService;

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
    return List.of(
        CaptureStatsCommandHandler.CAPABILITY,
        CameraService.CAPABILITY,
        TimelineService.CAPABILITY);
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
            CameraMoveCommandHandler.CONTRACT,
            new CameraMoveCommandHandler(this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraCheckCommandHandler.CONTRACT,
            new CameraCheckCommandHandler(this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraKeyframeCaptureCommandHandler.CONTRACT,
            new CameraKeyframeCaptureCommandHandler(
                this.cameraService, context.clientTaskExecutor())),
        new ExtensionCommand(
            CameraReleaseCommandHandler.CONTRACT,
            new CameraReleaseCommandHandler(this.cameraService)),
        new ExtensionCommand(
            CameraStateCommandHandler.CONTRACT, new CameraStateCommandHandler(this.cameraService)),
        new ExtensionCommand(
            TimelineStartCommandHandler.CONTRACT,
            new TimelineStartCommandHandler(
                this.timelineService(context),
                new TimelineParser(
                    context.configDirectory().resolve(TIMELINE_DIRECTORY_NAME),
                    context.config().waitMaxTimeoutMillis()))),
        new ExtensionCommand(
            TimelineCancelCommandHandler.CONTRACT,
            new TimelineCancelCommandHandler(this.timelineService(context))),
        new ExtensionCommand(
            TimelinePauseCommandHandler.CONTRACT,
            new TimelinePauseCommandHandler(this.timelineService(context))),
        new ExtensionCommand(
            TimelineResumeCommandHandler.CONTRACT,
            new TimelineResumeCommandHandler(this.timelineService(context))),
        new ExtensionCommand(
            TimelineStateCommandHandler.CONTRACT,
            new TimelineStateCommandHandler(this.timelineService(context))),
        new ExtensionCommand(
            TimelineAwaitCommandHandler.CONTRACT,
            new TimelineAwaitCommandHandler(
                this.timelineService(context), context.config().waitMaxTimeoutMillis())));
  }

  @Override
  public RunLifecycleListener runLifecycleListener(ExtensionContext context) {
    return this.hooks(context);
  }

  @Override
  public ToolkitLifecycleListener toolkitLifecycleListener(ExtensionContext context) {
    return this.hooks(context);
  }

  @Override
  public ClientTickHook clientTickHook(ExtensionContext context) {
    return this.hooks(context);
  }

  @Override
  public RenderFrameHook renderFrameHook(ExtensionContext context) {
    return this.cameraService.view();
  }

  @Override
  public List<RecordingProvider> recordingProviders(ExtensionContext context) {
    ObsWebSocketProvider provider = this.obsProvider(context);
    if (provider == null) {
      return List.of();
    }

    return List.of(provider);
  }

  private CameraThenTimelineHooks hooks(ExtensionContext context) {
    return new CameraThenTimelineHooks(this.cameraService, this.timelineService(context));
  }

  private synchronized ObsWebSocketProvider obsProvider(ExtensionContext context) {
    this.createSharedInstancesOnce(context);
    return this.obsProvider;
  }

  private synchronized TimelineService timelineService(ExtensionContext context) {
    this.createSharedInstancesOnce(context);
    return this.timelineService;
  }

  private void createSharedInstancesOnce(ExtensionContext context) {
    if (context == this.boundContext) {
      return;
    }

    this.boundContext = context;
    ObsSettings obsSettings = ObsSettingsReader.read(context.config());
    this.obsProvider =
        obsSettings == null
            ? null
            : ObsWebSocketProvider.create(
                obsSettings, context.configDirectory(), context.runNotes());
    this.timelineService =
        new TimelineService(
            context.commandRunner(), this.cameraService.view()::isWorldTicking, System::nanoTime);
  }

  // The core turns a hook off for good once it throws, and camera and timeline share this one.
  private record CameraThenTimelineHooks(CameraService camera, TimelineService timeline)
      implements ToolkitLifecycleListener, RunLifecycleListener, ClientTickHook {

    private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

    private static void isolated(String hook, Runnable call) {
      try {
        call.run();
      } catch (RuntimeException e) {
        log.error("The add-on {} failed:", hook, e);
      }
    }

    @Override
    public void clientTick() {
      isolated("camera tick", this.camera::clientTick);
      isolated("timeline tick", this.timeline::clientTick);
    }

    @Override
    public void sessionClosed(String sessionId) {
      isolated("camera session end", () -> this.camera.sessionClosed(sessionId));
      isolated("timeline session end", () -> this.timeline.sessionClosed(sessionId));
    }

    @Override
    public void toolkitStopping() {
      isolated("camera stop", this.camera::toolkitStopping);
      isolated("timeline stop", this.timeline::toolkitStopping);
    }

    @Override
    public void runBegun(RunDescriptor descriptor) {
      isolated("camera run begin", () -> this.camera.runBegun(descriptor));
      isolated("timeline run begin", () -> this.timeline.runBegun(descriptor));
    }

    @Override
    public void checkpointRecorded(RunDescriptor descriptor, RunCheckpoint checkpoint) {
      isolated("camera checkpoint", () -> this.camera.checkpointRecorded(descriptor, checkpoint));
      isolated(
          "timeline checkpoint", () -> this.timeline.checkpointRecorded(descriptor, checkpoint));
    }

    @Override
    public void runEnded(RunDescriptor descriptor, RunStatus status) {
      isolated("camera run end", () -> this.camera.runEnded(descriptor, status));
      isolated("timeline run end", () -> this.timeline.runEnded(descriptor, status));
    }
  }
}
