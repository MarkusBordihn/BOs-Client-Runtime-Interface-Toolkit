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
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionRuntime;
import de.markusbordihn.clientruntimeinterfacetoolkit.capability.CapabilityRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.FrameSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitService;
import java.util.List;
import java.util.Optional;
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
    WaitService waitService,
    Optional<ActionRuntime> actionRuntime,
    Metrics metrics,
    ContractCatalog contractCatalog,
    SessionSecretService sessionSecretService) {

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
    return create(config, frameSource, null, toolkitConfig -> null, null);
  }

  public static ToolkitServices create(
      ToolkitConfig config,
      FrameSource frameSource,
      ScreenInspector screenInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory,
      GameCommandSender gameCommandSender) {
    CapabilityRegistry capabilityRegistry = new CapabilityRegistry();
    ToolkitCapability.forConfig(config.controlAccess(), config.diagnosticsEnabled())
        .forEach(capabilityRegistry::register);

    RuntimeStateService runtimeStateService = new RuntimeStateService();
    LocalProfileService localProfileService = new LocalProfileService();
    StatusHandler statusHandler =
        new StatusHandler(capabilityRegistry, runtimeStateService, config);

    ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
    ScreenshotService screenshotService =
        new ScreenshotService(config, clientTaskExecutor, runtimeStateService, frameSource);
    GuiInspectionService guiInspectionService =
        new GuiInspectionService(config, clientTaskExecutor, runtimeStateService, screenInspector);
    EventDispatcher eventDispatcher = new EventDispatcher(config.eventQueueCapacity());
    CaptureSchedule captureSchedule = new CaptureSchedule();
    WaitService waitService =
        new WaitService(
            config, runtimeStateService, localProfileService, captureSchedule, screenInspector);

    AccessPolicy accessPolicy = new AccessPolicy(capabilityRegistry);
    CommandDispatcher commandDispatcher = new CommandDispatcher(accessPolicy);
    ContractCatalog contractCatalog = new ContractCatalog(commandDispatcher, capabilityRegistry);
    SessionSecretService sessionSecretService = new SessionSecretService();
    commandDispatcher.register(CommandContracts.STATUS, new StatusCommandHandler(statusHandler));
    commandDispatcher.register(
        CommandContracts.CONTRACT, new ContractCommandHandler(contractCatalog));
    commandDispatcher.register(
        CommandContracts.SESSION_ROTATE, new SessionRotateCommandHandler(sessionSecretService));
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
        CommandContracts.WAIT_UNTIL, new WaitCommandHandler(waitService, accessPolicy));

    Optional<ActionRuntime> actionRuntime =
        createActionRuntime(config, screenInspector, inputGatewayFactory);
    actionRuntime.ifPresent(runtime -> registerControlCommands(commandDispatcher, runtime));
    if (config.controlAccess() != ControlAccess.NONE) {
      commandDispatcher.register(
          CommandContracts.COMMAND_RUN,
          new GameCommandRunHandler(
              new GameCommandService(
                  config,
                  clientTaskExecutor,
                  runtimeStateService,
                  gameCommandSender,
                  GameCommandGrants.INSTANCE)));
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
        waitService,
        actionRuntime,
        metrics,
        contractCatalog,
        sessionSecretService);
  }

  private static Optional<ActionRuntime> createActionRuntime(
      ToolkitConfig config,
      ScreenInspector screenInspector,
      Function<ToolkitConfig, InputGateway> inputGatewayFactory) {
    if (config.controlAccess() == ControlAccess.NONE) {
      return Optional.empty();
    }

    return Optional.of(
        new ActionRuntime(config, inputGatewayFactory.apply(config), screenInspector));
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
        || this.waitService.hasPending()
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
    this.waitService.evaluate(published, events);
    this.localProfileService.update(profileSource);
    this.metrics.recordTick(this.metrics.nanoTime() - startedAtNanos);
  }

  public void sessionClosed(String sessionId) {
    this.actionRuntime.ifPresent(runtime -> runtime.sessionClosed(sessionId));
    this.eventDispatcher.sessionClosed(sessionId);
    this.waitService.sessionClosed(sessionId);
  }

  public void drainClientTick() {
    this.actionRuntime.ifPresent(ActionRuntime::drain);
    this.waitService.expireOverdue();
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
    this.waitService.stop();
    this.runtimeStateService.stop();
    this.eventDispatcher.stop();
    this.clientTaskExecutor.cancelAll();
    this.screenshotService.stop();
    this.guiInspectionService.stop();
    this.localProfileService.stop();
  }

  private List<ToolkitEvent> observedEvents(RuntimeSnapshot previous, RuntimeSnapshot published) {
    if (!this.eventDispatcher.hasSubscribers() && !this.waitService.hasPending()) {
      return List.of();
    }

    return SnapshotDiffer.diff(previous, published);
  }

  private record ControlCommand(
      CommandContract contract, Capability capability, Function<JsonObject, ClientAction> parser) {}
}
