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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionRuntime;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CaptureFileSink;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionFeedService;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientSession;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PointerFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.ChatMessageQueue;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.SnapshotDiffer;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionHost;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiInspectionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.HttpEndpointHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingDisplayService;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.MultiplayerConsent;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunActionRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.CaptureFileWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceScreenshotSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.LogExcerptCollector;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitService;
import de.markusbordihn.clientruntimeinterfacetoolkit.window.GameWindowService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

public record ToolkitServices(
    CapabilityRegistry capabilityRegistry,
    RuntimeStateService runtimeStateService,
    LocalProfileService localProfileService,
    StatusService statusService,
    SessionLabelService sessionLabelService,
    CommandDispatcher commandDispatcher,
    CaptureSchedule captureSchedule,
    ClientTaskExecutor clientTaskExecutor,
    ScreenshotService screenshotService,
    GuiInspectionService guiInspectionService,
    EventDispatcher eventDispatcher,
    CompanionFeedService companionFeedService,
    WaitService waitService,
    RenderSettingsService renderSettingsService,
    ResourcePackService resourcePackService,
    GameWindowService gameWindowService,
    Optional<ActionRuntime> actionRuntime,
    Metrics metrics,
    ContractCatalog contractCatalog,
    SessionSecretService sessionSecretService,
    OriginGrantService originGrantService,
    RunService runService,
    RecordingRegistry recordingRegistry,
    RecordingDisplayService recordingDisplayService,
    CoopClientSession coopClientSession,
    MultiplayerConsent multiplayerConsent,
    ExtensionHost extensionHost,
    ChatMessageQueue chatMessageQueue) {

  private static final String LOG_FILE = "logs/latest.log";

  public static ToolkitServices create(ToolkitConfig config, FrameSource frameSource) {
    return create(config, PlatformBindings.framesOnly(frameSource), List.of());
  }

  public static ToolkitServices create(
      ToolkitConfig config, PlatformBindings platform, List<ToolkitExtension> extensions) {
    CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
    ToolkitCapability.forConfig(
            config.controlAccess(),
            config.diagnosticsEnabled(),
            config.evidenceEnabled(),
            config.serverCooperation().accepted())
        .forEach(capabilityRegistry::register);

    RuntimeStateService runtimeStateService = new RuntimeStateService();
    LocalProfileService localProfileService = new LocalProfileService();
    OriginGrantService originGrantService = new OriginGrantService();
    EventDispatcher eventDispatcher = new EventDispatcher(config.eventQueueCapacity());
    CoopClientSession coopClientSession =
        new CoopClientSession(
            capabilityRegistry,
            config.serverCooperation().accepted(),
            grantState ->
                publishNow(
                    eventDispatcher,
                    runtimeStateService,
                    EventName.COOPERATION_GRANT_CHANGED,
                    CoopResponses.grantState(grantState)));
    MultiplayerConsent multiplayerConsent =
        new MultiplayerConsent(
            capabilityRegistry,
            config.allowMultiplayerControl(),
            coopClientSession::controlGranted);
    BooleanSupplier multiplayerControlConsented = multiplayerConsent::controlConsented;
    StatusService statusService =
        new StatusService(
            capabilityRegistry,
            runtimeStateService,
            config,
            originGrantService,
            coopClientSession::grantState,
            multiplayerConsent::source);

    EvidenceWriter evidenceWriter =
        new EvidenceWriter(
            ConfigLoader.configDirectory().resolve(EvidenceWriter.DIRECTORY_NAME),
            Constants.GAME_DIR,
            new LogExcerptCollector(Constants.GAME_DIR.resolve(LOG_FILE)),
            config.evidenceKeepRuns());
    CaptureFileSink captureFileSink =
        config.evidenceEnabled()
            ? new CaptureFileWriter(evidenceWriter, HttpEndpointHandler.EVIDENCE_PATH_PREFIX)
            : null;

    ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
    ExtensionHost extensionHost =
        new ExtensionHost(extensions, config, clientTaskExecutor, ConfigLoader.configDirectory());
    extensionHost.warnAboutUnclaimedSettings(config);
    ScreenshotService screenshotService =
        new ScreenshotService(
            config,
            clientTaskExecutor,
            runtimeStateService,
            platform.frameSource(),
            captureFileSink);
    GuiInspectionService guiInspectionService =
        new GuiInspectionService(
            config, clientTaskExecutor, runtimeStateService, platform.screenInspector());
    CompanionFeedService companionFeedService =
        new CompanionFeedService(
            eventDispatcher, localProfileService::latest, config.companionFeedMaxRatePerSecond());
    CaptureSchedule captureSchedule = new CaptureSchedule();
    WaitService waitService =
        new WaitService(
            config,
            runtimeStateService,
            localProfileService,
            captureSchedule,
            new ClientInspectors(
                platform.screenInspector(), platform.blockInspector(), platform.entityInspector()),
            clientTaskExecutor,
            extensionHost::isDeclaredEvent);

    EvidenceScreenshotSource screenshotSource =
        screenshotService.hasFrameSource() ? screenshotService::captureEvidenceImage : null;
    RunService runService =
        new RunService(
            config, runtimeStateService, evidenceWriter, screenshotSource, extensionHost);
    RecordingDisplayService recordingDisplayService =
        new RecordingDisplayService(
            clientTaskExecutor,
            platform.recordingDisplayController(),
            config.recordingDisplayMode());
    RecordingRegistry recordingRegistry =
        new RecordingRegistry(
            new ScreenshotOnlyProvider(screenshotSource, evidenceWriter),
            status ->
                publishNow(
                    eventDispatcher,
                    runtimeStateService,
                    EventName.RECORDING_STATE_CHANGED,
                    RecordingResponses.stateChanged(status)),
            recordingDisplayService::release);
    extensionHost.installRecordingProviders(recordingRegistry);

    AccessPolicy accessPolicy = new AccessPolicy(capabilityRegistry);
    CommandDispatcher commandDispatcher =
        new CommandDispatcher(accessPolicy, new RunActionRecorder(runService));
    ContractCatalog contractCatalog =
        new ContractCatalog(
            commandDispatcher, capabilityRegistry, extensionHost.declaredEvents());
    SessionSecretService sessionSecretService = new SessionSecretService();
    SessionLabelService sessionLabelService = new SessionLabelService();
    Optional<ActionRuntime> actionRuntime =
        createActionRuntime(config, platform, multiplayerControlConsented);
    RenderSettingsService renderSettingsService =
        new RenderSettingsService(clientTaskExecutor, platform.renderSettingsController());
    ResourcePackService resourcePackService =
        new ResourcePackService(
            clientTaskExecutor, platform.resourcePackController(), multiplayerControlConsented);
    GameWindowService gameWindowService =
        new GameWindowService(clientTaskExecutor, platform.gameWindowController());
    Metrics metrics = new Metrics();
    ToolkitServices services =
        new ToolkitServices(
            capabilityRegistry,
            runtimeStateService,
            localProfileService,
            statusService,
            sessionLabelService,
            commandDispatcher,
            captureSchedule,
            clientTaskExecutor,
            screenshotService,
            guiInspectionService,
            eventDispatcher,
            companionFeedService,
            waitService,
            renderSettingsService,
            resourcePackService,
            gameWindowService,
            actionRuntime,
            metrics,
            contractCatalog,
            sessionSecretService,
            originGrantService,
            runService,
            recordingRegistry,
            recordingDisplayService,
            coopClientSession,
            multiplayerConsent,
            extensionHost,
            new ChatMessageQueue());
    new ToolkitCommands(services, config, platform, accessPolicy).register();
    extensionHost.connect(commandDispatcher, runService::addNote);
    extensionHost.installCommands(commandDispatcher, capabilityRegistry);
    extensionHost.connectEvents(services::listening);

    return services;
  }

  private static void publishNow(
      EventDispatcher eventDispatcher,
      RuntimeStateService runtimeStateService,
      EventName name,
      JsonObject data) {
    RuntimeSnapshot latest = runtimeStateService.latest();
    eventDispatcher.publish(
        List.of(new ToolkitEvent(name, latest.sequence(), latest.gameTick(), data, false)));
  }

  private static Optional<ActionRuntime> createActionRuntime(
      ToolkitConfig config,
      PlatformBindings platform,
      BooleanSupplier multiplayerControlConsented) {
    if (config.controlAccess() == ControlAccess.NONE) {
      return Optional.empty();
    }

    return Optional.of(
        new ActionRuntime(
            config,
            platform.inputGatewayFactory().apply(config),
            platform.screenInspector(),
            multiplayerControlConsented));
  }

  public CaptureDemand captureDemand(int connectedSessions) {
    if (!this.captureDue(connectedSessions)) {
      return CaptureDemand.NONE;
    }

    return new CaptureDemand(
        true,
        this.captureSchedule.inventoryDemanded(
            this.eventDispatcher.selectedEvents(), this.waitService.awaitedEvents()));
  }

  public PointerFrame pointerFrame() {
    return this.actionRuntime.map(ActionRuntime::pointerFrame).orElse(PointerFrame.NONE);
  }

  private boolean captureDue(int connectedSessions) {
    return this.actionRuntime.map(ActionRuntime::awaitsPublication).orElse(false)
        || this.clientTaskExecutor.holdsResults()
        || this.eventDispatcher.hasSubscribers()
        || this.companionFeedService.hasSubscribers()
        || this.waitService.hasPending()
        || this.runService.hasActiveRun()
        || this.captureSchedule.captureDue(
            connectedSessions, this.runtimeStateService.nanosSinceLastRead());
  }

  public void tick(RuntimeSnapshot snapshot, ProfileSource profileSource) {
    long startedAtNanos = this.metrics.nanoTime();
    RuntimeSnapshot previous = this.runtimeStateService.published();
    RuntimeSnapshot published =
        this.runtimeStateService.publish(
            this.actionRuntime
                .map(runtime -> runtime.applyVirtualCursor(snapshot))
                .orElse(snapshot));
    this.actionRuntime.ifPresent(runtime -> runtime.completePublished(published));
    this.clientTaskExecutor.releaseHeldResults();
    List<ToolkitEvent> events = this.observedEvents(previous, published);
    this.eventDispatcher.publish(events);
    this.companionFeedService.publish(published);
    this.waitService.evaluate(published, events);
    this.runService.tick(published, events);
    this.localProfileService.update(profileSource);
    this.metrics.recordTick(this.metrics.nanoTime() - startedAtNanos);
  }

  public void sessionClosed(String sessionId, int remainingSessions) {
    this.actionRuntime.ifPresent(runtime -> runtime.sessionClosed(sessionId));
    this.renderSettingsService.sessionClosed(sessionId);
    this.resourcePackService.sessionClosed(remainingSessions);
    this.gameWindowService.sessionClosed(sessionId);
    this.companionFeedService.sessionClosed(sessionId);
    this.eventDispatcher.sessionClosed(sessionId);
    this.waitService.sessionClosed(sessionId);
    this.recordingRegistry.sessionClosed(sessionId);
    this.runService.sessionClosed(sessionId);
    this.extensionHost.sessionClosed(sessionId);
    this.sessionLabelService.sessionClosed(sessionId);
  }

  public void drainClientTick() {
    this.actionRuntime.ifPresent(ActionRuntime::drain);
    this.waitService.expireOverdue();
    this.originGrantService.expireOverdue();
    this.clientTaskExecutor.releaseHeldResults();
    this.clientTaskExecutor.drainHoldingResults(ThreadAffinity.CLIENT_TICK);
    this.clientTaskExecutor.expireOverdue();
    this.extensionHost.runClientTickHooks();
  }

  public void renderFrameStarting(float partialTick) {
    this.actionRuntime.ifPresent(runtime -> runtime.renderFrame(partialTick));
    this.extensionHost.runRenderFrameHooks(partialTick);
  }

  public void renderFrameEnded() {
    this.extensionHost.runRenderFrameEndHooks();
  }

  public void drainRenderFrame() {
    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);
  }

  public ConnectionMode connectionMode() {
    return this.runtimeStateService.latest().connectionMode();
  }

  public void stop() {
    this.extensionHost.toolkitStopping();
    this.actionRuntime.ifPresent(ActionRuntime::stop);
    this.renderSettingsService.stop();
    this.resourcePackService.stop();
    this.gameWindowService.stop();
    this.waitService.stop();
    this.runService.stop();
    this.runtimeStateService.stop();
    this.companionFeedService.stop();
    this.eventDispatcher.stop();
    this.clientTaskExecutor.cancelAll();
    this.screenshotService.stop();
    this.guiInspectionService.stop();
    this.localProfileService.stop();
    this.originGrantService.clear();
    this.recordingRegistry.close();
  }

  public void chatMessageReceived(String text, boolean overlay) {
    if (this.listening()) {
      this.chatMessageQueue.offer(text, overlay);
    }
  }

  public boolean listening() {
    return this.eventDispatcher.hasSubscribers()
        || this.waitService.hasPending()
        || this.runService.hasActiveRun();
  }

  private List<ToolkitEvent> observedEvents(RuntimeSnapshot previous, RuntimeSnapshot published) {
    List<ToolkitEvent> extensionEvents =
        this.extensionHost.drainEvents(published.sequence(), published.gameTick());
    List<ToolkitEvent> chatEvents =
        this.chatMessageQueue.drain(published.sequence(), published.gameTick());
    if (!this.listening()) {
      return List.of();
    }

    List<ToolkitEvent> snapshotEvents = SnapshotDiffer.diff(previous, published);
    if (extensionEvents.isEmpty() && chatEvents.isEmpty()) {
      return snapshotEvents;
    }

    List<ToolkitEvent> events = new ArrayList<>(snapshotEvents);
    events.addAll(chatEvents);
    events.addAll(extensionEvents);
    return events;
  }
}
