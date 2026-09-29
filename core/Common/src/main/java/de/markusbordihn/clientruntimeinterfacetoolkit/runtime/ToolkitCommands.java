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
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.OriginGrantService;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CompareCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotService;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionFeedService;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.CommandContracts;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCatalog;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTeleportCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.Metrics;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventDispatcher;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandGrants;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandSender;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiInspectionService;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientShutdown;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreator;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaver;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvidersCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingRegistry;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStopCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.AccessPolicy;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecretService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntitiesStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitService;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

final class ToolkitCommands {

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

  private ToolkitCommands() {}

  static void registerSession(
      CommandDispatcher commandDispatcher,
      StatusService statusService,
      SessionLabelService sessionLabelService,
      ContractCatalog contractCatalog,
      SessionSecretService sessionSecretService,
      OriginGrantService originGrantService) {
    commandDispatcher.register(
        CommandContracts.STATUS, new StatusCommandHandler(statusService, sessionLabelService));
    commandDispatcher.register(
        CommandContracts.CONTRACT, new ContractCommandHandler(contractCatalog));
    commandDispatcher.register(
        CommandContracts.SESSION_ROTATE, new SessionRotateCommandHandler(sessionSecretService));
    commandDispatcher.register(
        CommandContracts.SESSION_LABEL, new SessionLabelCommandHandler(sessionLabelService));
    commandDispatcher.register(
        CommandContracts.BROWSER_PAIR, new BrowserPairCommandHandler(originGrantService));
    commandDispatcher.register(
        CommandContracts.BROWSER_REVOKE, new BrowserRevokeCommandHandler(originGrantService));
  }

  static void registerState(
      CommandDispatcher commandDispatcher,
      RuntimeStateService runtimeStateService,
      LocalProfileService localProfileService,
      CaptureSchedule captureSchedule,
      AccessPolicy accessPolicy,
      GuiInspectionService guiInspectionService,
      ClientTaskExecutor clientTaskExecutor,
      BlockInspector blockInspector,
      EntityInspector entityInspector) {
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
        CommandContracts.STATE_BLOCK,
        new BlockStateCommandHandler(runtimeStateService, clientTaskExecutor, blockInspector));
    commandDispatcher.register(
        CommandContracts.STATE_ENTITIES,
        new EntitiesStateCommandHandler(runtimeStateService, clientTaskExecutor, entityInspector));
    commandDispatcher.register(
        CommandContracts.STATE_PROFILE, new ProfileStateCommandHandler(localProfileService));
    commandDispatcher.register(
        CommandContracts.STATE_SCREEN, new ScreenStateCommandHandler(runtimeStateService));
    commandDispatcher.register(
        CommandContracts.STATE_GUI, new GuiStateCommandHandler(guiInspectionService));
  }

  static void registerObservation(
      CommandDispatcher commandDispatcher,
      ScreenshotService screenshotService,
      EventDispatcher eventDispatcher,
      CompanionFeedService companionFeedService) {
    commandDispatcher.register(
        CommandContracts.CAPTURE_SCREENSHOT, new ScreenshotCommandHandler(screenshotService));
    commandDispatcher.register(
        CommandContracts.CAPTURE_COMPARE, new CompareCommandHandler(screenshotService));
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
  }

  static void registerVerification(
      CommandDispatcher commandDispatcher,
      ToolkitConfig config,
      WaitService waitService,
      AccessPolicy accessPolicy,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      CaptureSchedule captureSchedule,
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      RunService runService) {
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
                blockInspector,
                runService),
            accessPolicy));
  }

  static void registerEvidence(
      CommandDispatcher commandDispatcher,
      RunService runService,
      RecordingRegistry recordingRegistry) {
    commandDispatcher.register(CommandContracts.RUN_BEGIN, new RunBeginCommandHandler(runService));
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

  static void registerActions(
      CommandDispatcher commandDispatcher, Optional<ActionRuntime> actionRuntime) {
    actionRuntime.ifPresent(
        runtime -> {
          for (ControlCommand controlCommand : CONTROL_COMMANDS) {
            commandDispatcher.register(
                controlCommand.contract(),
                new ActionCommandHandler(
                    controlCommand.capability(), controlCommand.parser(), runtime));
          }
        });
  }

  static void registerControl(
      CommandDispatcher commandDispatcher,
      ToolkitConfig config,
      RenderProfileService renderProfileService,
      ClientTaskExecutor clientTaskExecutor,
      ClientShutdown clientShutdown,
      WorldCreator worldCreator,
      WorldLeaver worldLeaver,
      RuntimeStateService runtimeStateService,
      GameCommandSender gameCommandSender,
      BooleanSupplier coopControlGranted) {
    commandDispatcher.register(
        CommandContracts.RENDER_PROFILE, new RenderProfileCommandHandler(renderProfileService));
    commandDispatcher.register(
        CommandContracts.CLIENT_QUIT,
        new ClientQuitCommandHandler(
            config, clientTaskExecutor, clientShutdown, coopControlGranted));
    commandDispatcher.register(
        CommandContracts.WORLD_CREATE,
        new WorldCreateCommandHandler(clientTaskExecutor, worldCreator));
    commandDispatcher.register(
        CommandContracts.WORLD_LEAVE,
        new WorldLeaveCommandHandler(config, clientTaskExecutor, worldLeaver, coopControlGranted));
    commandDispatcher.register(
        CommandContracts.COMMAND_RUN,
        new GameCommandRunCommandHandler(
            new GameCommandService(
                config,
                clientTaskExecutor,
                runtimeStateService,
                gameCommandSender,
                GameCommandGrants.INSTANCE,
                coopControlGranted)));
  }

  static void registerCoop(
      CommandDispatcher commandDispatcher,
      ToolkitConfig config,
      CoopCommandService coopCommandService) {
    commandDispatcher.register(
        CommandContracts.STATE_SERVER_PLAYER_GET,
        new CoopPlayerStateCommandHandler(coopCommandService));
    if (config.controlAccess() != ControlAccess.NONE) {
      commandDispatcher.register(
          CommandContracts.CONTROL_PLAYER_TELEPORT,
          new CoopTeleportCommandHandler(coopCommandService));
      commandDispatcher.register(
          CommandContracts.CONTROL_INVENTORY_GIVE, new CoopGiveCommandHandler(coopCommandService));
      commandDispatcher.register(
          CommandContracts.CONTROL_WORLD_TIME, new CoopTimeCommandHandler(coopCommandService));
    }
  }

  static void registerDiagnostics(
      CommandDispatcher commandDispatcher,
      Metrics metrics,
      RuntimeStateService runtimeStateService,
      ClientTaskExecutor clientTaskExecutor,
      EventDispatcher eventDispatcher,
      Optional<ActionRuntime> actionRuntime) {
    commandDispatcher.register(
        CommandContracts.DIAGNOSTICS,
        new DiagnosticsCommandHandler(
            new DiagnosticsService(
                metrics, runtimeStateService, clientTaskExecutor, eventDispatcher, actionRuntime)));
  }

  private record ControlCommand(
      CommandContract contract, Capability capability, Function<JsonObject, ClientAction> parser) {}
}
