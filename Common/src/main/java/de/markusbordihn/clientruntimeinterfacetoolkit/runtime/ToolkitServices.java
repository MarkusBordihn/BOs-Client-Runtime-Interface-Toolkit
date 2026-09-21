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
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionRuntime;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CaptureFileSink;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionFeedService;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.config.ConfigLoader;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopClientSession;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTeleportCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.SnapshotDiffer;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandGrants;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiInspectionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.netty.HttpEndpointHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ObsWebSocketProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvidersCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStopCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ReplayModProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.replaymod.ReplayModBridge;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileController;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ProfileStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunActionRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.CaptureFileWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceScreenshotSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.LogExcerptCollector;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitService;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

public record ToolkitServices(
    CapabilityRegistry capabilityRegistry,
    RuntimeStateService runtimeStateService,
    LocalProfileService localProfileService,
    StatusHandler statusHandler,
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
    CoopClientSession coopClientSession) {

  private static final String LOG_FILE = "logs/latest.log";

  private static final List<ControlCommand> CONTROL_COMMANDS =
      List.of(
          new ControlCommand(
              CommandContracts.INPUT_KEY,
              ToolkitCapability.INPUT_KEY.capability(),
              ActionParser::keyInput),
          new ControlCommand(
              CommandContracts.INPUT_TEXT,
              ToolkitCapability.INPUT_TEXT.capability(),
              ActionParser::textInput),
          new ControlCommand(
              CommandContracts.INPUT_MOUSE_MOVE,
              ToolkitCapability.INPUT_MOUSE.capability(),
              ActionParser::mouseMove),
          new ControlCommand(
              CommandContracts.INPUT_MOUSE_BUTTON,
              ToolkitCapability.INPUT_MOUSE.capability(),
              ActionParser::mouseButton),
          new ControlCommand(
              CommandContracts.INPUT_MOUSE_SCROLL,
              ToolkitCapability.INPUT_MOUSE.capability(),
              ActionParser::mouseScroll),
          new ControlCommand(
              CommandContracts.CAMERA_LOOK,
              ToolkitCapability.CAMERA_LOOK.capability(),
              ActionParser::cameraLook),
          new ControlCommand(
              CommandContracts.CONTROL_PLAYER_MOVE,
              ToolkitCapability.CONTROL_PLAYER.capability(),
              ActionParser::playerMove),
          new ControlCommand(
              CommandContracts.CONTROL_HOTBAR_SELECT,
              ToolkitCapability.CONTROL_HOTBAR.capability(),
              ActionParser::hotbarSelect),
          new ControlCommand(
              CommandContracts.GUI_CLICK,
              ToolkitCapability.GUI_INTERACT.capability(),
              ActionParser::guiClick),
          new ControlCommand(
              CommandContracts.GUI_HOVER,
              ToolkitCapability.GUI_INTERACT.capability(),
              ActionParser::guiHover),
          new ControlCommand(
              CommandContracts.GUI_TYPE,
              ToolkitCapability.GUI_INTERACT.capability(),
              ActionParser::guiType),
          new ControlCommand(
              CommandContracts.GUI_CLOSE,
              ToolkitCapability.GUI_INTERACT.capability(),
              ActionParser::guiClose),
          new ControlCommand(
              CommandContracts.CONTROL_RELEASE_ALL,
              ToolkitCapability.CONTROL_RELEASE.capability(),
              ActionParser::releaseAll));

  public static ToolkitServices create(ToolkitConfig config, FrameSource frameSource) {
    return create(config, frameSource, null, toolkitConfig -> null, null, null, null);
  }

  public static ToolkitServices create(
      ToolkitConfig config,
      FrameSource frameSource,
      ScreenInspector screenInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory,
      GameCommandSender gameCommandSender,
      ClientShutdown clientShutdown,
      RenderProfileController renderProfileController) {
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
                eventDispatcher.publish(
                    List.of(
                        new ToolkitEvent(
                            EventName.COOPERATION_GRANT_CHANGED,
                            runtimeStateService.latest().sequence(),
                            runtimeStateService.latest().gameTick(),
                            CoopResponses.grantState(grantState),
                            false))));
    BooleanSupplier coopControlGranted = coopClientSession::controlGranted;
    StatusHandler statusHandler =
        new StatusHandler(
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
            clientTaskExecutor);

    EvidenceScreenshotSource screenshotSource =
        screenshotService.hasFrameSource() ? screenshotService::captureEvidenceImage : null;
    RunService runService =
        new RunService(config, runtimeStateService, evidenceWriter, screenshotSource);
    RecordingRegistry recordingRegistry =
        new RecordingRegistry(new ScreenshotOnlyProvider(screenshotSource, evidenceWriter));
    recordingRegistry.register(
        new ReplayModProvider(ReplayModBridge.discover(), clientTaskExecutor));
    ObsWebSocketProvider obsWebSocketProvider = ObsWebSocketProvider.createIfConfigured(config);
    if (obsWebSocketProvider != null) {
      recordingRegistry.register(obsWebSocketProvider);
    }

    AccessPolicy accessPolicy = new AccessPolicy(capabilityRegistry);
    CommandDispatcher commandDispatcher =
        new CommandDispatcher(accessPolicy, new RunActionRecorder(runService));
    ContractCatalog contractCatalog = new ContractCatalog(commandDispatcher, capabilityRegistry);
    SessionSecretService sessionSecretService = new SessionSecretService();
    commandDispatcher.register(CommandContracts.STATUS, new StatusCommandHandler(statusHandler));
    commandDispatcher.register(
        CommandContracts.CONTRACT, new ContractCommandHandler(contractCatalog));
    commandDispatcher.register(
        CommandContracts.SESSION_ROTATE, new SessionRotateCommandHandler(sessionSecretService));
    commandDispatcher.register(
        CommandContracts.BROWSER_PAIR, new BrowserPairCommandHandler(originGrantService));
    commandDispatcher.register(
        CommandContracts.BROWSER_REVOKE, new BrowserRevokeCommandHandler(originGrantService));
    commandDispatcher.register(
        CommandContracts.STATE_BUNDLE,
        new BundledStateCommandHandler(
            runtimeStateService, localProfileService, captureSchedule, accessPolicy));
    commandDispatcher.register(
        CommandContracts.STATE_PLAYER, new PlayerStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_HOTBAR, new HotbarStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_INVENTORY,
        new InventoryStateCommandHandler(runtimeStateService, captureSchedule));
    commandDispatcher.register(
        CommandContracts.STATE_TARGET, new TargetStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_WORLD, new WorldStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_PROFILE, new ProfileStateCommandHandler(localProfileService));
    commandDispatcher.register(
        CommandContracts.STATE_SCREEN, new ScreenStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_GUI, new GuiStateCommandHandler(guiInspectionService));
    commandDispatcher.register(
        CommandContracts.CAPTURE_SCREENSHOT, new ScreenshotCommandHandler(screenshotService));
    commandDispatcher.register(
        CommandContracts.EVENTS_SUBSCRIBE, new EventSubscribeCommandHandler(eventDispatcher));
    commandDispatcher.register(
        CommandContracts.EVENTS_UNSUBSCRIBE, new EventUnsubscribeCommandHandler(eventDispatcher));
    commandDispatcher.register(
        CommandContracts.COMPANION_SUBSCRIBE,
        new CompanionSubscribeCommandHandler(companionFeedService, eventDispatcher));
    commandDispatcher.register(
        CommandContracts.COMPANION_UNSUBSCRIBE,
        new CompanionUnsubscribeCommandHandler(companionFeedService));
    commandDispatcher.register(
        CommandContracts.WAIT_UNTIL, new WaitCommandHandler(waitService, accessPolicy));
    commandDispatcher.register(
        CommandContracts.ASSERT_STATE,
        new AssertStateCommandHandler(
            new AssertionService(
                config,
                runtimeStateService,
                clientTaskExecutor,
                captureSchedule,
                screenInspector,
                runService)));
    if (config.evidenceEnabled() && config.controlAccess() != ControlAccess.NONE) {
      commandDispatcher.register(
          CommandContracts.RUN_BEGIN, new RunBeginCommandHandler(runService));
      commandDispatcher.register(
          CommandContracts.RUN_CHECKPOINT, new RunCheckpointCommandHandler(runService));
      commandDispatcher.register(CommandContracts.RUN_END, new RunEndCommandHandler(runService));
      commandDispatcher.register(
          CommandContracts.RECORDING_START,
          new RecordingStartCommandHandler(recordingRegistry, runService));
      commandDispatcher.register(
          CommandContracts.RECORDING_MARKER,
          new RecordingMarkerCommandHandler(recordingRegistry, runService));
      commandDispatcher.register(
          CommandContracts.RECORDING_STOP, new RecordingStopCommandHandler(recordingRegistry));
      commandDispatcher.register(
          CommandContracts.RECORDING_PROVIDERS,
          new RecordingProvidersCommandHandler(recordingRegistry));
      commandDispatcher.register(
          CommandContracts.RECORDING_SELECT, new RecordingSelectCommandHandler(recordingRegistry));
    }

    Optional<ActionRuntime> actionRuntime =
        createActionRuntime(config, screenInspector, inputGatewayFactory, coopControlGranted);
    actionRuntime.ifPresent(runtime -> registerControlCommands(commandDispatcher, runtime));
    RenderProfileService renderProfileService =
        new RenderProfileService(clientTaskExecutor, renderProfileController);
    if (config.controlAccess() != ControlAccess.NONE) {
      commandDispatcher.register(
          CommandContracts.RENDER_PROFILE, new RenderProfileCommandHandler(renderProfileService));
      commandDispatcher.register(
          CommandContracts.CLIENT_QUIT,
          new ClientQuitCommandHandler(
              config, clientTaskExecutor, clientShutdown, coopControlGranted));
      commandDispatcher.register(
          CommandContracts.COMMAND_RUN,
          new GameCommandRunHandler(
              new GameCommandService(
                  config,
                  clientTaskExecutor,
                  runtimeStateService,
                  gameCommandSender,
                  GameCommandGrants.INSTANCE,
                  coopControlGranted)));
    }

    if (config.serverCooperation().accepted()) {
      CoopCommandService coopCommandService = new CoopCommandService(coopClientSession);
      commandDispatcher.register(
          CommandContracts.STATE_SERVER_PLAYER_GET,
          new CoopPlayerStateCommandHandler(coopCommandService));
      if (config.controlAccess() != ControlAccess.NONE) {
        commandDispatcher.register(
            CommandContracts.CONTROL_PLAYER_TELEPORT,
            new CoopTeleportCommandHandler(coopCommandService));
        commandDispatcher.register(
            CommandContracts.CONTROL_INVENTORY_GIVE,
            new CoopGiveCommandHandler(coopCommandService));
        commandDispatcher.register(
            CommandContracts.CONTROL_WORLD_TIME, new CoopTimeCommandHandler(coopCommandService));
      }
    }

    Metrics metrics = new Metrics();
    if (config.diagnosticsEnabled()) {
      commandDispatcher.register(
          CommandContracts.DIAGNOSTICS,
          new DiagnosticsCommandHandler(
              new DiagnosticsHandler(
                  metrics,
                  runtimeStateService,
                  clientTaskExecutor,
                  eventDispatcher,
                  actionRuntime)));
    }

    return new ToolkitServices(
        capabilityRegistry,
        runtimeStateService,
        localProfileService,
        statusHandler,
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
        coopClientSession);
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

  private static void registerControlCommands(
      CommandDispatcher commandDispatcher, ActionRuntime actionRuntime) {
    for (ControlCommand controlCommand : CONTROL_COMMANDS) {
      commandDispatcher.register(
          controlCommand.contract(),
          new ActionCommandHandler(
              controlCommand.capability(), controlCommand.parser(), actionRuntime));
    }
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
  }

  public void drainClientTick() {
    this.actionRuntime.ifPresent(ActionRuntime::drain);
    this.waitService.expireOverdue();
    this.originGrantService.expireOverdue();
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    this.clientTaskExecutor.expireOverdue();
  }

  public void drainRenderFrame() {
    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);
  }

  public ConnectionMode connectionMode() {
    return this.runtimeStateService.latest().connectionMode();
  }

  public void stop() {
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

  private record ControlCommand(
      CommandContract contract, Capability capability, Function<JsonObject, ClientAction> parser) {}
}
