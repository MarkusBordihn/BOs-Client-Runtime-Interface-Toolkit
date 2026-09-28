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
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientSession;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.SnapshotDiffer;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ExtensionHost;
import de.markusbordihn.clientruntimeinterfacetoolkit.extension.ToolkitExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiInspectionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreator;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaver;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.HttpEndpointHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileController;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunActionRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.CaptureFileWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceScreenshotSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.LogExcerptCollector;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitService;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public record ToolkitServices(
    CapabilityRegistry capabilityRegistry,
    RuntimeStateService runtimeStateService,
    LocalProfileService localProfileService,
    StatusService statusHandler,
    SessionLabelService sessionLabelService,
    CommandDispatcher commandDispatcher,
    CaptureSchedule captureSchedule,
    ClientTaskExecutor clientTaskExecutor,
    ScreenshotService screenshotService,
    GuiInspectionService guiInspectionService,
    EventDispatcher eventDispatcher,
    CompanionFeedService companionFeedService,
    WaitService waitService,
    RenderProfileService renderProfileService,
    Optional<ActionRuntime> actionRuntime,
    Metrics metrics,
    ContractCatalog contractCatalog,
    SessionSecretService sessionSecretService,
    OriginGrantService originGrantService,
    RunService runService,
    RecordingRegistry recordingRegistry,
    CoopClientSession coopClientSession,
    ExtensionHost extensionHost) {

  private static final String LOG_FILE = "logs/latest.log";

  public static ToolkitServices create(ToolkitConfig config, FrameSource frameSource) {
    return create(
        config,
        frameSource,
        null,
        null,
        null,
        toolkitConfig -> null,
        null,
        null,
        null,
        null,
        null,
        List.of());
  }

  public static ToolkitServices create(
      ToolkitConfig config,
      FrameSource frameSource,
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      EntityInspector entityInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory,
      GameCommandSender gameCommandSender,
      ClientShutdown clientShutdown,
      WorldCreator worldCreator,
      WorldLeaver worldLeaver,
      RenderProfileController renderProfileController,
      List<ToolkitExtension> extensions) {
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
    BooleanSupplier coopControlGranted = coopClientSession::controlGranted;
    StatusService statusHandler =
        new StatusService(
            capabilityRegistry,
            runtimeStateService,
            config,
            originGrantService,
            coopClientSession::grantState);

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
            config, clientTaskExecutor, runtimeStateService, frameSource, captureFileSink);
    GuiInspectionService guiInspectionService =
        new GuiInspectionService(config, clientTaskExecutor, runtimeStateService, screenInspector);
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
            screenInspector,
            blockInspector,
            clientTaskExecutor);

    EvidenceScreenshotSource screenshotSource =
        screenshotService.hasFrameSource() ? screenshotService::captureEvidenceImage : null;
    RunService runService =
        new RunService(
            config, runtimeStateService, evidenceWriter, screenshotSource, extensionHost);
    RecordingRegistry recordingRegistry =
        new RecordingRegistry(
            new ScreenshotOnlyProvider(screenshotSource, evidenceWriter),
            status ->
                publishNow(
                    eventDispatcher,
                    runtimeStateService,
                    EventName.RECORDING_STATE_CHANGED,
                    RecordingResponses.stateChanged(status)));
    extensionHost.installRecordingProviders(recordingRegistry);

    AccessPolicy accessPolicy = new AccessPolicy(capabilityRegistry);
    CommandDispatcher commandDispatcher =
        new CommandDispatcher(accessPolicy, new RunActionRecorder(runService));
    ContractCatalog contractCatalog = new ContractCatalog(commandDispatcher, capabilityRegistry);
    SessionSecretService sessionSecretService = new SessionSecretService();
    SessionLabelService sessionLabelService = new SessionLabelService();
    ToolkitCommands.registerSession(
        commandDispatcher,
        statusHandler,
        sessionLabelService,
        contractCatalog,
        sessionSecretService,
        originGrantService);
    ToolkitCommands.registerState(
        commandDispatcher,
        runtimeStateService,
        localProfileService,
        captureSchedule,
        accessPolicy,
        guiInspectionService,
        clientTaskExecutor,
        blockInspector,
        entityInspector);
    ToolkitCommands.registerObservation(
        commandDispatcher, screenshotService, eventDispatcher, companionFeedService);
    ToolkitCommands.registerVerification(
        commandDispatcher,
        config,
        waitService,
        accessPolicy,
        runtimeStateService,
        clientTaskExecutor,
        captureSchedule,
        screenInspector,
        blockInspector,
        runService);
    if (config.evidenceEnabled() && config.controlAccess() != ControlAccess.NONE) {
      ToolkitCommands.registerEvidence(commandDispatcher, runService, recordingRegistry);
    }

    Optional<ActionRuntime> actionRuntime =
        createActionRuntime(config, screenInspector, inputGatewayFactory, coopControlGranted);
    ToolkitCommands.registerActions(commandDispatcher, actionRuntime);
    RenderProfileService renderProfileService =
        new RenderProfileService(clientTaskExecutor, renderProfileController);
    if (config.controlAccess() != ControlAccess.NONE) {
      ToolkitCommands.registerControl(
          commandDispatcher,
          config,
          renderProfileService,
          clientTaskExecutor,
          clientShutdown,
          worldCreator,
          worldLeaver,
          runtimeStateService,
          gameCommandSender,
          coopControlGranted);
    }

    if (config.serverCooperation().accepted()) {
      ToolkitCommands.registerCoop(
          commandDispatcher, config, new CoopCommandService(coopClientSession));
    }

    Metrics metrics = new Metrics();
    if (config.diagnosticsEnabled()) {
      ToolkitCommands.registerDiagnostics(
          commandDispatcher,
          metrics,
          runtimeStateService,
          clientTaskExecutor,
          eventDispatcher,
          actionRuntime);
    }
    extensionHost.connect(commandDispatcher, runService::addNote);
    extensionHost.installCommands(commandDispatcher, capabilityRegistry);

    return new ToolkitServices(
        capabilityRegistry,
        runtimeStateService,
        localProfileService,
        statusHandler,
        sessionLabelService,
        commandDispatcher,
        captureSchedule,
        clientTaskExecutor,
        screenshotService,
        guiInspectionService,
        eventDispatcher,
        companionFeedService,
        waitService,
        renderProfileService,
        actionRuntime,
        metrics,
        contractCatalog,
        sessionSecretService,
        originGrantService,
        runService,
        recordingRegistry,
        coopClientSession,
        extensionHost);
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
      ScreenInspector screenInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory,
      BooleanSupplier coopControlGranted) {
    if (config.controlAccess() == ControlAccess.NONE) {
      return Optional.empty();
    }

    return Optional.of(
        new ActionRuntime(
            config, inputGatewayFactory.apply(config), screenInspector, coopControlGranted));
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

  private boolean captureDue(int connectedSessions) {
    return this.actionRuntime.map(ActionRuntime::awaitsPublication).orElse(false)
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
    List<ToolkitEvent> events = this.observedEvents(previous, published);
    this.eventDispatcher.publish(events);
    this.companionFeedService.publish(published);
    this.waitService.evaluate(published, events);
    this.runService.tick(published, events);
    this.localProfileService.update(profileSource);
    this.metrics.recordTick(this.metrics.nanoTime() - startedAtNanos);
  }

  public void sessionClosed(String sessionId) {
    this.actionRuntime.ifPresent(runtime -> runtime.sessionClosed(sessionId));
    this.renderProfileService.sessionClosed(sessionId);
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
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    this.clientTaskExecutor.expireOverdue();
    this.extensionHost.runClientTickHooks();
  }

  public void renderFrameStarting(float partialTick) {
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
    this.renderProfileService.stop();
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

  private List<ToolkitEvent> observedEvents(RuntimeSnapshot previous, RuntimeSnapshot published) {
    if (!this.eventDispatcher.hasSubscribers()
        && !this.waitService.hasPending()
        && !this.runService.hasActiveRun()) {
      return List.of();
    }

    return SnapshotDiffer.diff(previous, published);
  }
}
