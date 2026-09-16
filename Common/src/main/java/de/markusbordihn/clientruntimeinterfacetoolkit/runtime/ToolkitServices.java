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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CaptureDemand;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ProfileSource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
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
    EventDispatcher eventDispatcher,
    WaitService waitService,
    Optional<ActionRuntime> actionRuntime) {

  private static final List<ControlCommand> CONTROL_COMMANDS =
      List.of(
          new ControlCommand(
              KeyInputAction.COMMAND, ToolkitCapabilities.INPUT_KEY, ActionParser::keyInput),
          new ControlCommand(
              TextInputAction.COMMAND, ToolkitCapabilities.INPUT_TEXT, ActionParser::textInput),
          new ControlCommand(
              MouseMoveAction.COMMAND, ToolkitCapabilities.INPUT_MOUSE, ActionParser::mouseMove),
          new ControlCommand(
              MouseButtonAction.COMMAND,
              ToolkitCapabilities.INPUT_MOUSE,
              ActionParser::mouseButton),
          new ControlCommand(
              MouseScrollAction.COMMAND,
              ToolkitCapabilities.INPUT_MOUSE,
              ActionParser::mouseScroll),
          new ControlCommand(
              CameraLookAction.COMMAND, ToolkitCapabilities.CAMERA_LOOK, ActionParser::cameraLook),
          new ControlCommand(
              PlayerMoveAction.COMMAND,
              ToolkitCapabilities.CONTROL_PLAYER,
              ActionParser::playerMove),
          new ControlCommand(
              HotbarSelectAction.COMMAND,
              ToolkitCapabilities.CONTROL_HOTBAR,
              ActionParser::hotbarSelect),
          new ControlCommand(
              GuiClickAction.COMMAND, ToolkitCapabilities.GUI_INTERACT, ActionParser::guiClick),
          new ControlCommand(
              GuiHoverAction.COMMAND, ToolkitCapabilities.GUI_INTERACT, ActionParser::guiHover),
          new ControlCommand(
              GuiTypeAction.COMMAND, ToolkitCapabilities.GUI_INTERACT, ActionParser::guiType),
          new ControlCommand(
              GuiCloseAction.COMMAND, ToolkitCapabilities.GUI_INTERACT, ActionParser::guiClose),
          new ControlCommand(
              ReleaseAllAction.COMMAND,
              ToolkitCapabilities.CONTROL_RELEASE,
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
    ToolkitCapabilities.forAccess(config.controlAccess()).forEach(capabilityRegistry::register);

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
    WaitService waitService = new WaitService(config, runtimeStateService, screenInspector);

    AccessPolicy accessPolicy = new AccessPolicy(capabilityRegistry);
    CommandDispatcher commandDispatcher = new CommandDispatcher(accessPolicy);
    commandDispatcher.register(
        StatusCommandHandler.COMMAND, new StatusCommandHandler(statusHandler));
    commandDispatcher.register(
        BundledStateCommandHandler.COMMAND,
        new BundledStateCommandHandler(
            runtimeStateService, localProfileService, captureSchedule, accessPolicy));
    commandDispatcher.register(
        PlayerStateCommandHandler.COMMAND, new PlayerStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        HotbarStateCommandHandler.COMMAND, new HotbarStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        InventoryStateCommandHandler.COMMAND,
        new InventoryStateCommandHandler(runtimeStateService, captureSchedule));
    commandDispatcher.register(
        TargetStateCommandHandler.COMMAND, new TargetStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        WorldStateCommandHandler.COMMAND, new WorldStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        ProfileStateCommandHandler.COMMAND, new ProfileStateCommandHandler(localProfileService));
    commandDispatcher.register(
        ScreenStateCommandHandler.COMMAND, new ScreenStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        GuiStateCommandHandler.COMMAND, new GuiStateCommandHandler(guiInspectionService));
    commandDispatcher.register(
        ScreenshotCommandHandler.COMMAND, new ScreenshotCommandHandler(screenshotService));
    commandDispatcher.register(
        EventSubscribeCommandHandler.COMMAND, new EventSubscribeCommandHandler(eventDispatcher));
    commandDispatcher.register(
        EventUnsubscribeCommandHandler.COMMAND,
        new EventUnsubscribeCommandHandler(eventDispatcher));
    commandDispatcher.register(WaitCommandHandler.COMMAND, new WaitCommandHandler(waitService));

    Optional<ActionRuntime> actionRuntime =
        createActionRuntime(config, screenInspector, inputGatewayFactory);
    actionRuntime.ifPresent(runtime -> registerControlCommands(commandDispatcher, runtime));
    if (config.controlAccess() != ControlAccess.NONE) {
      commandDispatcher.register(
          GameCommandRunHandler.COMMAND,
          new GameCommandRunHandler(
              new GameCommandService(
                  config,
                  clientTaskExecutor,
                  runtimeStateService,
                  gameCommandSender,
                  GameCommandGrants.INSTANCE)));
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
        eventDispatcher,
        waitService,
        actionRuntime);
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
          controlCommand.command(),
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
    this.localProfileService.stop();
  }

  private List<ToolkitEvent> observedEvents(RuntimeSnapshot previous, RuntimeSnapshot published) {
    if (!this.eventDispatcher.hasSubscribers() && !this.waitService.hasPending()) {
      return List.of();
    }

    return SnapshotDiffer.diff(previous, published);
  }

  private record ControlCommand(
      String command, Capability capability, Function<JsonObject, ClientAction> parser) {}
}
