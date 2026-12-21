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
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CompareCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ItemCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionFeedService;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopBlockBreakCheckCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopDataCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopDifficultyCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopEntityClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopSceneResetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopFillCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGameModeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGameRulesCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopInventoryClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopRemoveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopScoreboardDisplayCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopScoreboardObjectiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopScoreboardScoreCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopScoreboardTeamCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopSpawnCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopStructureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopStructureSaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTeleportCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopWeatherCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorDefaults;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandGrants;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldJoinCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldListCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldOpenCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.ChatClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsResetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsSetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntitiesStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ItemModelStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.StateResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.window.GameWindowService;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

record ToolkitCommands(
    ToolkitServices services,
    ToolkitConfig config,
    PlatformBindings platform,
    AccessPolicy accessPolicy) {

  private static CommandHandler reading(
      ToolkitCapability capability, Supplier<JsonObject> response) {
    return CommandHandler.of(
        capability.capability(), (context, params) -> CommandResult.ok(response.get()));
  }

  private List<ControlCommand> controlCommands() {
    CursorDefaults cursorDefaults = this.config.cursorDefaults();
    return List.of(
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
            params -> ActionParser.mouseMove(params, cursorDefaults)),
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
            CommandContracts.CAMERA_TRACK,
            ToolkitCapability.CAMERA_LOOK.capability(),
            ActionParser::cameraTrack),
        new ControlCommand(
            CommandContracts.CONTROL_PLAYER_MOVE,
            ToolkitCapability.CONTROL_PLAYER.capability(),
            ActionParser::playerMove),
        new ControlCommand(
            CommandContracts.CONTROL_PLAYER_WALK,
            ToolkitCapability.CONTROL_PLAYER.capability(),
            ActionParser::playerWalk),
        new ControlCommand(
            CommandContracts.CONTROL_HOTBAR_SELECT,
            ToolkitCapability.CONTROL_HOTBAR.capability(),
            ActionParser::hotbarSelect),
        new ControlCommand(
            CommandContracts.GUI_CLICK,
            ToolkitCapability.GUI_INTERACT.capability(),
            params -> ActionParser.guiClick(params, cursorDefaults)),
        new ControlCommand(
            CommandContracts.GUI_DRAG,
            ToolkitCapability.GUI_INTERACT.capability(),
            params -> ActionParser.guiDrag(params, cursorDefaults)),
        new ControlCommand(
            CommandContracts.GUI_HOVER,
            ToolkitCapability.GUI_INTERACT.capability(),
            params -> ActionParser.guiHover(params, cursorDefaults)),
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
  }

  void register() {
    boolean controlEnabled = this.config.controlAccess() != ControlAccess.NONE;
    this.registerSession();
    this.registerState();
    this.registerObservation();
    this.registerVerification();
    if (this.config.evidenceEnabled() && controlEnabled) {
      this.registerEvidence();
    }
    this.registerActions();
    if (controlEnabled) {
      this.registerControl();
    }
    if (this.config.serverCooperation().accepted()) {
      this.registerCoop(controlEnabled);
    }
    if (this.config.diagnosticsEnabled()) {
      this.registerDiagnostics();
    }
  }

  private void registerSession() {
    StatusService statusService = this.services.statusService();
    SessionLabelService sessionLabelService = this.services.sessionLabelService();
    OriginGrantService originGrantService = this.services.originGrantService();
    this.register(
        CommandContracts.STATUS,
        CommandHandler.of(
            ToolkitCapability.STATE_CLIENT.capability(),
            (context, params) ->
                CommandResult.ok(
                    statusService.status(
                        context.connectionMode(),
                        sessionLabelService.label(context.session().id())))));
    this.register(
        CommandContracts.CONTRACT, new ContractCommandHandler(this.services.contractCatalog()));
    this.register(
        CommandContracts.SESSION_ROTATE,
        new SessionRotateCommandHandler(this.services.sessionSecretService()));
    this.register(
        CommandContracts.SESSION_LABEL, new SessionLabelCommandHandler(sessionLabelService));
    this.register(CommandContracts.BROWSER_PAIR, new BrowserPairCommandHandler(originGrantService));
    this.register(
        CommandContracts.BROWSER_REVOKE, new BrowserRevokeCommandHandler(originGrantService));
  }

  private void registerState() {
    RuntimeStateService runtimeStateService = this.services.runtimeStateService();
    LocalProfileService localProfileService = this.services.localProfileService();
    CaptureSchedule captureSchedule = this.services.captureSchedule();
    ClientTaskExecutor clientTaskExecutor = this.services.clientTaskExecutor();
    this.register(
        CommandContracts.STATE_BUNDLE,
        new BundledStateCommandHandler(
            runtimeStateService, localProfileService, captureSchedule, this.accessPolicy));
    this.register(
        CommandContracts.STATE_PLAYER,
        this.snapshotReading(ToolkitCapability.STATE_PLAYER_SELF_BASIC, StateResponses::player));
    this.register(
        CommandContracts.STATE_HOTBAR,
        this.snapshotReading(ToolkitCapability.STATE_HOTBAR_SELF, StateResponses::hotbar));
    this.register(
        CommandContracts.STATE_INVENTORY,
        new InventoryStateCommandHandler(runtimeStateService, captureSchedule));
    this.register(
        CommandContracts.STATE_TARGET,
        this.snapshotReading(ToolkitCapability.STATE_TARGET_SELF, StateResponses::target));
    this.register(
        CommandContracts.STATE_WORLD,
        this.snapshotReading(ToolkitCapability.STATE_WORLD_BASIC, StateResponses::world));
    this.register(
        CommandContracts.STATE_BLOCK,
        new BlockStateCommandHandler(
            runtimeStateService, clientTaskExecutor, this.platform.blockInspector()));
    this.register(
        CommandContracts.STATE_ENTITIES,
        new EntitiesStateCommandHandler(
            runtimeStateService, clientTaskExecutor, this.platform.entityInspector()));
    this.register(
        CommandContracts.STATE_ITEM_MODEL,
        new ItemModelStateCommandHandler(
            runtimeStateService, clientTaskExecutor, this.platform.itemModelInspector()));
    this.register(
        CommandContracts.RESOURCES_PACKS_GET,
        CommandHandler.of(
            ToolkitCapability.STATE_RESOURCE_PACKS.capability(),
            (context, params) -> this.services.resourcePackService().listing()));
    this.register(
        CommandContracts.STATE_PROFILE,
        reading(
            ToolkitCapability.STATE_PROFILE_SELF,
            () -> StateResponses.profile(localProfileService.latest())));
    this.register(
        CommandContracts.STATE_SCREEN,
        this.snapshotReading(ToolkitCapability.STATE_SCREEN, StateResponses::screen));
    this.register(
        CommandContracts.STATE_GUI,
        new GuiStateCommandHandler(this.services.guiInspectionService()));
  }

  private void registerObservation() {
    ScreenshotService screenshotService = this.services.screenshotService();
    EventDispatcher eventDispatcher = this.services.eventDispatcher();
    CompanionFeedService companionFeedService = this.services.companionFeedService();
    this.register(
        CommandContracts.CAPTURE_SCREENSHOT, new ScreenshotCommandHandler(screenshotService));
    this.register(CommandContracts.CAPTURE_COMPARE, new CompareCommandHandler(screenshotService));
    this.register(
        CommandContracts.CAPTURE_ITEM,
        new ItemCaptureCommandHandler(
            screenshotService,
            this.services.runtimeStateService(),
            this.platform.itemFrameSource()));
    this.register(
        CommandContracts.EVENTS_SUBSCRIBE, new EventSubscribeCommandHandler(eventDispatcher));
    this.register(
        CommandContracts.EVENTS_UNSUBSCRIBE, new EventUnsubscribeCommandHandler(eventDispatcher));
    this.register(
        CommandContracts.COMPANION_SUBSCRIBE,
        new CompanionSubscribeCommandHandler(companionFeedService, eventDispatcher));
    this.register(
        CommandContracts.COMPANION_UNSUBSCRIBE,
        CommandHandler.of(
            ToolkitCapability.COMPANION.capability(),
            (context, params) -> {
              companionFeedService.unsubscribe(context.session().id());
              return CommandResult.ok(CompanionResponses.unsubscribed());
            }));
  }

  private void registerVerification() {
    this.register(
        CommandContracts.WAIT_UNTIL,
        new WaitCommandHandler(this.services.waitService(), this.accessPolicy));
    this.register(
        CommandContracts.WAIT_CANCEL,
        CommandHandler.of(
            ToolkitCapability.WAIT.capability(),
            (context, params) ->
                CommandResult.ok(
                    WaitResponses.cancelled(
                        this.services.waitService().cancel(context.session().id())))));
    this.register(
        CommandContracts.ASSERT_STATE,
        new AssertStateCommandHandler(
            new AssertionService(
                this.config,
                this.services.runtimeStateService(),
                this.services.clientTaskExecutor(),
                this.services.captureSchedule(),
                new ClientInspectors(
                    this.platform.screenInspector(),
                    this.platform.blockInspector(),
                    this.platform.entityInspector()),
                this.services.runService()),
            this.accessPolicy));
  }

  private void registerEvidence() {
    RunService runService = this.services.runService();
    RecordingRegistry recordingRegistry = this.services.recordingRegistry();
    this.register(CommandContracts.RUN_BEGIN, new RunBeginCommandHandler(runService));
    this.register(CommandContracts.RUN_CHECKPOINT, new RunCheckpointCommandHandler(runService));
    this.register(CommandContracts.RUN_END, new RunEndCommandHandler(runService));
    this.register(
        CommandContracts.RECORDING_START,
        new RecordingStartCommandHandler(
            recordingRegistry,
            runService,
            this.services.recordingDisplayService(),
            this.config.recordingPreset()));
    this.register(
        CommandContracts.RECORDING_MARKER,
        new RecordingMarkerCommandHandler(recordingRegistry, runService));
    this.register(
        CommandContracts.RECORDING_STOP,
        CommandHandler.of(
            ToolkitCapability.RECORDING.capability(),
            (context, params) ->
                CommandResult.deferred(
                    recordingRegistry
                        .stop()
                        .thenApply(
                            status -> CommandResult.ok(RecordingResponses.stopped(status))))));
    this.register(
        CommandContracts.RECORDING_PROVIDERS,
        reading(
            ToolkitCapability.RECORDING,
            () ->
                RecordingResponses.providers(
                    recordingRegistry.statuses(),
                    recordingRegistry.selectedProviderId(),
                    recordingRegistry.builtInProviderId())));
    this.register(
        CommandContracts.RECORDING_SELECT, new RecordingSelectCommandHandler(recordingRegistry));
  }

  private void registerActions() {
    this.services
        .actionRuntime()
        .ifPresent(
            runtime -> {
              for (ControlCommand controlCommand : this.controlCommands()) {
                this.register(
                    controlCommand.contract(),
                    new ActionCommandHandler(
                        controlCommand.capability(), controlCommand.parser(), runtime));
              }
            });
  }

  private void registerControl() {
    ClientTaskExecutor clientTaskExecutor = this.services.clientTaskExecutor();
    BooleanSupplier multiplayerControlConsented =
        this.services.multiplayerConsent()::controlConsented;
    RenderSettingsService renderSettingsService = this.services.renderSettingsService();
    this.register(
        CommandContracts.RENDER_PROFILE, new RenderProfileCommandHandler(renderSettingsService));
    this.register(
        CommandContracts.RENDER_SETTINGS_SET,
        new RenderSettingsSetCommandHandler(renderSettingsService));
    this.register(
        CommandContracts.RENDER_SETTINGS_GET,
        CommandHandler.of(
            ToolkitCapability.RENDER_PROFILE.capability(),
            (context, params) -> renderSettingsService.get()));
    this.register(
        CommandContracts.RENDER_SETTINGS_RESET,
        new RenderSettingsResetCommandHandler(renderSettingsService));
    this.register(CommandContracts.CHAT_CLEAR, new ChatClearCommandHandler(renderSettingsService));
    this.register(
        CommandContracts.RESOURCES_PACKS_SELECT,
        new ResourcePackSelectCommandHandler(this.services.resourcePackService()));
    this.register(
        CommandContracts.RESOURCES_RELOAD,
        CommandHandler.of(
            ToolkitCapability.RESOURCE_PACKS.capability(),
            (context, params) -> this.services.resourcePackService().reload(context)));
    this.register(
        CommandContracts.WINDOW_SET,
        CommandHandler.of(
            ToolkitCapability.WINDOW.capability(),
            (context, params) ->
                this.services
                    .gameWindowService()
                    .set(
                        context.session().id(),
                        Parameters.requiredEnum(
                            params, GameWindowService.PARAM_STATE, WindowState.class))));
    this.register(
        CommandContracts.WINDOW_RESET,
        CommandHandler.of(
            ToolkitCapability.WINDOW.capability(),
            (context, params) -> this.services.gameWindowService().reset()));
    this.register(
        CommandContracts.CLIENT_QUIT,
        new ClientQuitCommandHandler(
            clientTaskExecutor, this.platform.clientShutdown(), multiplayerControlConsented));
    this.register(
        CommandContracts.WORLD_CREATE,
        new WorldCreateCommandHandler(clientTaskExecutor, this.platform.worldCreator()));
    this.register(
        CommandContracts.WORLD_JOIN,
        new WorldJoinCommandHandler(clientTaskExecutor, this.platform.serverJoiner()));
    this.register(
        CommandContracts.WORLD_LEAVE,
        new WorldLeaveCommandHandler(
            clientTaskExecutor, this.platform.worldLeaver(), multiplayerControlConsented));
    this.register(
        CommandContracts.WORLD_LIST,
        new WorldListCommandHandler(clientTaskExecutor, this.platform.worldOpener()));
    this.register(
        CommandContracts.WORLD_OPEN,
        new WorldOpenCommandHandler(clientTaskExecutor, this.platform.worldOpener()));
    this.register(
        CommandContracts.COMMAND_RUN,
        new GameCommandRunCommandHandler(
            new GameCommandService(
                this.config,
                clientTaskExecutor,
                this.services.runtimeStateService(),
                this.platform.gameCommandSender(),
                GameCommandGrants.INSTANCE,
                multiplayerControlConsented)));
  }

  private void registerCoop(boolean controlEnabled) {
    CoopCommandService coopCommandService =
        new CoopCommandService(this.services.coopClientSession());
    this.register(
        CommandContracts.STATE_SERVER_PLAYER_GET,
        CommandHandler.of(
            ToolkitCapability.STATE_SERVER_PLAYER.capability(),
            (context, params) -> coopCommandService.playerState()));
    this.register(
        CommandContracts.STATE_SERVER_PLAYER_CAN_BREAK,
        new CoopBlockBreakCheckCommandHandler(coopCommandService));
    if (controlEnabled) {
      this.register(
          CommandContracts.CONTROL_PLAYER_TELEPORT,
          new CoopTeleportCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_PLAYER_GAME_MODE,
          new CoopGameModeCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_INVENTORY_GIVE, new CoopGiveCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_INVENTORY_CLEAR,
          new CoopInventoryClearCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_TIME, new CoopTimeCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_GAME_RULES,
          new CoopGameRulesCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_DIFFICULTY,
          new CoopDifficultyCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_DATA, new CoopDataCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_COMMAND_RUN,
          new CoopCommandRunCommandHandler(
              coopCommandService,
              new GameCommandPolicy(
                  this.config,
                  GameCommandGrants.INSTANCE,
                  this.services.multiplayerConsent()::controlConsented)));
      this.register(
          CommandContracts.CONTROL_WORLD_FILL, new CoopFillCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_STRUCTURE_PLACE,
          new CoopStructureCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_STRUCTURE_SAVE,
          new CoopStructureSaveCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_ENTITY_SPAWN, new CoopSpawnCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_ENTITY_REMOVE, new CoopRemoveCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_ENTITY_CLEAR,
          new CoopEntityClearCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_RESET,
          new CoopSceneResetCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_WORLD_WEATHER,
          new CoopWeatherCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_SCOREBOARD_OBJECTIVE,
          new CoopScoreboardObjectiveCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_SCOREBOARD_DISPLAY,
          new CoopScoreboardDisplayCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_SCOREBOARD_SCORE,
          new CoopScoreboardScoreCommandHandler(coopCommandService));
      this.register(
          CommandContracts.CONTROL_SCOREBOARD_TEAM,
          new CoopScoreboardTeamCommandHandler(coopCommandService));
    }
  }

  private void registerDiagnostics() {
    DiagnosticsService diagnosticsService =
        new DiagnosticsService(
            this.services.metrics(),
            this.services.runtimeStateService(),
            this.services.clientTaskExecutor(),
            this.services.eventDispatcher(),
            this.services.actionRuntime());
    this.register(
        CommandContracts.DIAGNOSTICS,
        reading(ToolkitCapability.DIAGNOSTICS, diagnosticsService::diagnostics));
  }

  private void register(CommandContract contract, CommandHandler handler) {
    this.services.commandDispatcher().register(contract, handler);
  }

  private CommandHandler snapshotReading(
      ToolkitCapability capability, Function<RuntimeSnapshot, JsonObject> response) {
    RuntimeStateService runtimeStateService = this.services.runtimeStateService();
    return reading(capability, () -> response.apply(runtimeStateService.latest()));
  }

  private record ControlCommand(
      CommandContract contract, Capability capability, Function<JsonObject, ClientAction> parser) {}
}
