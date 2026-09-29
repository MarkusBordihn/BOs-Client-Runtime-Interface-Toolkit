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
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CompareCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.contract.ContractCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopPlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTeleportCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopTimeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.CapabilitySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.RequiredEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ControlAccess;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.message.RequestMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.network.message.MessageCodec;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingProvidersCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStopCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntitiesStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ProfileStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ToolkitServicesTest {

  private static final List<String> STATE_COMMANDS =
      List.of(
          PlayerStateCommandHandler.COMMAND,
          HotbarStateCommandHandler.COMMAND,
          InventoryStateCommandHandler.COMMAND,
          ProfileStateCommandHandler.COMMAND,
          ScreenStateCommandHandler.COMMAND);
  private static final List<String> WORLD_STATE_COMMANDS =
      List.of(TargetStateCommandHandler.COMMAND, WorldStateCommandHandler.COMMAND);
  private static final List<String> BUDGETED_COMMANDS =
      List.of(
          StatusCommandHandler.COMMAND,
          PlayerStateCommandHandler.COMMAND,
          HotbarStateCommandHandler.COMMAND,
          ProfileStateCommandHandler.COMMAND,
          ScreenStateCommandHandler.COMMAND,
          TargetStateCommandHandler.COMMAND,
          WorldStateCommandHandler.COMMAND);
  private static final List<String> CONTROL_COMMANDS =
      List.of(
          KeyInputAction.COMMAND,
          TextInputAction.COMMAND,
          MouseMoveAction.COMMAND,
          MouseButtonAction.COMMAND,
          MouseScrollAction.COMMAND,
          CameraLookAction.COMMAND,
          PlayerMoveAction.COMMAND,
          HotbarSelectAction.COMMAND,
          GuiClickAction.COMMAND,
          GuiHoverAction.COMMAND,
          GuiTypeAction.COMMAND,
          GuiCloseAction.COMMAND,
          ReleaseAllAction.COMMAND,
          GameCommandRunCommandHandler.COMMAND,
          RenderProfileCommandHandler.COMMAND,
          ClientQuitCommandHandler.COMMAND,
          WorldCreateCommandHandler.COMMAND,
          WorldLeaveCommandHandler.COMMAND,
          CoopTeleportCommandHandler.COMMAND,
          CoopGiveCommandHandler.COMMAND,
          CoopTimeCommandHandler.COMMAND);
  private static final int PAYLOAD_LIMIT_BYTES = 8 * 1024;
  private static final int INVENTORY_PAYLOAD_LIMIT_BYTES = 12 * 1024;

  private final ToolkitServices services =
      ToolkitServices.create(ToolkitConfig.DEFAULT, CaptureFixtures::frame);
  private final ToolkitServices readOnlyServices =
      ToolkitServices.create(
          ToolkitConfig.DEFAULT.with(ConfigKey.CONTROL_ACCESS, ControlAccess.NONE.wireName()),
          CaptureFixtures::frame);

  private static List<Capability> worldBoundCapabilities() {
    return ToolkitCapability.ALL.stream()
        .filter(capability -> capability.environment() == RequiredEnvironment.WORLD)
        .toList();
  }

  private static List<Capability> clientWorldBoundCapabilities() {
    return worldBoundCapabilities().stream()
        .filter(capability -> capability.source() == CapabilitySource.CLIENT)
        .toList();
  }

  private static List<String> everyStateCommand() {
    return Stream.concat(STATE_COMMANDS.stream(), WORLD_STATE_COMMANDS.stream()).toList();
  }

  @AfterEach
  void stopServices() {
    this.services.stop();
    this.readOnlyServices.stop();
  }

  @Test
  @DisplayName("Every documented capability is registered exactly once")
  void everyDocumentedCapabilityIsRegistered() {
    Assertions.assertEquals(
        ToolkitCapability.ALL.stream().map(Capability::id).collect(Collectors.toSet()),
        this.services.capabilityRegistry().all().keySet());
  }

  @Test
  @DisplayName("Every registered command is dispatchable")
  void everyCommandIsDispatchable() {
    Assertions.assertEquals(
        Set.of(
            StatusCommandHandler.COMMAND,
            BundledStateCommandHandler.COMMAND,
            PlayerStateCommandHandler.COMMAND,
            HotbarStateCommandHandler.COMMAND,
            InventoryStateCommandHandler.COMMAND,
            TargetStateCommandHandler.COMMAND,
            WorldStateCommandHandler.COMMAND,
            BlockStateCommandHandler.COMMAND,
            EntitiesStateCommandHandler.COMMAND,
            ProfileStateCommandHandler.COMMAND,
            ScreenStateCommandHandler.COMMAND,
            GuiStateCommandHandler.COMMAND,
            ScreenshotCommandHandler.COMMAND,
            CompareCommandHandler.COMMAND,
            EventSubscribeCommandHandler.COMMAND,
            EventUnsubscribeCommandHandler.COMMAND,
            CompanionSubscribeCommandHandler.COMMAND,
            CompanionUnsubscribeCommandHandler.COMMAND,
            WaitCommandHandler.COMMAND,
            KeyInputAction.COMMAND,
            TextInputAction.COMMAND,
            MouseMoveAction.COMMAND,
            MouseButtonAction.COMMAND,
            MouseScrollAction.COMMAND,
            CameraLookAction.COMMAND,
            PlayerMoveAction.COMMAND,
            HotbarSelectAction.COMMAND,
            GuiClickAction.COMMAND,
            GuiHoverAction.COMMAND,
            GuiTypeAction.COMMAND,
            GuiCloseAction.COMMAND,
            ReleaseAllAction.COMMAND,
            GameCommandRunCommandHandler.COMMAND,
            RenderProfileCommandHandler.COMMAND,
            ClientQuitCommandHandler.COMMAND,
            WorldCreateCommandHandler.COMMAND,
            WorldLeaveCommandHandler.COMMAND,
            ContractCommandHandler.COMMAND,
            DiagnosticsCommandHandler.COMMAND,
            SessionRotateCommandHandler.COMMAND,
            SessionLabelCommandHandler.COMMAND,
            BrowserPairCommandHandler.COMMAND,
            BrowserRevokeCommandHandler.COMMAND,
            AssertStateCommandHandler.COMMAND,
            RunBeginCommandHandler.COMMAND,
            RunCheckpointCommandHandler.COMMAND,
            RunEndCommandHandler.COMMAND,
            RecordingStartCommandHandler.COMMAND,
            RecordingMarkerCommandHandler.COMMAND,
            RecordingStopCommandHandler.COMMAND,
            RecordingProvidersCommandHandler.COMMAND,
            RecordingSelectCommandHandler.COMMAND,
            CoopPlayerStateCommandHandler.COMMAND,
            CoopTeleportCommandHandler.COMMAND,
            CoopGiveCommandHandler.COMMAND,
            CoopTimeCommandHandler.COMMAND),
        this.services.commandDispatcher().commands());
  }

  @Test
  @DisplayName("Every capability that does not need a world is offered in every connection mode")
  void everyCapabilityIsOfferedInEveryConnectionMode() {
    int clientCapabilities = ToolkitCapability.ALL.size() - ToolkitCapability.SERVER_GRANTED.size();
    for (ConnectionMode connectionMode : ConnectionMode.values()) {
      int expected =
          connectionMode.hasWorld()
              ? clientCapabilities
              : clientCapabilities - clientWorldBoundCapabilities().size();

      Assertions.assertEquals(
          expected,
          this.services.capabilityRegistry().active(connectionMode).size(),
          "Missing capabilities in " + connectionMode);
    }
  }

  @Test
  @DisplayName("Only target, world, block, entity, game command and cooperation need a world")
  void onlyTargetWorldBlockEntityGameCommandAndCooperationNeedAWorld() {
    Assertions.assertEquals(
        List.of(
            ToolkitCapability.STATE_TARGET_SELF.capability(),
            ToolkitCapability.STATE_WORLD_BASIC.capability(),
            ToolkitCapability.STATE_SERVER_PLAYER.capability(),
            ToolkitCapability.STATE_BLOCK.capability(),
            ToolkitCapability.STATE_ENTITIES.capability(),
            ToolkitCapability.COMMAND_RUN.capability(),
            ToolkitCapability.COOP_CONTROL.capability(),
            ToolkitCapability.WORLD_SETUP.capability()),
        worldBoundCapabilities());
  }

  @Test
  @DisplayName("A read only client registers the observing capabilities and nothing else")
  void readOnlyRegistersOnlyTheObservingCapabilities() {
    Assertions.assertEquals(
        ToolkitCapability.OBSERVING.stream().map(Capability::id).collect(Collectors.toSet()),
        this.readOnlyServices.capabilityRegistry().all().keySet());
  }

  @Test
  @DisplayName("A read only client loads no action runtime at all")
  void readOnlyLoadsNoActionRuntime() {
    Assertions.assertTrue(this.readOnlyServices.actionRuntime().isEmpty());
  }

  @Test
  @DisplayName("A read only client does not know a single control command")
  void readOnlyKnowsNoControlCommand() {
    for (String command : CONTROL_COMMANDS) {
      Assertions.assertFalse(
          this.readOnlyServices.commandDispatcher().commands().contains(command), command);

      CommandResult result =
          this.readOnlyServices
              .commandDispatcher()
              .dispatch(
                  CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
                  new RequestMessage("r1", command, new JsonObject()));

      Assertions.assertEquals(
          ApiErrorCode.UNKNOWN_COMMAND,
          Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code(),
          command);
    }
  }

  @Test
  @DisplayName("A read only client still answers every state command")
  void readOnlyAnswersEveryStateCommand() {
    this.readOnlyServices.tick(SnapshotFixtures.inWorld(), SnapshotFixtures.profileSource());

    for (String command : everyStateCommand()) {
      JsonObject result =
          CommandFixtures.resultOf(
              this.readOnlyServices
                  .commandDispatcher()
                  .dispatch(
                      CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
                      new RequestMessage("r1", command, new JsonObject())));

      Assertions.assertTrue(result.get("available").getAsBoolean(), command);
    }
  }

  @Test
  @DisplayName("Before the first tick every state command answers unavailable")
  void stateCommandsAnswerUnavailableBeforeTheFirstTick() {
    for (String command : STATE_COMMANDS) {
      Assertions.assertFalse(
          this.dispatch(command, ConnectionMode.MENU).get("available").getAsBoolean(), command);
    }
  }

  @Test
  @DisplayName("A tick makes every state command available in singleplayer")
  void aTickMakesTheStateAvailable() {
    this.services.tick(SnapshotFixtures.inWorld(), SnapshotFixtures.profileSource());

    for (String command : everyStateCommand()) {
      JsonObject result = this.dispatch(command, ConnectionMode.SINGLEPLAYER);

      Assertions.assertTrue(result.get("available").getAsBoolean(), command);
      Assertions.assertEquals("SELF", result.get("scope").getAsString(), command);
    }
  }

  @Test
  @DisplayName("A tick makes every state command available in multiplayer")
  void aTickMakesTheStateAvailableInMultiplayer() {
    this.services.tick(SnapshotFixtures.inWorld(), SnapshotFixtures.profileSource());

    for (String command : STATE_COMMANDS) {
      Assertions.assertTrue(
          this.dispatch(command, ConnectionMode.MULTIPLAYER).get("available").getAsBoolean(),
          command);
    }
  }

  @Test
  @DisplayName("No command exposes other players")
  void noCommandExposesOtherPlayers() {
    CommandResult result =
        this.services
            .commandDispatcher()
            .dispatch(
                CommandFixtures.context(ConnectionMode.MULTIPLAYER),
                new RequestMessage("r1", "state.players.list", new JsonObject()));

    Assertions.assertEquals(
        ApiErrorCode.UNKNOWN_COMMAND,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
  }

  @Test
  @DisplayName("The combined payload of all text commands stays below the documented limit")
  void combinedPayloadStaysBelowTheLimit() {
    this.services.tick(SnapshotFixtures.inWorld(), SnapshotFixtures.profileSource());

    int payloadBytes = 0;
    for (String command : BUDGETED_COMMANDS) {
      payloadBytes += this.payloadBytes(command);
    }

    Assertions.assertTrue(
        payloadBytes < PAYLOAD_LIMIT_BYTES, "Combined payload is " + payloadBytes + " bytes.");
  }

  @Test
  @DisplayName("A full inventory stays below its own documented limit")
  void inventoryPayloadStaysBelowTheLimit() {
    this.services.tick(
        SnapshotFixtures.inWorld()
            .withWorldState(
                SnapshotFixtures.fullInventory(),
                SnapshotFixtures.blockTarget(),
                SnapshotFixtures.world()),
        SnapshotFixtures.profileSource());

    int payloadBytes = this.payloadBytes(InventoryStateCommandHandler.COMMAND);

    Assertions.assertTrue(
        payloadBytes < INVENTORY_PAYLOAD_LIMIT_BYTES,
        "Inventory payload is " + payloadBytes + " bytes.");
  }

  @Test
  @DisplayName("A connected session captures on every tick")
  void aConnectedSessionCapturesOnEveryTick() {
    for (int tick = 0; tick < 2 * CaptureSchedule.IDLE_INTERVAL_TICKS; tick++) {
      Assertions.assertTrue(this.services.captureDemand(1).due(), "Tick " + tick + " was skipped.");
    }
  }

  @Test
  @DisplayName("A freshly started toolkit captures on every tick without a session")
  void aFreshToolkitCapturesDuringTheStartupGrace() {
    for (int tick = 0; tick < 2 * CaptureSchedule.IDLE_INTERVAL_TICKS; tick++) {
      Assertions.assertTrue(this.services.captureDemand(0).due(), "Tick " + tick + " was skipped.");
    }
  }

  @Test
  @DisplayName("Nobody asking for the inventory leaves it out of the capture")
  void nobodyAskingLeavesTheInventoryOut() {
    Assertions.assertFalse(this.services.captureDemand(1).inventory());
  }

  @Test
  @DisplayName("A read of the inventory demands it from the next capture on")
  void aReadDemandsTheInventory() {
    this.dispatch(InventoryStateCommandHandler.COMMAND, ConnectionMode.SINGLEPLAYER);

    Assertions.assertTrue(this.services.captureDemand(1).inventory());
  }

  @Test
  @DisplayName("A subscription to inventory.changed demands the inventory")
  void aSubscriptionDemandsTheInventory() {
    this.dispatch(EventSubscribeCommandHandler.COMMAND, "{\"events\":[\"inventory.changed\"]}");

    Assertions.assertTrue(this.services.captureDemand(1).inventory());
  }

  @Test
  @DisplayName("A wait for inventory.changed demands the inventory")
  void aWaitDemandsTheInventory() {
    this.dispatch(
        WaitCommandHandler.COMMAND,
        "{\"all\":[{\"eventReceived\":\"inventory.changed\"}],\"timeoutMillis\":1000}");

    Assertions.assertTrue(this.services.captureDemand(1).inventory());
  }

  @Test
  @DisplayName("The first inventory read is answered from the next capture")
  void theFirstInventoryReadIsAnsweredFromTheNextCapture() {
    this.services.tick(
        SnapshotFixtures.inWorld()
            .withWorldState(null, SnapshotFixtures.blockTarget(), SnapshotFixtures.world()),
        SnapshotFixtures.profileSource());

    CompletableFuture<CommandResult> answer =
        Assertions.assertInstanceOf(
                CommandResult.Deferred.class,
                this.dispatch(InventoryStateCommandHandler.COMMAND, "{}"))
            .future();
    Assertions.assertNull(answer.getNow(null));
    this.services.tick(SnapshotFixtures.inWorld(), SnapshotFixtures.profileSource());

    Assertions.assertTrue(
        CommandFixtures.resultOf(answer.getNow(null)).get("available").getAsBoolean());
  }

  private int payloadBytes(String command) {
    return MessageCodec.toJson(this.dispatch(command, ConnectionMode.SINGLEPLAYER))
        .getBytes(StandardCharsets.UTF_8)
        .length;
  }

  private CommandResult dispatch(String command, String params) {
    return this.services
        .commandDispatcher()
        .dispatch(
            CommandFixtures.context(ConnectionMode.SINGLEPLAYER),
            new RequestMessage("r1", command, JsonParser.parseString(params).getAsJsonObject()));
  }

  private JsonObject dispatch(String command, ConnectionMode connectionMode) {
    return CommandFixtures.resultOf(
        this.services
            .commandDispatcher()
            .dispatch(
                CommandFixtures.context(connectionMode),
                new RequestMessage("r1", command, new JsonObject())));
  }
}
