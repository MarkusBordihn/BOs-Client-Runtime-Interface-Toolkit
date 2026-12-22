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

package de.markusbordihn.clientruntimeinterfacetoolkit.contract;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.ASSERTION_FAILED;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.PAYLOAD_TOO_LARGE;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.POLICY_DENIED;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.QUEUE_FULL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.RATE_LIMITED;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.TIMEOUT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.array;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.arrayOf;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.object;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import de.markusbordihn.clientruntimeinterfacetoolkit.action.ActionParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserPairCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.browser.BrowserRevokeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CompareCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ItemCaptureCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopBlockBreakCheckCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopDataCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopDifficultyCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopEntityClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopSceneResetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopFillCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGiveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGameModeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopGameRulesCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopInventoryClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopRemoveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopRequestValidator;
import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopResponses;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ActionParam;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraTrackAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiDragAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiHoverAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiTypeAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseScrollAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerWalkAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ReleaseAllAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.browser.PairingAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ItemCaptureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.BlockPositionField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.RecordingStatusField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ShapeName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.BlockBreakRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopDataRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSceneResetRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardObjectiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardTeamRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopWeatherRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardDisplaySlot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardObjectiveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardRenderType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardTeamAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.TeamColor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.TeamVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gamecommand.GameCommandRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetRole;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.TurnPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.lifecycle.WorldType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CameraPerspective;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.CloudMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.HudVisibility;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.ParticleLevel;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderProfilePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettingKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.RenderSettings;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.render.WeatherKind;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.SessionAccessScope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockSide;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.Difficulty;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.window.WindowState;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CursorPaths;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputRouter;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.ClientQuitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldCreateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldJoinCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldLeaveCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldListCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.lifecycle.WorldOpenCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.ChatClearCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderProfileCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsResetCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.render.RenderSettingsService;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackSelectCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourcePackService;
import de.markusbordihn.clientruntimeinterfacetoolkit.resources.ResourceResponses;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.SessionLabelCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.SessionLabelService;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntitiesStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ItemModelStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.window.GameWindowService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CommandContracts {

  private static final String ALWAYS_EMPTY_REFUSALS =
      "Always empty, only render.settings.set reports settings it could not apply.";
  private static final String LOADED_AREA_NOTE =
      "Unloaded chunks of a box spanning at most "
          + CoopProtocol.MAX_LOADED_CHUNKS_PER_REQUEST
          + " chunks are loaded first and stay loaded for 2 seconds; a larger box must be loaded.";

  private static final String SCOREBOARD_NAME_NOTE =
      "Letters, digits and _ - . + only, at most "
          + CoopRequestValidator.MAX_SCOREBOARD_NAME_LENGTH
          + " characters, so slash commands can still address it.";

  private static final String SCOREBOARD_TEXT_NOTE =
      "Plain text of at most " + CoopRequestValidator.MAX_SCOREBOARD_TEXT_LENGTH + " characters.";

  public static final CommandContract STATUS =
      CommandContract.of(
              "status.get",
              "Reports api version, loader, runtime profile and the capabilities active right now.")
          .withResult(
              of("apiVersion", STRING),
              of("toolkitVersion", STRING),
              of("minecraftVersion", STRING),
              of("loader", STRING),
              array("mods", STRING).noting("Ids of every mod the loader loaded, sorted."),
              array("modLoadingWarnings", STRING)
                  .noting("Warnings Forge reported while loading mods, none on Fabric."),
              of("runtimeProfile", STRING),
              of("controlAccess", STRING),
              of("connectionMode", STRING),
              of("worldLoaded", BOOLEAN),
              of("playerAvailable", BOOLEAN),
              of("sessionLabel", STRING)
                  .orNull()
                  .noting("Set by session.label for the asking session, null over plain HTTP."),
              arrayOf("capabilities", ShapeName.CAPABILITY),
              object("limits", ShapeName.LIMITS),
              arrayOf("grantedOrigins", ShapeName.GRANTED_ORIGIN),
              object("cooperation", ShapeName.COOPERATION),
              of("multiplayerConsent", STRING)
                  .noting(
                      "Why this client may be controlled on a multiplayer server: none,"
                          + " loopback_server, server_marker or server_grant."));

  public static final CommandContract CONTRACT =
      CommandContract.of(
              ContractCommandHandler.COMMAND,
              "Describes every command, event, error code and capability this client exposes; the"
                  + " same document ships as contract/api-v1.json inside the mod jar.")
          .withParams(
              of(ContractCommandHandler.PARAM_CAPABILITY, STRING)
                  .optional()
                  .noting(
                      "Keeps the commands of that capability and drops every other one, so a"
                          + " generator for one area reads one area."))
          .withResult(
              of("apiVersion", STRING),
              of("stability", STRING),
              array("commands", OBJECT),
              arrayOf("events", ShapeName.EVENT),
              array("errors", OBJECT),
              arrayOf("capabilities", ShapeName.CAPABILITY),
              of("shapes", OBJECT),
              of("stateSections", OBJECT))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract DIAGNOSTICS =
      CommandContract.of(
              "diagnostics.get",
              "Reports uptime, queue depths, latency percentiles and drop counters.")
          .withResult(
              of("uptimeMillis", INTEGER),
              object("snapshot", ShapeName.DIAGNOSTICS_SNAPSHOT),
              object("requests", ShapeName.DIAGNOSTICS_REQUESTS),
              object("executor", ShapeName.DIAGNOSTICS_EXECUTOR),
              object("actions", ShapeName.DIAGNOSTICS_ACTIONS),
              object("events", ShapeName.DIAGNOSTICS_EVENTS),
              object("sessions", ShapeName.DIAGNOSTICS_SESSIONS));

  public static final CommandContract SESSION_ROTATE =
      CommandContract.of(
              SessionRotateCommandHandler.COMMAND,
              "Replaces the session secret and rewrites the discovery file.")
          .withResult(of("secret", STRING), of("rotatedAt", STRING));

  public static final CommandContract SESSION_LABEL =
      CommandContract.of(
              SessionLabelCommandHandler.COMMAND,
              "Names this session, for example after the test suite, in the profile banner and in"
                  + " status.get. The name is display text only and never grants anything.")
          .withParams(
              of(SessionLabelCommandHandler.PARAM_NAME, STRING)
                  .noting(
                      "At most "
                          + SessionLabelService.MAXIMUM_LENGTH
                          + " characters; formatting codes, control, bidirectional and invisible"
                          + " characters are removed. A granted browser page is refused."))
          .withResult(of(SessionLabelCommandHandler.PARAM_NAME, STRING))
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  public static final CommandContract BROWSER_PAIR =
      CommandContract.of(
              BrowserPairCommandHandler.COMMAND,
              "Pairs the browser origin of this session with the client.")
          .withParams(
              of("action", STRING)
                  .allowing(PairingAction.class)
                  .noting(
                      "request shows a short code on the client's own screen and answers only the"
                          + " pairing id, confirm exchanges that code for an observing grant bound"
                          + " to the same origin, and allow lets a session holding the session"
                          + " secret grant a waiting pairing without the code."),
              of("pairingId", STRING).optional().noting("Required for confirm and allow."),
              of("code", STRING).optional().noting("Required for confirm."))
          .withResult(
              of("action", STRING).allowing(PairingAction.class),
              of("origin", STRING),
              of("pairingId", STRING),
              of("expiresAt", STRING),
              of("token", STRING).orNull(),
              of("accessScope", STRING).orNull().allowing(SessionAccessScope.class))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, RATE_LIMITED);

  public static final CommandContract BROWSER_REVOKE =
      CommandContract.of(
              BrowserRevokeCommandHandler.COMMAND,
              "Ends the grant of a browser origin and closes every session opened under it.")
          .withParams(of("origin", STRING))
          .withResult(
              of("revoked", BOOLEAN),
              of("origin", STRING),
              arrayOf("grantedOrigins", ShapeName.GRANTED_ORIGIN))
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  public static final CommandContract STATE_PLAYER =
      CommandContract.of("state.player.get", "Reads position, rotation, vitals and movement.")
          .withResult(stateResult(object("player", ShapeName.PLAYER).orNull()));

  public static final CommandContract STATE_HOTBAR =
      CommandContract.of("state.hotbar.get", "Reads the nine hotbar slots and the selection.")
          .withResult(stateResult(object("hotbar", ShapeName.HOTBAR).orNull()));

  public static final CommandContract STATE_INVENTORY =
      CommandContract.of(
              InventoryStateCommandHandler.COMMAND,
              "Reads all inventory slots and the carried stack.")
          .withResult(stateResult(object("inventory", ShapeName.INVENTORY).orNull()))
          .withErrors(TIMEOUT);

  public static final CommandContract STATE_TARGET =
      CommandContract.of("state.target.get", "Reads the block or entity under the crosshair.")
          .withResult(stateResult(object("target", ShapeName.TARGET).orNull()));

  public static final CommandContract STATE_WORLD =
      CommandContract.of(
              "state.world.get", "Reads dimension, time, weather, difficulty and spawn point.")
          .withResult(stateResult(object("world", ShapeName.WORLD).orNull()));

  public static final CommandContract STATE_BLOCK =
      CommandContract.of(
              BlockStateCommandHandler.COMMAND,
              "Reads the id and the properties of the block at a position.")
          .withAvailability(CommandAvailability.SINGLEPLAYER, CommandAvailability.SERVER_GRANTED)
          .withParams(
              of(BlockPositionField.X.wireName(), INTEGER)
                  .noting(
                      "The host of a singleplayer world reads blocks directly; on another server"
                          + " this needs a server that runs the toolkit and grants this client"
                          + " cooperation."),
              of(BlockPositionField.Y.wireName(), INTEGER),
              of(BlockPositionField.Z.wireName(), INTEGER))
          .withResult(stateResult(object("block", ShapeName.BLOCK_STATE)))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract STATE_ENTITIES =
      CommandContract.of(
              EntitiesStateCommandHandler.COMMAND,
              "Lists the entities around the player, nearest first; players are never listed.")
          .withAvailability(CommandAvailability.SINGLEPLAYER, CommandAvailability.SERVER_GRANTED)
          .withParams(
              of(EntitiesStateCommandHandler.PARAM_RADIUS, INTEGER)
                  .optional()
                  .noting(
                      "Blocks around the player, 1 to "
                          + EntityQuery.MAXIMUM_RADIUS
                          + ", "
                          + EntityQuery.DEFAULT_RADIUS
                          + " when omitted. Like state.block.get this needs the host of a"
                          + " singleplayer world or a server that grants this client cooperation."),
              of(EntitiesStateCommandHandler.PARAM_TYPE, STRING)
                  .optional()
                  .noting("Keeps one entity type, for example minecraft:villager."),
              of(EntitiesStateCommandHandler.PARAM_UUID, STRING).optional(),
              of(EntitiesStateCommandHandler.PARAM_CUSTOM_NAME, STRING)
                  .optional()
                  .noting(
                      "Keeps entities whose name tag reads exactly this text, to find the uuid"
                          + " that a follow or entity target needs."),
              of(EntitiesStateCommandHandler.PARAM_MAX_RESULTS, INTEGER)
                  .optional()
                  .noting(
                      "1 to "
                          + EntityQuery.MAXIMUM_RESULTS
                          + ", "
                          + EntityQuery.DEFAULT_RESULTS
                          + " when omitted; truncated reports that more matched."))
          .withResult(
              stateResult(
                  of(ResponseField.TRUNCATED, BOOLEAN), arrayOf("entities", ShapeName.ENTITY)))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract STATE_ITEM_MODEL =
      CommandContract.of(
              ItemModelStateCommandHandler.COMMAND,
              "Reads the textures the GUI model of an item draws and the packs they come from."
                  + " Needs a loaded world.")
          .withParams(
              of(ItemModelStateCommandHandler.PARAM_ITEM, STRING)
                  .noting("A registered item id, for example minecraft:diamond."))
          .withResult(stateResult(object("itemModel", ShapeName.ITEM_MODEL)))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract RESOURCES_PACKS_GET =
      CommandContract.of(
              ResourcePackService.GET_COMMAND,
              "Lists the resource packs the client can load and the ones it loads, after looking"
                  + " for new files in the resourcepacks folder.")
          .withResult(resourcePackListing())
          .withErrors(QUEUE_FULL, TIMEOUT);

  public static final CommandContract STATE_SCREEN =
      CommandContract.of(
              "state.screen.get",
              "Reads the open screen together with window, cursor and presentation.")
          .withResult(
              stateResult(
                  object("screen", ShapeName.SCREEN),
                  object("window", ShapeName.WINDOW),
                  object("cursor", ShapeName.CURSOR),
                  object("presentation", ShapeName.PRESENTATION)
                      .noting("The HUD and the camera perspective the next frame draws.")));

  public static final CommandContract STATE_PROFILE =
      CommandContract.of(
              "state.profile.get", "Reads the local player profile with skin and cape textures.")
          .withResult(
              of(ResponseField.AVAILABLE, BOOLEAN),
              of(ResponseField.SCOPE, STRING),
              object("profile", ShapeName.PROFILE).orNull());

  public static final CommandContract STATE_BUNDLE =
      CommandContract.of(
              BundledStateCommandHandler.COMMAND, "Reads several state sections in one request.")
          .withParams(array("include", STRING).allowing(StateSection.class))
          .withResult(
              stateResult(
                  object(ResponseField.STATE, ShapeName.STATE_BUNDLE),
                  array(ResponseField.UNAVAILABLE, STRING).allowing(StateSection.class)))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract STATE_GUI =
      CommandContract.of(
              GuiStateCommandHandler.COMMAND,
              "Lists the widgets and container slots of the open screen.")
          .withParams(
              of("includeInvisible", BOOLEAN).optional(),
              of("maxDepth", INTEGER).optional(),
              of("maxWidgets", INTEGER)
                  .optional()
                  .noting("Asks for a smaller answer than the configured cap."))
          .withResult(
              of(ResponseField.SEQUENCE, INTEGER),
              of(ResponseField.AVAILABLE, BOOLEAN),
              of(ResponseField.SCOPE, STRING),
              of(ResponseField.TRUNCATED, BOOLEAN),
              of("frameObserved", BOOLEAN)
                  .noting(
                      "False until the first screen was drawn, where clipped rests on the"
                          + " enclosing scroll list alone."),
              object("screen", ShapeName.SCREEN),
              arrayOf("widgets", ShapeName.GUI_WIDGET),
              arrayOf("slots", ShapeName.GUI_SLOT))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract CAPTURE_SCREENSHOT =
      CommandContract.of(
              ScreenshotCommandHandler.COMMAND, "Captures the current frame as an image.")
          .withParams(
              of("space", STRING).optional().allowing(CoordinateSpace.class),
              of("maxWidth", INTEGER).optional().noting("Scales the cut region."),
              of("format", STRING).optional().allowing("png", "jpeg", "auto"),
              of("transfer", STRING)
                  .optional()
                  .allowing("binary", "base64", "file", "retain")
                  .noting(
                      "file stores the image in evidence/captures next to the run bundles and"
                          + " answers with its path below the game directory and a url for GET"
                          + " /api/v1/evidence; it needs evidence enabled, never joins the bundle"
                          + " of a running run, and the newest 200 are kept. retain encodes"
                          + " nothing and keeps the frame in the client for "
                          + CompareCommandHandler.COMMAND
                          + ", the newest 8 are kept."),
              object("crop", ShapeName.CAPTURE_CROP)
                  .optional()
                  .noting(
                      "Cuts a region out of the frame, read in the space of the request, so GUI"
                          + " pixels unless space is window."),
              of("cropTo", STRING)
                  .optional()
                  .allowing(CropTarget.class)
                  .noting(
                      "screen cuts the panel of the open screen out of the frame: a container"
                          + " screen, or a mod screen with leftPos, topPos, imageWidth and"
                          + " imageHeight fields. Any other screen keeps the whole frame;"
                          + " image.crop tells which. Exclusive with crop."),
              of("frameId", STRING)
                  .optional()
                  .noting(
                      "Encodes a frame kept with transfer retain instead of capturing a new one;"
                          + " refuses space, maxWidth, crop and cropTo."))
          .withResult(
              of(ResponseField.SEQUENCE, INTEGER),
              of(ResponseField.GAME_TICK, INTEGER).orNull(),
              of(ResponseField.CAPTURED_AT, STRING),
              object("image", ShapeName.CAPTURE_IMAGE),
              object("window", ShapeName.CAPTURE_WINDOW),
              object("screen", ShapeName.CAPTURE_SCREEN))
          .withErrors(INVALID_PARAMS, PAYLOAD_TOO_LARGE, TIMEOUT);

  public static final CommandContract CAPTURE_COMPARE =
      CommandContract.of(
              CompareCommandHandler.COMMAND,
              "Compares a new frame with a retained one and reports where it changed.")
          .withParams(
              of("baseline", STRING)
                  .noting(
                      "The frameId of a capture.screenshot with transfer retain; the new frame is"
                          + " captured with its space, crop and maxWidth."),
              of("tolerance", INTEGER)
                  .optional()
                  .noting("Allowed difference per color channel, 0 to 255, defaults to 0."),
              of("minimumClusterSize", INTEGER)
                  .optional()
                  .noting(
                      "Ignores changed areas smaller than this many touching frame pixels, such as"
                          + " drifting clouds, in changedPixels, changedBounds and awaitStable."
                          + " 1 to "
                          + CompareRequest.MAXIMUM_CLUSTER_SIZE
                          + ", defaults to 1."),
              object("region", ShapeName.CAPTURE_CROP)
                  .optional()
                  .noting("Limits the comparison, read in the space of the baseline like crop."),
              of("regionTo", STRING)
                  .optional()
                  .allowing(CropTarget.class)
                  .noting(
                      "screen limits the comparison to the screen panel open in the baseline, as"
                          + " cropTo finds it. Exclusive with region."),
              object("awaitStable", ShapeName.CAPTURE_STABLE)
                  .optional()
                  .noting("Captures until this many frames in a row are equal, then compares."),
              object("awaitRatio", ShapeName.CAPTURE_RATIO)
                  .optional()
                  .noting(
                      "Captures until the changed ratio reaches a bound, then answers;"
                          + " exclusive with awaitStable."),
              of("retain", BOOLEAN)
                  .optional()
                  .noting("Keeps the new frame as well, as a later baseline or as evidence."))
          .withResult(
              of(ResponseField.SEQUENCE, INTEGER),
              of(ResponseField.GAME_TICK, INTEGER).orNull(),
              of(ResponseField.CAPTURED_AT, STRING),
              object("comparison", ShapeName.CAPTURE_COMPARISON))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract CAPTURE_ITEM =
      CommandContract.of(
              ItemCaptureCommandHandler.COMMAND,
              "Renders one item offscreen on a transparent background, as the GUI draws it."
                  + " Needs a loaded world.")
          .withParams(
              of("item", STRING).noting("A registered item id, for example minecraft:diamond."),
              of("size", INTEGER)
                  .optional()
                  .noting(
                      "Edge length in pixels, "
                          + ItemCaptureRequest.MINIMUM_SIZE
                          + " to "
                          + ItemCaptureRequest.MAXIMUM_SIZE
                          + ", defaults to "
                          + ItemCaptureRequest.DEFAULT_SIZE
                          + "."),
              of("transfer", STRING)
                  .optional()
                  .allowing("binary", "base64", "file")
                  .noting("Works as in " + ScreenshotCommandHandler.COMMAND + "."))
          .withResult(
              of(ResponseField.SEQUENCE, INTEGER),
              of(ResponseField.GAME_TICK, INTEGER).orNull(),
              of(ResponseField.CAPTURED_AT, STRING),
              object("image", ShapeName.CAPTURE_IMAGE)
                  .noting("Always png in space window at scale 1, so the background stays clear."),
              object("window", ShapeName.CAPTURE_WINDOW),
              object("screen", ShapeName.CAPTURE_SCREEN))
          .withErrors(INVALID_PARAMS, PAYLOAD_TOO_LARGE, TIMEOUT);

  public static final CommandContract EVENTS_SUBSCRIBE =
      CommandContract.of(
              EventSubscribeCommandHandler.COMMAND,
              "Subscribes the session to event families or single event names.")
          .withParams(
              array("families", STRING)
                  .optional()
                  .allowing(EventFamily.SUBSCRIBABLE)
                  .noting(
                      "The companion family is not part of this selection, it is subscribed with "
                          + CompanionSubscribeCommandHandler.COMMAND
                          + "."),
              array("events", STRING).optional().allowing(EventName.SUBSCRIBABLE))
          .withResult(
              array("subscribed", STRING), array("events", STRING), of("queueCapacity", INTEGER))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract EVENTS_UNSUBSCRIBE =
      CommandContract.of(
              EventUnsubscribeCommandHandler.COMMAND,
              "Removes event families or single event names from the subscription.")
          .withParams(
              array("families", STRING).optional().allowing(EventFamily.SUBSCRIBABLE),
              array("events", STRING).optional().allowing(EventName.SUBSCRIBABLE))
          .withResult(array("subscribed", STRING), array("events", STRING))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract COMPANION_SUBSCRIBE =
      CommandContract.of(
              CompanionSubscribeCommandHandler.COMMAND,
              "Sends the companion.state event at a fixed rate for as long as the session lives.")
          .withParams(
              of(CompanionSubscribeCommandHandler.PARAM_RATE_PER_SECOND, INTEGER)
                  .optional()
                  .noting(
                      "Clamped to companionFeedMaxRatePerSecond of the status limits. A frame equal"
                          + " to the one before is not sent, so a still client is silent."))
          .withResult(
              of("event", STRING),
              of("ratePerSecond", INTEGER).noting("The rate the feed actually runs at."),
              of("queueCapacity", INTEGER))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract COMPANION_UNSUBSCRIBE =
      CommandContract.of(
              "companion.unsubscribe",
              "Stops the companion feed of this session and leaves an event subscription alone.")
          .withResult(of("event", STRING));

  public static final CommandContract WAIT_UNTIL =
      CommandContract.of(
              WaitCommandHandler.COMMAND, "Waits until the given conditions hold or time runs out.")
          .withParams(
              arrayOf("all", ShapeName.WAIT_CONDITION)
                  .optional()
                  .noting(
                      "Exactly one of all and any is required, and every entry names exactly one"
                          + " condition."),
              arrayOf("any", ShapeName.WAIT_CONDITION).optional(),
              array("include", STRING)
                  .optional()
                  .allowing(StateSection.class)
                  .noting("Adds the state the wait matched on to the answer."),
              of("timeoutMillis", INTEGER)
                  .optional()
                  .noting(
                      "May not exceed maxWaitTimeoutMillis of the status limits and defaults to it;"
                          + " a longer wait is repeated by the caller."))
          .withResult(
              of("satisfied", BOOLEAN),
              of(ResponseField.SEQUENCE, INTEGER),
              of("elapsedMillis", INTEGER),
              array("matched", INTEGER)
                  .noting(
                      "The conditions that held, as indexes from 0 in the order of the"
                          + " request."),
              of(ResponseField.CAPTURED_AT, STRING).optional(),
              object(ResponseField.STATE, ShapeName.STATE_BUNDLE).optional(),
              array(ResponseField.UNAVAILABLE, STRING).optional().allowing(StateSection.class))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract WAIT_CANCEL =
      CommandContract.of(
              "wait.cancel",
              "Ends every wait.until of this session that still waits; each of them answers"
                  + " POLICY_DENIED.")
          .withResult(of("cancelled", INTEGER));

  public static final CommandContract ASSERT_STATE =
      CommandContract.of(
              AssertStateCommandHandler.COMMAND,
              "Checks the conditions of wait.until once, without waiting.")
          .withParams(
              arrayOf("all", ShapeName.WAIT_CONDITION)
                  .optional()
                  .noting(
                      "Exactly one of all and any is required. A failed check answers"
                          + " ASSERTION_FAILED and carries the expected and the actual value of"
                          + " every condition."),
              arrayOf("any", ShapeName.WAIT_CONDITION).optional(),
              of(AssertStateCommandHandler.PARAM_RECORD_FAILURE, BOOLEAN)
                  .optional()
                  .noting(
                      "Defaults to true, which names a failed check as the failure of the open"
                          + " run. Set it to false to only look."))
          .withResult(
              of(ResponseField.SEQUENCE, INTEGER), arrayOf("conditions", ShapeName.ASSERT_OUTCOME))
          .withErrors(INVALID_PARAMS, ASSERTION_FAILED, TIMEOUT);

  public static final CommandContract RUN_BEGIN =
      CommandContract.of(
              RunBeginCommandHandler.COMMAND,
              "Starts a test run on this session and records actions, events and snapshots until"
                  + " run.end.")
          .withParams(of("name", STRING), array("tags", STRING).optional())
          .withResult(
              of("runId", STRING)
                  .noting(
                      "A session that closes while its run is open ends the run as ABORTED and"
                          + " writes the evidence bundle, so a driver that dies leaves its evidence"
                          + " behind."),
              of("name", STRING),
              array("tags", STRING),
              of("startedAt", STRING))
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  public static final CommandContract RUN_CHECKPOINT =
      CommandContract.of(
              RunCheckpointCommandHandler.COMMAND, "Marks a named point of the running test.")
          .withParams(
              of("name", STRING),
              of("screenshot", BOOLEAN)
                  .optional()
                  .noting("Stores an image in the evidence folder of the run."))
          .withResult(
              of("runId", STRING),
              of("name", STRING),
              of(ResponseField.SEQUENCE, INTEGER),
              of(ResponseField.GAME_TICK, INTEGER).orNull(),
              of("screenshot", STRING).optional())
          .withErrors(INVALID_PARAMS, POLICY_DENIED, TIMEOUT);

  public static final CommandContract RUN_END =
      CommandContract.of(RunEndCommandHandler.COMMAND, "Ends the test run.")
          .withParams(
              of("status", STRING)
                  .optional()
                  .allowing(RunStatus.class)
                  .noting("Every status except PASS writes an evidence bundle."),
              of("reason", STRING).optional(),
              of("keepEvidence", BOOLEAN)
                  .optional()
                  .noting("Writes an evidence bundle for a passing run as well."))
          .withResult(
              of("runId", STRING),
              of("status", STRING).allowing(RunStatus.class),
              of("durationMillis", INTEGER),
              of("evidencePath", STRING)
                  .optional()
                  .noting(
                      "Relative to the game directory; its last segment addresses the same bundle"
                          + " under GET /api/v1/evidence/, which reads a file of it without a shared"
                          + " file system."))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, TIMEOUT);

  public static final CommandContract RECORDING_PROVIDERS =
      CommandContract.of(
              "recording.providers",
              "Lists every installed recording provider with the state it reports right now.")
          .withResult(
              arrayOf("providers", ShapeName.RECORDING_STATUS)
                  .noting(
                      "A provider whose tool is not running answers unavailable with a detail"
                          + " instead of disappearing."),
              of("selected", STRING)
                  .orNull()
                  .noting("Null while recording.start falls back to builtIn."),
              of("builtIn", STRING));

  public static final CommandContract RECORDING_SELECT =
      CommandContract.of(
              RecordingSelectCommandHandler.COMMAND,
              "Picks the provider a later recording.start without provider uses.")
          .withParams(
              of("provider", STRING)
                  .noting(
                      "The answer is the state of the picked provider, which stays unavailable if"
                          + " its tool is not running."))
          .withResult(recordingResult())
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  public static final CommandContract RECORDING_START =
      CommandContract.of(
              RecordingStartCommandHandler.COMMAND,
              "Starts the recording provider for the running test.")
          .withParams(
              of("provider", STRING)
                  .optional()
                  .noting(
                      "Without it the provider of recording.select records, and without a selection"
                          + " the built-in screenshot provider. A provider recording the game"
                          + " window is refused while that window is minimized."),
              of("preset", STRING)
                  .optional()
                  .allowing(RecordingPreset.class)
                  .noting(
                      "Size and frame rate of a provider recording the game window. Without it such"
                          + " a provider uses recording_preset, any other provider unchanged. A"
                          + " preset larger than the monitor is refused; window and frame rate limit"
                          + " return when the recording ends."))
          .withResult(
              recordingResult(
                  of("runId", STRING)
                      .noting(
                          "The recording belongs to the session that started it and stops when that"
                              + " session closes."),
                  array("providers", STRING),
                  of("preset", STRING).allowing(RecordingPreset.class),
                  of("displayMode", STRING)
                      .orNull()
                      .allowing(RecordingDisplayMode.class)
                      .noting("How the game window is shown while recording; null for unchanged.")))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RECORDING_MARKER =
      CommandContract.of(
              RecordingMarkerCommandHandler.COMMAND,
              "Sends a labelled marker to the running recording provider.")
          .withParams(of("label", STRING))
          .withResult(
              recordingResult(
                  of("label", STRING)
                      .noting(
                          "The answer reports what the provider knew at the time of the call, never"
                              + " that the marker is stored."),
                  of("timecode", STRING)
                      .orNull()
                      .noting(
                          "The position in the recording at the marker, as the provider reports"
                              + " it. Null when the provider keeps no timecode.")))
          .withErrors(INVALID_PARAMS, POLICY_DENIED);

  public static final CommandContract RECORDING_STOP =
      CommandContract.of("recording.stop", "Stops the running recording provider.")
          .withResult(
              recordingResult(
                  of("outputPath", STRING)
                      .orNull()
                      .noting(
                          "The file the provider wrote, as the provider reports it. Null when the"
                              + " provider writes no single file or does not report one.")));

  public static final CommandContract COMMAND_RUN =
      CommandContract.of(
              GameCommandRunCommandHandler.COMMAND, "Sends a game command as the local player.")
          .withParams(of("command", STRING))
          .withResult(
              of("sent", BOOLEAN)
                  .noting(
                      "True means the command left the client, never that the server accepted or"
                          + " executed it."),
              of("command", STRING),
              of("root", STRING),
              of("releasedBy", STRING).orNull(),
              of(ResponseField.SEQUENCE, INTEGER))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract CLIENT_QUIT =
      CommandContract.of(
              ClientQuitCommandHandler.COMMAND,
              "Stops the client the way its quit button does, once this answer has left the client.")
          .withResult(
              of("stopping", BOOLEAN)
                  .noting(
                      "The toolkit writes shutdown.json next to the discovery file while it stops,"
                          + " so a runner tells an ordinary quit from a client that crashed or was"
                          + " killed."))
          .withErrors(POLICY_DENIED, QUEUE_FULL);

  public static final CommandContract WORLD_CREATE =
      CommandContract.of(
              WorldCreateCommandHandler.COMMAND,
              "Creates a new singleplayer world from the menu and starts loading it; wait for"
                  + " worldLoaded before the next step.")
          .withParams(
              of(WorldCreateCommandHandler.PARAM_NAME, STRING)
                  .optional()
                  .noting(
                      "The world name shown in the world list, at most "
                          + WorldCreateCommandHandler.MAXIMUM_NAME_LENGTH
                          + " characters. Defaults to "
                          + WorldCreateCommandHandler.DEFAULT_NAME
                          + "."),
              of(WorldCreateCommandHandler.PARAM_TYPE, STRING)
                  .optional()
                  .allowing(WorldType.class)
                  .noting(
                      "Defaults to flat. void leaves a single platform to stand on, and only normal"
                          + " generates structures."),
              of(WorldCreateCommandHandler.PARAM_GAME_MODE, STRING)
                  .optional()
                  .allowing(GameMode.class)
                  .noting("Defaults to creative."),
              of(WorldCreateCommandHandler.PARAM_DIFFICULTY, STRING)
                  .optional()
                  .allowing(Difficulty.class)
                  .noting("Defaults to peaceful."),
              of(WorldCreateCommandHandler.PARAM_SEED, INTEGER)
                  .optional()
                  .noting("Without it the client picks one and reports it back."),
              of(WorldCreateCommandHandler.PARAM_CHEATS, BOOLEAN)
                  .optional()
                  .noting("Defaults to true, so the session can run game commands."),
              of(WorldCreateCommandHandler.PARAM_GAME_RULES, OBJECT)
                  .optional()
                  .noting(
                      "Maps a game rule id such as doDaylightCycle to a boolean or a whole number,"
                          + " at most "
                          + CoopGameRulesRequest.MAX_GAME_RULES
                          + " rules. An unknown rule is rejected."))
          .withResult(
              of(WorldCreateCommandHandler.FIELD_CREATING, BOOLEAN)
                  .noting("True means loading started, never that the world is ready."),
              of(WorldCreateCommandHandler.FIELD_LEVEL_NAME, STRING),
              of(WorldCreateCommandHandler.FIELD_LEVEL_ID, STRING)
                  .noting(
                      "The save folder. An existing save is never replaced, a taken name gets a"
                          + " numbered folder instead."),
              of(WorldCreateCommandHandler.FIELD_SEED, INTEGER))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract WORLD_JOIN =
      CommandContract.of(
              WorldJoinCommandHandler.COMMAND,
              "Joins a multiplayer server from the menu the way Direct Connect does; wait for"
                  + " worldLoaded before the next step. Control there needs the server's consent,"
                  + " see multiplayerConsent of status.get.")
          .withParams(
              of(WorldJoinCommandHandler.PARAM_ADDRESS, STRING)
                  .noting(
                      "Host with an optional port, such as localhost:25565, at most "
                          + WorldJoinCommandHandler.MAXIMUM_ADDRESS_LENGTH
                          + " characters."))
          .withResult(
              of(WorldJoinCommandHandler.FIELD_JOINING, BOOLEAN)
                  .noting(
                      "True means the connection started, never that the server accepted it. A"
                          + " refused login opens the disconnected screen instead."),
              of(WorldJoinCommandHandler.FIELD_ADDRESS, STRING))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract WORLD_LEAVE =
      CommandContract.of(
              WorldLeaveCommandHandler.COMMAND,
              "Leaves the loaded world or server the way the pause menu does and opens the title"
                  + " screen; wait for worldLoaded false before the next world.create.")
          .withResult(
              of(WorldLeaveCommandHandler.FIELD_LEFT, BOOLEAN)
                  .noting(
                      "False when no world was loaded, so a test teardown may call it every time."
                          + " A world that is still loading counts as not loaded."))
          .withErrors(POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract WORLD_LIST =
      CommandContract.of(
              WorldListCommandHandler.COMMAND,
              "Lists the saved singleplayer worlds the way the world list shows them, also while a"
                  + " world is loaded.")
          .withResult(
              arrayOf(WorldListCommandHandler.FIELD_WORLDS, ShapeName.SAVED_WORLD)
                  .noting("The most recently played world first."))
          .withErrors(QUEUE_FULL, TIMEOUT);

  public static final CommandContract WORLD_OPEN =
      CommandContract.of(
              WorldOpenCommandHandler.COMMAND,
              "Opens a saved singleplayer world from the menu the way the world list does; wait for"
                  + " worldLoaded before the next step. world.leave followed by world.open enters"
                  + " the same world again, for example in the middle of a recording.")
          .withParams(
              of(WorldOpenCommandHandler.PARAM_LEVEL_ID, STRING)
                  .optional()
                  .noting(
                      "The save folder as world.list and world.create report it. Exactly one of"
                          + " levelId and name is required."),
              of(WorldOpenCommandHandler.PARAM_NAME, STRING)
                  .optional()
                  .noting(
                      "The name shown in the world list. Two worlds with that name are refused;"
                          + " open one of them by levelId instead."))
          .withResult(
              of(WorldOpenCommandHandler.FIELD_OPENING, BOOLEAN)
                  .noting("True means loading started, never that the world is ready."),
              of(WorldOpenCommandHandler.FIELD_LEVEL_ID, STRING),
              of(WorldOpenCommandHandler.FIELD_LEVEL_NAME, STRING))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RENDER_PROFILE =
      CommandContract.of(
              RenderProfileCommandHandler.COMMAND,
              "Pins the parts of the presentation that let two screenshots of the same scene differ:"
                  + " particles, clouds, day time, weather, HUD and camera perspective.")
          .withParams(
              of(RenderProfileCommandHandler.PARAM_PRESET, STRING)
                  .optional()
                  .allowing(RenderProfilePreset.class)
                  .noting(
                      "deterministic also stops the daylight and the weather cycle, so a frame"
                          + " taken now and one taken a minute later match. vanilla puts every"
                          + " changed value back, and so does the end of the session that asked for"
                          + " the profile."),
              of(RenderProfileCommandHandler.PARAM_DAY_TIME, INTEGER)
                  .optional()
                  .noting("Without it the time freezes where it stands."),
              of(RenderProfileCommandHandler.PARAM_WEATHER, STRING)
                  .optional()
                  .allowing(WeatherKind.class)
                  .noting("Without it the sky clears."),
              of(RenderProfileCommandHandler.PARAM_HUD, STRING)
                  .optional()
                  .allowing(HudVisibility.class)
                  .noting(
                      "hidden hides the whole GUI as F1 does, also behind an open screen, chat"
                          + " included, the same as gui false of render.settings and not hud"
                          + " false. Without it the HUD stays as it is."),
              of(RenderProfileCommandHandler.PARAM_PERSPECTIVE, STRING)
                  .optional()
                  .allowing(CameraPerspective.class)
                  .noting(
                      "back and front are the third person views of the perspective key. Without"
                          + " it the perspective stays as it is."))
          .withResult(
              object(RenderResponses.PROFILE, ShapeName.RENDER_PROFILE)
                  .noting(
                      "Time and weather need a single player world; on a server the answer carries"
                          + " a detail and worldApplied false while the client side still applies."
                          + " A living entity in frame keeps moving, because the profile pins the"
                          + " presentation and not the world, so a frame that has to repeat byte"
                          + " for byte points somewhere no mob walks through."))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RENDER_SETTINGS_SET =
      CommandContract.of(
              RenderSettingsService.SET_COMMAND,
              "Changes only the named presentation settings and keeps every other one as it is."
                  + " The end of the session that changed them puts every value back.")
          .withParams(
              of(RenderSettingKey.GUI, BOOLEAN)
                  .optional()
                  .noting("false hides the whole GUI as F1 does, also behind an open screen."),
              of(RenderSettingKey.HUD, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides hotbar, health, food, armor, air, experience, mount bars, item"
                          + " name and effects; overlays added by other mods stay visible."),
              of(RenderSettingKey.CROSSHAIR, BOOLEAN).optional(),
              of(RenderSettingKey.HAND, BOOLEAN).optional(),
              of(RenderSettingKey.CHAT, BOOLEAN)
                  .optional()
                  .noting("Hides the chat only on screen, the server still sends messages."),
              of(RenderSettingKey.NAME_TAGS, BOOLEAN)
                  .optional()
                  .noting("false hides the names above players, named mobs and armor stands."),
              of(RenderSettingKey.DAY_TIME, INTEGER)
                  .optional()
                  .noting(
                      "Ticks from "
                          + RenderProfile.MINIMUM_DAY_TIME
                          + " to "
                          + RenderProfile.MAXIMUM_DAY_TIME
                          + ". Without daylightCycle false the time moves on from there."),
              of(RenderSettingKey.DAYLIGHT_CYCLE, BOOLEAN).optional(),
              of(RenderSettingKey.WEATHER, STRING).optional().allowing(WeatherKind.class),
              of(RenderSettingKey.WEATHER_CYCLE, BOOLEAN).optional(),
              of(RenderSettingKey.PARTICLES, STRING).optional().allowing(ParticleLevel.class),
              of(RenderSettingKey.CLOUDS, STRING).optional().allowing(CloudMode.class),
              of(RenderSettingKey.TOASTS, BOOLEAN).optional(),
              of(RenderSettingKey.AUTOSAVE_INDICATOR, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides the \"Saving world\" corner indicator of an autosave, true"
                          + " shows it; Forge 1.20.1 never draws it. Without it"
                          + " show_autosave_indicator of the runtime profile decides. The screen"
                          + " shown while leaving a world stays."),
              of(RenderSettingKey.FOG, BOOLEAN).optional(),
              of(RenderSettingKey.PERSPECTIVE, STRING).optional().allowing(CameraPerspective.class),
              of(RenderSettingKey.POINTER, BOOLEAN)
                  .optional()
                  .noting(
                      "true draws a pointer where the toolkit moved the cursor on an open screen"
                          + " and a fading ring where it clicked, false hides them. Without it"
                          + " show_pointer of the runtime profile decides."),
              of(RenderSettingKey.ACTION_BAR, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides the message above the hotbar, which hud false keeps; titles"
                          + " stay visible."),
              of(RenderSettingKey.SCOREBOARD, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides the scoreboard sidebar only on screen, which hud false keeps;"
                          + " the objective stays displayed for every other player."),
              of(RenderSettingKey.BRIGHTNESS, INTEGER)
                  .optional()
                  .noting(
                      "Percent of the brightness slider from 0 (Moody) to "
                          + RenderSettings.MAXIMUM_PERCENT
                          + " (Bright). The light level of the world stays as it is."),
              of(RenderSettingKey.RENDER_DISTANCE, INTEGER)
                  .optional()
                  .noting(
                      "Chunks from "
                          + RenderSettings.MINIMUM_RENDER_DISTANCE
                          + " to "
                          + RenderSettings.MAXIMUM_DISTANCE
                          + ". A server caps it to its own view distance. Vanilla allows 16 at"
                          + " most on 32 bit Java or with less than 1 GB of memory, a larger"
                          + " value is reported unsupported there."),
              of(RenderSettingKey.SIMULATION_DISTANCE, INTEGER)
                  .optional()
                  .noting(
                      "Chunks from "
                          + RenderSettings.MINIMUM_SIMULATION_DISTANCE
                          + " to "
                          + RenderSettings.MAXIMUM_DISTANCE
                          + ". Only a single player world follows it, a server keeps its own."),
              of(RenderSettingKey.SOUND_VOLUME, INTEGER)
                  .optional()
                  .noting(
                      "Percent of the master volume, 0 mutes the client. It replaces"
                          + " master_volume_limit_percent of the runtime profile until the reset."),
              of(RenderSettingKey.SYSTEM_CURSOR, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides the cursor of the operating system over the game window, for"
                          + " a recording of the screen. Screenshots never contain it."),
              of(RenderSettingKey.GUI_SCALE, INTEGER)
                  .optional()
                  .noting(
                      "GUI scale from 0 to "
                          + RenderSettings.MAXIMUM_GUI_SCALE
                          + ", 0 is the game's automatic scale. The game shows at most the largest"
                          + " scale the window fits. The vanilla profile keeps it, the end of the"
                          + " session or a reset that names it puts the scale back. The toolkit"
                          + " never saves it to options.txt."),
              of(RenderSettingKey.RECIPE_VIEWER, BOOLEAN)
                  .optional()
                  .noting(
                      "false hides the item list of EMI, JEI and REI, true shows it. Each goes"
                          + " back to its own state at the end of the session or a reset that"
                          + " names it. The vanilla profile keeps it."))
          .withResult(
              renderSettingsListing(
                  "Settings this call could not apply. Time and weather need a single player"
                      + " world, a server owns the simulation distance, a distance this client does"
                      + " not offer stays as it is, recipeViewer needs EMI, JEI or REI, every"
                      + " other setting still applies."))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RENDER_SETTINGS_GET =
      CommandContract.of(
              RenderSettingsService.GET_COMMAND,
              "Lists the presentation settings the toolkit currently holds, from render.settings.set"
                  + " and render.profile alike.")
          .withResult(renderSettingsListing(ALWAYS_EMPTY_REFUSALS))
          .withErrors(QUEUE_FULL, TIMEOUT);

  public static final CommandContract RENDER_SETTINGS_RESET =
      CommandContract.of(
              RenderSettingsService.RESET_COMMAND,
              "Puts the named presentation settings back to the values they had before the"
                  + " toolkit changed them.")
          .withParams(
              array(RenderSettingsResetCommandHandler.PARAM_KEYS, STRING)
                  .optional()
                  .allowing(RenderSettingKey.class)
                  .noting("Without it every setting goes back."))
          .withResult(renderSettingsListing(ALWAYS_EMPTY_REFUSALS))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract CHAT_CLEAR =
      CommandContract.of(
              ChatClearCommandHandler.COMMAND,
              "Removes every message from the chat, so showing the chat again shows none of the"
                  + " messages received before.")
          .withParams(
              of(ChatClearCommandHandler.PARAM_SENT_HISTORY, BOOLEAN)
                  .optional()
                  .noting("Also forgets the messages this player sent, recalled with the up key."))
          .withResult(of(ChatClearCommandHandler.PARAM_SENT_HISTORY, BOOLEAN))
          .withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RESOURCES_PACKS_SELECT =
      CommandContract.of(
              ResourcePackService.SELECT_COMMAND,
              "Loads exactly the named resource packs in the given order and answers once the"
                  + " resource reload finished. Naming the loaded packs in their order again skips"
                  + " the reload, use resources.reload after changing a pack on disk. The client"
                  + " puts the packs back when the last"
                  + " session closes and never saves the selection to options.txt.")
          .withParams(
              array(ResourcePackSelectCommandHandler.PARAM_PACKS, STRING)
                  .noting(
                      "Pack ids, the lowest first so the last one wins, at most "
                          + ResourcePackSelectCommandHandler.MAXIMUM_PACKS
                          + ". Required and fixed packs, the server pack among them, stay loaded"
                          + " even when the list leaves them out."))
          .withResult(resourcePackListing())
          .withErrors(INVALID_PARAMS, POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract RESOURCES_RELOAD =
      CommandContract.of(
              ResourcePackService.RELOAD_COMMAND,
              "Reloads the resources of the loaded packs, as F3+T does, and answers once the"
                  + " reload finished.")
          .withResult(resourcePackListing())
          .withErrors(POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract WINDOW_SET =
      CommandContract.of(
              GameWindowService.SET_COMMAND,
              "Shows the game window windowed, maximized, minimized, fullscreen or borderless on"
                  + " its monitor. The client restores the window when the session closes.")
          .withParams(
              of(GameWindowService.PARAM_STATE, STRING)
                  .allowing(WindowState.class)
                  .noting(
                      "Leaving fullscreen completes with the next frame, so the size of the window"
                          + " can lag one frame behind the answer."))
          .withResult(windowListing())
          .withErrors(INVALID_PARAMS, POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract WINDOW_RESET =
      CommandContract.of(
              GameWindowService.RESET_COMMAND,
              "Puts the game window back the way it was before the first window.set.")
          .withResult(windowListing())
          .withErrors(POLICY_DENIED, QUEUE_FULL, TIMEOUT);

  public static final CommandContract INPUT_KEY =
      action(KeyInputAction.COMMAND, "Presses, releases or taps a key or a client key binding.")
          .withParams(
              of(ActionParam.KEY, STRING)
                  .optional()
                  .noting(
                      "Without an open screen f1, f2, f3 and the bindings key.screenshot and"
                          + " key.fullscreen answer POLICY_DENIED, because the game reads them from"
                          + " the physical keyboard only."),
              of(ActionParam.BINDING, STRING)
                  .optional()
                  .noting(
                      "Only a binding answers the key it resolved to and, in keySharedWith, every"
                          + " other binding on that key. A binding on the left, right or middle"
                          + " mouse button clicks that button, like input.mouse.button, and answers"
                          + " mouse.left, mouse.right or mouse.middle."),
              of(ActionParam.ACTION, STRING).optional().allowing(KeyAction.class),
              array(ActionParam.MODIFIERS, STRING).optional().allowing(KeyModifier.class),
              of(ActionParam.HOLD_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "Ticks until a press is released again, at most "
                          + ActionParser.MAX_HOLD_TICKS
                          + ". A binding on a mouse button pressed in the world without it is"
                          + " released after "
                          + InputRouter.DEFAULT_WORLD_MOUSE_HOLD_TICKS
                          + " ticks."))
          .withResult(
              actionResult(
                  of("key", STRING).optional(), array("keySharedWith", STRING).optional()));

  public static final CommandContract INPUT_TEXT =
      action(
              TextInputAction.COMMAND,
              "Types text into the focused edit box; use gui.type to pick the edit box or to clear"
                  + " it first.")
          .withParams(
              of(ActionParam.TEXT, STRING),
              of(ActionParam.SUBMIT, BOOLEAN)
                  .optional()
                  .noting("Confirms the text with an enter key press."))
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_MOVE =
      action(
              MouseMoveAction.COMMAND,
              "Moves the virtual cursor in gui coordinates, dragging while a mouse button is"
                  + " pressed on a screen.")
          .withParams(
              of(ActionParam.MODE, STRING).optional().allowing(MoveMode.class),
              of(ActionParam.X, NUMBER).optional(),
              of(ActionParam.Y, NUMBER).optional(),
              of(ActionParam.DELTA_X, NUMBER).optional(),
              of(ActionParam.DELTA_Y, NUMBER).optional(),
              durationTicksParam(),
              easingParam(),
              pathParam())
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_BUTTON =
      action(MouseButtonAction.COMMAND, "Presses, releases or clicks a mouse button.")
          .withParams(
              of(ActionParam.BUTTON, STRING).optional().allowing(MouseButton.class),
              of(ActionParam.ACTION, STRING).optional().allowing(MouseAction.class),
              of(ActionParam.X, NUMBER)
                  .optional()
                  .noting(
                      "Needs an open screen. Without x and y in the world the button acts on"
                          + " whatever the crosshair points at, left attacking and right using the"
                          + " held item."),
              of(ActionParam.Y, NUMBER).optional(),
              of(ActionParam.HOLD_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "Ticks until a press is released again, at most "
                          + ActionParser.MAX_HOLD_TICKS
                          + ". A press in the world without it is released after "
                          + InputRouter.DEFAULT_WORLD_MOUSE_HOLD_TICKS
                          + " ticks, so a forgotten release cannot keep the button down; a press"
                          + " on a screen stays down until its release."))
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_SCROLL =
      action(MouseScrollAction.COMMAND, "Scrolls the mouse wheel.")
          .withParams(of(ActionParam.DELTA, NUMBER))
          .withResult(actionResult());

  public static final CommandContract CAMERA_LOOK =
      action(CameraLookAction.COMMAND, "Turns the camera to or by the given angles or at a point.")
          .withParams(
              of(ActionParam.MODE, STRING).optional().allowing(MoveMode.class),
              of(ActionParam.YAW, NUMBER).optional(),
              of(ActionParam.PITCH, NUMBER).optional(),
              of(ActionParam.LOOK_AT, OBJECT)
                  .optional()
                  .noting(
                      "Turns towards the center of the block at the whole numbers x, y and z"
                          + " instead, and rules out mode, yaw, pitch and lookAtPoint."),
              of(ActionParam.FACE, STRING)
                  .optional()
                  .allowing(BlockSide.class)
                  .noting("Aims at the center of that face of the lookAt block instead."),
              of(ActionParam.LOOK_AT_POINT, OBJECT)
                  .optional()
                  .noting(
                      "Turns towards the exact point x, y and z, fractions included, and rules out"
                          + " mode, yaw and pitch."),
              of(ActionParam.TICKS, INTEGER)
                  .optional()
                  .noting(
                      "1 to "
                          + CameraLookAction.MAX_TICKS
                          + ", defaults to 1, which turns at once. More ticks spread the turn over"
                          + " that many client ticks, moving it in every rendered frame, and answer"
                          + " once it arrived. A second camera.look or camera.track of the same"
                          + " session replaces it, and it is dropped when the session closes or"
                          + " the world changes."),
              of(ActionParam.EASING, STRING)
                  .optional()
                  .allowing(Easing.class)
                  .noting(
                      "How a turn over several ticks speeds up and slows down; defaults to "
                          + CameraLookAction.DEFAULT_EASING.wireName()
                          + "."),
              of(ActionParam.PATH, STRING)
                  .optional()
                  .allowing(TurnPath.class)
                  .noting(
                      "straight by default. natural turns like a hand: yaw and pitch arrive at"
                          + " different times on a slightly bent way, the larger one runs a little"
                          + " past the target and settles back, with a barely visible tremor. A"
                          + " take replays the same curve for the same turn."))
          .withResult(
              actionResult(
                  object("eye", ShapeName.POSITION)
                      .optional()
                      .noting(
                          "The eye position the turn was computed from, answered by every turn"
                              + " the player could take."),
                  of("yaw", NUMBER).optional().noting("The yaw the turn ends at, in degrees."),
                  of("pitch", NUMBER)
                      .optional()
                      .noting("The pitch the turn ends at, in degrees, clamped to -90 and 90.")));

  public static final CommandContract CAMERA_TRACK =
      action(
              CameraTrackAction.COMMAND,
              "Keeps the camera on a point or an entity in every rendered frame while the player"
                  + " moves, and answers at once.")
          .withParams(
              of(ActionParam.LOOK_AT, OBJECT)
                  .optional()
                  .noting("Follows the center of the block at the whole numbers x, y and z."),
              of(ActionParam.FACE, STRING)
                  .optional()
                  .allowing(BlockSide.class)
                  .noting("Follows the center of that face of the lookAt block instead."),
              of(ActionParam.LOOK_AT_POINT, OBJECT)
                  .optional()
                  .noting("Follows the exact point x, y and z."),
              of(ActionParam.ENTITY, STRING)
                  .optional()
                  .noting(
                      "Follows the eyes of the entity with this UUID, which must be loaded near"
                          + " the player. The track ends when the entity unloads."),
              of(ActionParam.SMOOTHING_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "0 to "
                          + CameraTrackAction.MAX_SMOOTHING_TICKS
                          + ", defaults to "
                          + CameraTrackAction.DEFAULT_SMOOTHING_TICKS
                          + ". How far the view lags behind the target; 0 locks onto it."),
              of(ActionParam.DURATION_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "0 to "
                          + CameraTrackAction.MAX_DURATION_TICKS
                          + ", defaults to 0, which tracks until stop, the next camera.look or"
                          + " camera.track of the session, control.releaseAll, the session closing"
                          + " or the world changing."),
              of(ActionParam.STOP, BOOLEAN)
                  .optional()
                  .noting("Ends the session's track and rules out every other parameter."))
          .withResult(actionResult());

  public static final CommandContract CONTROL_PLAYER_MOVE =
      action(PlayerMoveAction.COMMAND, "Holds movement input for a number of ticks.")
          .withParams(
              of(ActionParam.FORWARD, NUMBER).optional(),
              of(ActionParam.STRAFE, NUMBER).optional(),
              of(ActionParam.JUMP, BOOLEAN).optional(),
              of(ActionParam.SNEAK, BOOLEAN).optional(),
              of(ActionParam.SPRINT, BOOLEAN).optional(),
              of(ActionParam.TICKS, INTEGER).optional())
          .withResult(actionResult());

  public static final CommandContract CONTROL_PLAYER_WALK =
      CommandContract.of(
              PlayerWalkAction.COMMAND,
              "Walks in a straight line to each of the given points and answers once the last one"
                  + " is reached. It plans no way around an obstacle.")
          .withParams(
              arrayOf(ActionParam.POINTS.wireName(), ShapeName.POSITION)
                  .noting(
                      "1 to "
                          + PlayerWalkAction.MAX_POINTS
                          + " positions of the feet, walked to in this order."),
              of(ActionParam.RADIUS, NUMBER)
                  .optional()
                  .noting(
                      PlayerWalkAction.MIN_RADIUS
                          + " to "
                          + PlayerWalkAction.MAX_RADIUS
                          + ", defaults to "
                          + PlayerWalkAction.DEFAULT_RADIUS
                          + ". The horizontal distance in blocks that counts as reached."),
              of(ActionParam.SPRINT, BOOLEAN)
                  .optional()
                  .noting(
                      "Ends shortly before the last point, so the player does not run past it."),
              of(ActionParam.SNEAK, BOOLEAN).optional(),
              of(ActionParam.JUMP, BOOLEAN)
                  .optional()
                  .noting("Defaults to true, which jumps when a block stops the player."),
              of(ActionParam.TIMEOUT_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "1 to "
                          + PlayerWalkAction.MAX_TIMEOUT_TICKS
                          + ", defaults to "
                          + PlayerWalkAction.DEFAULT_TIMEOUT_TICKS
                          + ", for the whole walk. A player that comes no closer for a second ends"
                          + " it earlier. Both answer ASSERTION_FAILED with the position, the point"
                          + " and the block in front."))
          .withResult(
              actionResult(
                  object("position", ShapeName.POSITION).noting("Where the player arrived."),
                  of("ticks", INTEGER).noting("How many client ticks the walk took.")))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, QUEUE_FULL, TIMEOUT, ASSERTION_FAILED);

  public static final CommandContract CONTROL_HOTBAR_SELECT =
      action(HotbarSelectAction.COMMAND, "Selects a hotbar slot.")
          .withParams(of(ActionParam.SLOT, INTEGER))
          .withResult(actionResult());

  public static final CommandContract CONTROL_RELEASE_ALL =
      action(
              ReleaseAllAction.COMMAND,
              "Releases every key and button the toolkit holds and stops a running camera turn.")
          .withResult(actionResult());

  public static final CommandContract GUI_CLICK =
      guiAction(GuiClickAction.COMMAND, "Clicks a widget or container slot of the open screen.")
          .withParams(
              of(ActionParam.TARGET, OBJECT).optional(),
              of(ActionParam.ID, STRING)
                  .optional()
                  .noting(
                      "The id from state.gui.get is the only target that stays unique when several"
                          + " widgets carry the same text; an ambiguous match answers with the ids"
                          + " it found."),
              of(ActionParam.TEXT, STRING).optional(),
              of(ActionParam.TRANSLATION_KEY, STRING).optional(),
              of(ActionParam.ROLE, STRING)
                  .optional()
                  .allowing(WidgetRole.class)
                  .noting("Matches the role state.gui.get reports, e.g. the second checkbox."),
              of(ActionParam.INDEX, INTEGER)
                  .optional()
                  .noting(
                      "Picks one of several matches by their order in state.gui.get and needs text,"
                          + " translationKey or role."),
              of(ActionParam.SLOT, INTEGER).optional(),
              of(ActionParam.X, NUMBER).optional(),
              of(ActionParam.Y, NUMBER).optional(),
              of(ActionParam.BUTTON, STRING).optional().allowing(MouseButton.class),
              array(ActionParam.MODIFIERS, STRING)
                  .optional()
                  .allowing(KeyModifier.class)
                  .noting("A slot takes shift only, which moves its stack at once."),
              of(ActionParam.WAIT_TICKS, INTEGER).optional(),
              durationTicksParam(),
              easingParam(),
              pathParam(),
              onScreenParam(),
              of(ActionParam.EXPECT_SCREEN, STRING)
                  .optional()
                  .noting(
                      "Names the screen the click has to lead to, none the closed screen; another"
                          + " screen answers ASSERTION_FAILED instead of a result."));

  public static final CommandContract GUI_DRAG =
      guiAction(
              GuiDragAction.COMMAND,
              "Presses a mouse button on one widget or slot and releases it on another.")
          .withParams(
              of(ActionParam.FROM, OBJECT)
                  .noting(
                      "Where the button goes down, with the fields of target in gui.click; the"
                          + " widget has to be active."),
              of(ActionParam.TO, OBJECT)
                  .noting(
                      "Where the button comes up, with the fields of target in gui.click; x and y"
                          + " drop it on a free spot."),
              of(ActionParam.BUTTON, STRING).optional().allowing(MouseButton.class),
              of(ActionParam.WAIT_TICKS, INTEGER).optional(),
              durationTicksParam(),
              easingParam(),
              pathParam(),
              onScreenParam());

  public static final CommandContract GUI_HOVER =
      guiAction(GuiHoverAction.COMMAND, "Moves the virtual cursor onto a widget or slot.")
          .withParams(
              of(ActionParam.TARGET, OBJECT).optional(),
              of(ActionParam.ID, STRING).optional(),
              of(ActionParam.TEXT, STRING).optional(),
              of(ActionParam.TRANSLATION_KEY, STRING).optional(),
              of(ActionParam.ROLE, STRING).optional().allowing(WidgetRole.class),
              of(ActionParam.INDEX, INTEGER)
                  .optional()
                  .noting(
                      "Picks one of several widgets sharing the same text, translationKey or"
                          + " role."),
              of(ActionParam.SLOT, INTEGER).optional(),
              of(ActionParam.X, NUMBER).optional(),
              of(ActionParam.Y, NUMBER).optional(),
              durationTicksParam(),
              easingParam(),
              pathParam(),
              onScreenParam());

  public static final CommandContract GUI_TYPE =
      guiAction(GuiTypeAction.COMMAND, "Types text into an edit box of the open screen.")
          .withParams(
              of(ActionParam.TEXT, STRING),
              of(ActionParam.TARGET, OBJECT).optional(),
              of(ActionParam.ID, STRING).optional(),
              of(ActionParam.TRANSLATION_KEY, STRING).optional(),
              of(ActionParam.ROLE, STRING)
                  .optional()
                  .allowing(WidgetRole.class)
                  .noting("Only editbox leads to an edit box; with index it picks the nth one."),
              of(ActionParam.INDEX, INTEGER)
                  .optional()
                  .noting(
                      "Picks one of several edit boxes sharing the same translationKey or role."),
              of(ActionParam.SLOT, INTEGER).optional(),
              of(ActionParam.X, NUMBER).optional(),
              of(ActionParam.Y, NUMBER).optional(),
              of(ActionParam.CLEAR, BOOLEAN).optional(),
              of(ActionParam.SUBMIT, BOOLEAN).optional(),
              onScreenParam());

  public static final CommandContract GUI_CLOSE =
      action(GuiCloseAction.COMMAND, "Closes the open screen.").withResult(guiResult());

  public static final CommandContract STATE_SERVER_PLAYER_GET =
      CommandContract.of(
              "state.server.player.get",
              "Reads the player state the server itself holds, not the one the client renders.")
          .withAvailability(CommandAvailability.SINGLEPLAYER, CommandAvailability.SERVER_GRANTED)
          .withResult(
              of("dimension", STRING)
                  .noting(
                      "The host of a singleplayer world reads this directly; on another server it"
                          + " needs a server that runs the toolkit and grants this client"
                          + " cooperation. Without either the capability is absent and the command"
                          + " answers CAPABILITY_UNAVAILABLE."),
              object("position", ShapeName.POSITION),
              object("rotation", ShapeName.ROTATION),
              of("onGround", BOOLEAN),
              of("health", NUMBER),
              of("foodLevel", INTEGER),
              of("experienceLevel", INTEGER),
              of("gameMode", STRING),
              of(ResponseField.GAME_TICK, INTEGER))
          .withErrors(POLICY_DENIED, RATE_LIMITED, TIMEOUT);

  public static final CommandContract STATE_SERVER_PLAYER_CAN_BREAK =
      CommandContract.of(
              CoopBlockBreakCheckCommandHandler.COMMAND,
              "Asks the server whether the local player may break the block at a position now,"
                  + " without breaking it.")
          .withAvailability(CommandAvailability.SINGLEPLAYER, CommandAvailability.SERVER_GRANTED)
          .withParams(
              of(BlockPositionField.X.wireName(), INTEGER)
                  .noting(
                      "Checks the game mode, spawn protection, the world border, operator blocks,"
                          + " unbreakable blocks and then the loader's block break event, so a mod"
                          + " that protects blocks answers as for a real break. Listeners of that"
                          + " event run as for a real break. Reach and the held tool are not"
                          + " checked; a Paper server answers CAPABILITY_UNAVAILABLE."),
              of(BlockPositionField.Y.wireName(), INTEGER),
              of(BlockPositionField.Z.wireName(), INTEGER))
          .withResult(
              of(CoopResponses.FIELD_BLOCK, STRING),
              of(CoopResponses.FIELD_BREAKABLE, BOOLEAN),
              of(CoopResponses.FIELD_REASON, STRING)
                  .optional()
                  .allowing(BlockBreakRefusal.class)
                  .noting("Only when breakable is false."),
              of(ResponseField.GAME_TICK, INTEGER))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, RATE_LIMITED, TIMEOUT);

  public static final CommandContract CONTROL_PLAYER_TELEPORT =
      worldSetup(
              CoopTeleportCommandHandler.COMMAND,
              "Asks the server to move the local player to a position in its current dimension.")
          .withParams(
              of(CoopTeleportCommandHandler.PARAM_X, NUMBER),
              of(CoopTeleportCommandHandler.PARAM_Y, NUMBER),
              of(CoopTeleportCommandHandler.PARAM_Z, NUMBER))
          .withResult(coopResult());

  public static final CommandContract CONTROL_INVENTORY_GIVE =
      worldSetup(
              CoopGiveCommandHandler.COMMAND,
              "Asks the server to put an item stack into the inventory of the local player.")
          .withParams(
              of(CoopGiveCommandHandler.PARAM_ITEM, STRING)
                  .noting(
                      "An item such as minecraft:fishing_rod, with NBT in braces as in /give."
                          + " What does not fit drops at the player."),
              of(CoopGiveCommandHandler.PARAM_COUNT, INTEGER).optional(),
              of(CoopGiveCommandHandler.PARAM_SLOT, INTEGER)
                  .optional()
                  .noting(
                      "Replaces the stack in that inventory slot instead, numbered as in"
                          + " state.inventory.get from 0 to "
                          + CoopGiveRequest.LAST_INVENTORY_SLOT
                          + "."))
          .withResult(coopResult());

  public static final CommandContract CONTROL_INVENTORY_CLEAR =
      worldSetup(
              CoopInventoryClearCommandHandler.COMMAND,
              "Asks the server to empty the inventory of the local player, as /clear does.")
          .withResult(coopResult());

  public static final CommandContract CONTROL_WORLD_TIME =
      worldSetup(
              CoopTimeCommandHandler.COMMAND,
              "Asks the server to set the day time of the overworld, which every dimension follows.")
          .withParams(
              of(CoopTimeCommandHandler.PARAM_DAY_TIME, INTEGER)
                  .noting(
                      "Absolute ticks as in /time set, so 24000 and more also set the day count."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_PREVIOUS_DAY_TIME, INTEGER)
                      .noting(
                          "The absolute day time before, day count included, ready to send back"
                              + " as dayTime to restore it.")));

  public static final CommandContract CONTROL_WORLD_GAME_RULES =
      worldSetup(
              CoopGameRulesCommandHandler.COMMAND,
              "Asks the server to change game rules, all of them or none.")
          .withParams(
              of(CoopGameRulesCommandHandler.PARAM_GAME_RULES, OBJECT)
                  .noting(
                      "Maps a game rule id such as doMobSpawning to a boolean or a whole number,"
                          + " 1 to "
                          + CoopGameRulesRequest.MAX_GAME_RULES
                          + " rules. An unknown rule or a wrong value type refuses the request."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_PREVIOUS_GAME_RULES, OBJECT)
                      .noting(
                          "The values the changed rules held before, ready to send back as"
                              + " gameRules to restore them.")));

  public static final CommandContract CONTROL_WORLD_DIFFICULTY =
      worldSetup(
              CoopDifficultyCommandHandler.COMMAND,
              "Asks the server to change the world difficulty, as /difficulty does.")
          .withParams(
              of(CoopDifficultyCommandHandler.PARAM_DIFFICULTY, STRING)
                  .allowing(Difficulty.class)
                  .noting("A world with a locked difficulty refuses the request."))
          .withResult(coopResult());

  public static final CommandContract CONTROL_WORLD_DATA =
      worldSetup(
              CoopDataCommandHandler.COMMAND,
              "Asks the server to run /data as the local player with operator rights, without"
                  + " the chat length limit.")
          .withParams(
              of(CoopDataCommandHandler.PARAM_ARGUMENTS, STRING)
                  .noting(
                      "Everything after /data, such as merge block 1 64 1 {Command:\"...\"}, at"
                          + " most "
                          + CoopDataRequest.MAX_ARGUMENTS_BYTES
                          + " bytes. Needs operator rights or the singleplayer host; a syntax"
                          + " error refuses the request, a command failing while it runs answers"
                          + " result 0 with its message as feedback."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_RESULT, INTEGER)
                      .noting("The command result, as /execute store result reads it."),
                  of(CoopResponses.FIELD_FEEDBACK, STRING)
                      .noting(
                          "The feedback lines of the command, joined by line breaks and cut to "
                              + CoopProtocol.MAX_NBT_BYTES
                              + " bytes.")));

  public static final CommandContract CONTROL_COMMAND_RUN =
      worldSetup(
              CoopCommandRunCommandHandler.COMMAND,
              "Asks the server to run a game command as the local player with the player's own"
                  + " rights, without any chat feedback.")
          .withParams(
              of(CoopCommandRunCommandHandler.PARAM_COMMAND, STRING)
                  .noting(
                      "The same commands as "
                          + GameCommandRunCommandHandler.COMMAND
                          + " releases, at most "
                          + CoopCommandRequest.MAX_COMMAND_LENGTH
                          + " characters instead of the chat's "
                          + GameCommandRequest.MAX_LENGTH
                          + ". A syntax error refuses the request, a failure while the command"
                          + " runs answers result 0 with the error in feedback."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_RESULT, INTEGER)
                      .noting("The command result, as /execute store result reads it."),
                  of(CoopResponses.FIELD_FEEDBACK, STRING)
                      .noting(
                          "The feedback and error lines of the command, joined by line breaks and"
                              + " cut to "
                              + CoopProtocol.MAX_NBT_BYTES
                              + " bytes.")));

  public static final CommandContract CONTROL_PLAYER_GAME_MODE =
      worldSetup(
              CoopGameModeCommandHandler.COMMAND,
              "Asks the server to switch the game mode of the local player, as /gamemode does.")
          .withParams(
              of(CoopGameModeCommandHandler.PARAM_GAME_MODE, STRING).allowing(GameMode.class))
          .withResult(coopResult());

  public static final CommandContract CONTROL_WORLD_FILL =
      worldSetup(
              CoopFillCommandHandler.COMMAND,
              "Asks the server to fill a box in the dimension of the local player with one block.")
          .withParams(
              object(CoopFillCommandHandler.PARAM_FROM, ShapeName.BLOCK_POSITION),
              object(CoopFillCommandHandler.PARAM_TO, ShapeName.BLOCK_POSITION)
                  .noting(
                      "Both corners belong to the box, which holds at most "
                          + CoopProtocol.MAX_BLOCKS_PER_REQUEST
                          + " blocks. "
                          + LOADED_AREA_NOTE),
              of(CoopFillCommandHandler.PARAM_BLOCK, STRING)
                  .noting(
                      "A block state such as minecraft:oak_stairs[facing=east], without NBT."
                          + " Containers in the box are emptied before they are replaced, and"
                          + " entities left in it afterwards are removed, except players and"
                          + " entities spawned by control.entity.spawn."))
          .withResult(coopResult());

  public static final CommandContract CONTROL_WORLD_STRUCTURE_PLACE =
      worldSetup(
              CoopStructureCommandHandler.COMMAND,
              "Asks the server to place a structure template in the dimension of the local player.")
          .withParams(
              of(CoopStructureCommandHandler.PARAM_STRUCTURE, STRING)
                  .noting(
                      "A template id such as minecraft:igloo/top, read from the data packs, the mods"
                          + " and the generated folder of the world. Entities in it are left out,"
                          + " and entities left in the placed box are removed, except players and"
                          + " entities spawned by control.entity.spawn."),
              object(CoopStructureCommandHandler.PARAM_POSITION, ShapeName.BLOCK_POSITION)
                  .noting(
                      "The template corner that rotation and mirror turn around. "
                          + LOADED_AREA_NOTE),
              of(CoopStructureCommandHandler.PARAM_ROTATION, STRING)
                  .optional()
                  .allowing(StructureRotation.class),
              of(CoopStructureCommandHandler.PARAM_MIRROR, STRING)
                  .optional()
                  .allowing(StructureMirror.class))
          .withResult(structureResult());

  public static final CommandContract CONTROL_WORLD_STRUCTURE_SAVE =
      CommandContract.of(
              CoopStructureSaveCommandHandler.COMMAND,
              "Saves a box of the dimension of the local player as a structure template.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withParams(
              of(CoopStructureSaveCommandHandler.PARAM_STRUCTURE, STRING)
                  .noting(
                      "The template id, written to the generated folder of the world and placeable"
                          + " with "
                          + CoopStructureCommandHandler.COMMAND
                          + " right away. An existing template of that id is replaced."),
              object(CoopStructureSaveCommandHandler.PARAM_FROM, ShapeName.BLOCK_POSITION),
              object(CoopStructureSaveCommandHandler.PARAM_TO, ShapeName.BLOCK_POSITION)
                  .noting(
                      "Both corners belong to the box, which holds at most "
                          + CoopProtocol.MAX_BLOCKS_PER_REQUEST
                          + " blocks and must be loaded. Air is saved, entities and structure void"
                          + " are left out."))
          .withResult(
              of(CoopResponses.FIELD_APPLIED, BOOLEAN)
                  .noting(
                      "Only the host of a singleplayer world may save; anyone else is refused with"
                          + " POLICY_DENIED."),
              of(ResponseField.GAME_TICK, INTEGER),
              object(CoopResponses.FIELD_FROM, ShapeName.BLOCK_POSITION),
              object(CoopResponses.FIELD_TO, ShapeName.BLOCK_POSITION)
                  .noting("The box that was saved, both corners included."))
          .withErrors(INVALID_PARAMS, POLICY_DENIED, RATE_LIMITED, TIMEOUT);

  public static final CommandContract CONTROL_ENTITY_SPAWN =
      worldSetup(
              CoopSpawnCommandHandler.COMMAND,
              "Asks the server to spawn an entity in the dimension of the local player.")
          .withParams(
              of(CoopSpawnCommandHandler.PARAM_TYPE, STRING)
                  .noting(
                      "An entity type such as minecraft:zombie, spawned without random equipment,"
                          + " variant or rider. Players and types that cannot be summoned are"
                          + " refused."),
              of(CoopSpawnCommandHandler.PARAM_X, NUMBER),
              of(CoopSpawnCommandHandler.PARAM_Y, NUMBER),
              of(CoopSpawnCommandHandler.PARAM_Z, NUMBER).noting("The position must be loaded."),
              of(CoopSpawnCommandHandler.PARAM_YAW, NUMBER)
                  .optional()
                  .noting("Degrees as in /tp, 0 faces south. Turns body and head alike."),
              of(CoopSpawnCommandHandler.PARAM_PITCH, NUMBER)
                  .optional()
                  .noting("Degrees from -90, looking up, to 90, looking down."),
              of(CoopSpawnCommandHandler.PARAM_NBT, STRING)
                  .optional()
                  .noting(
                      "SNBT merged into the entity as /summon does, such as"
                          + " {Color:14b,Sheared:1b} for a shorn red sheep, at most "
                          + CoopProtocol.MAX_NBT_BYTES
                          + " bytes. Reserved for operators and the host of a singleplayer"
                          + " world. Passengers and UUID are refused, and x, y, z, yaw and"
                          + " pitch win over Pos and Rotation."),
              of(CoopSpawnCommandHandler.PARAM_NO_AI, BOOLEAN)
                  .optional()
                  .noting(
                      "Applies to mobs only, NoAI in nbt is kept. A spawned mob never despawns"
                          + " on its own."))
          .withResult(spawnResult());

  public static final CommandContract CONTROL_ENTITY_REMOVE =
      worldSetup(
              CoopRemoveCommandHandler.COMMAND,
              "Asks the server to remove an entity spawned by "
                  + CoopSpawnCommandHandler.COMMAND
                  + ".")
          .withParams(
              of(CoopRemoveCommandHandler.PARAM_UUID, STRING)
                  .noting("An entity that is already gone counts as removed."))
          .withResult(coopResult());

  public static final CommandContract CONTROL_ENTITY_CLEAR =
      worldSetup(
              CoopEntityClearCommandHandler.COMMAND,
              "Asks the server to remove every entity of one type around the local player, such as"
                  + " dropped items before a scene.")
          .withParams(
              of(CoopEntityClearCommandHandler.PARAM_TYPE, STRING)
                  .noting(
                      "An entity type such as minecraft:item. Players are refused. Reserved for"
                          + " operators and the host of a singleplayer world."),
              of(CoopEntityClearCommandHandler.PARAM_RADIUS, INTEGER)
                  .optional()
                  .noting(
                      "Blocks around the player, 1 to "
                          + CoopEntityClearRequest.MAX_RADIUS
                          + ", default "
                          + CoopEntityClearRequest.DEFAULT_RADIUS
                          + "."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_REMOVED, INTEGER)
                      .noting("How many entities were removed.")));

  public static final CommandContract CONTROL_WORLD_RESET =
      worldSetup(
              CoopSceneResetCommandHandler.COMMAND,
              "Asks the server to clear the scene around the local player and restore the player"
                  + " in one step, without a command and without chat feedback. Reserved for"
                  + " operators and the host of a singleplayer world.")
          .withParams(
              of(CoopSceneResetCommandHandler.PARAM_RADIUS, INTEGER)
                  .optional()
                  .noting(
                      "Blocks around the player, 1 to "
                          + CoopSceneResetRequest.MAX_RADIUS
                          + ", default "
                          + CoopSceneResetRequest.DEFAULT_RADIUS
                          + "."),
              of(CoopSceneResetCommandHandler.PARAM_ENTITIES, BOOLEAN)
                  .optional()
                  .noting("Removes entities other than players and dropped items, default true."),
              array(CoopSceneResetCommandHandler.PARAM_ENTITY_TYPES, STRING)
                  .optional()
                  .noting(
                      "Limits entities to these types, at most "
                          + CoopSceneResetRequest.MAX_ENTRIES
                          + ". Empty removes every type. Players are refused."),
              array(CoopSceneResetCommandHandler.PARAM_KEEP_TAGS, STRING)
                  .optional()
                  .noting(
                      "Keeps entities carrying any of these /tag names, at most "
                          + CoopSceneResetRequest.MAX_ENTRIES
                          + "."),
              of(CoopSceneResetCommandHandler.PARAM_ITEMS, BOOLEAN)
                  .optional()
                  .noting("Removes dropped items, default true."),
              of(CoopSceneResetCommandHandler.PARAM_INVENTORY, BOOLEAN)
                  .optional()
                  .noting("Clears the whole inventory, armor and offhand included, default true."),
              of(CoopSceneResetCommandHandler.PARAM_EFFECTS, BOOLEAN)
                  .optional()
                  .noting("Removes all effects, default true."),
              of(CoopSceneResetCommandHandler.PARAM_FIRE, BOOLEAN)
                  .optional()
                  .noting("Extinguishes the player, default true."),
              of(CoopSceneResetCommandHandler.PARAM_HEALTH, BOOLEAN)
                  .optional()
                  .noting("Restores full health, default true."),
              of(CoopSceneResetCommandHandler.PARAM_FOOD, BOOLEAN)
                  .optional()
                  .noting("Restores food level 20 and saturation 5, default true."),
              of(CoopSceneResetCommandHandler.PARAM_EXPERIENCE, BOOLEAN)
                  .optional()
                  .noting("Resets experience to level 0, default false."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_REMOVED, INTEGER)
                      .noting("How many entities other than dropped items were removed."),
                  of(CoopResponses.FIELD_REMOVED_ITEMS, INTEGER)
                      .noting("How many dropped items were removed.")));

  public static final CommandContract CONTROL_WORLD_WEATHER =
      worldSetup(
              CoopWeatherCommandHandler.COMMAND,
              "Asks the server to change the weather of the overworld, as /weather does, so"
                  + " every player sees it. render.settings.set weather changes only this client.")
          .withParams(
              of(CoopWeatherCommandHandler.PARAM_WEATHER, STRING).allowing(WeatherKind.class),
              of(CoopWeatherCommandHandler.PARAM_DURATION_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "How long the weather holds, 1 to "
                          + CoopWeatherRequest.MAX_DURATION_TICKS
                          + " ticks, default "
                          + CoopWeatherRequest.DEFAULT_DURATION_TICKS
                          + "."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_PREVIOUS_WEATHER, STRING)
                      .allowing(WeatherKind.class)
                      .noting("The weather before, ready to send back as weather to restore it.")));

  public static final CommandContract CONTROL_SCOREBOARD_OBJECTIVE =
      worldSetup(
              CoopScoreboardObjectiveCommandHandler.COMMAND,
              "Asks the server to add, change or remove a scoreboard objective, as /scoreboard"
                  + " objectives does.")
          .withParams(
              of(CoopScoreboardObjectiveCommandHandler.PARAM_ACTION, STRING)
                  .allowing(ScoreboardObjectiveAction.class)
                  .noting(
                      "add on an existing objective of the same criterion changes its options"
                          + " instead; remove of a missing objective reports changed false."),
              of(CoopScoreboardObjectiveCommandHandler.PARAM_NAME, STRING)
                  .noting(SCOREBOARD_NAME_NOTE),
              of(CoopScoreboardObjectiveCommandHandler.PARAM_CRITERION, STRING)
                  .optional()
                  .noting(
                      "A criterion such as dummy, health or minecraft.mined:minecraft.stone, only"
                          + " read by add, default "
                          + CoopScoreboardObjectiveRequest.DEFAULT_CRITERION
                          + "."),
              of(CoopScoreboardObjectiveCommandHandler.PARAM_DISPLAY_NAME, STRING)
                  .optional()
                  .noting(SCOREBOARD_TEXT_NOTE + " add defaults it to the name."),
              of(CoopScoreboardObjectiveCommandHandler.PARAM_RENDER_TYPE, STRING)
                  .optional()
                  .allowing(ScoreboardRenderType.class)
                  .noting("modify needs displayName or renderType, remove takes neither."))
          .withResult(changedResult());

  public static final CommandContract CONTROL_SCOREBOARD_DISPLAY =
      worldSetup(
              CoopScoreboardDisplayCommandHandler.COMMAND,
              "Asks the server to show an objective in a display slot, or to empty the slot, as"
                  + " /scoreboard objectives setdisplay does.")
          .withParams(
              of(CoopScoreboardDisplayCommandHandler.PARAM_SLOT, STRING)
                  .optional()
                  .allowing(ScoreboardDisplaySlot.class)
                  .noting("Default sidebar."),
              of(CoopScoreboardDisplayCommandHandler.PARAM_TEAM_COLOR, STRING)
                  .optional()
                  .allowing(TeamColor.class)
                  .noting(
                      "Only with sidebar: the sidebar that only members of that team color see."),
              of(CoopScoreboardDisplayCommandHandler.PARAM_OBJECTIVE, STRING)
                  .optional()
                  .noting(
                      "Without an objective the slot is emptied. render.settings.set scoreboard"
                          + " false hides the sidebar on this client only."))
          .withResult(changedResult());

  public static final CommandContract CONTROL_SCOREBOARD_SCORE =
      worldSetup(
              CoopScoreboardScoreCommandHandler.COMMAND,
              "Asks the server to change a score, as /scoreboard players does.")
          .withParams(
              of(CoopScoreboardScoreCommandHandler.PARAM_ACTION, STRING)
                  .allowing(ScoreboardScoreAction.class),
              of(CoopScoreboardScoreCommandHandler.PARAM_OBJECTIVE, STRING)
                  .optional()
                  .noting(
                      "Required unless the action is reset, which without an objective resets"
                          + " every score of the target. A read-only criterion such as health"
                          + " refuses set, add and remove."),
              of(CoopScoreboardScoreCommandHandler.PARAM_TARGET, STRING)
                  .optional()
                  .noting(
                      "A player name or any other score holder name without whitespace, at most "
                          + CoopRequestValidator.MAX_SCORE_HOLDER_LENGTH
                          + " characters, default the local player."),
              of(CoopScoreboardScoreCommandHandler.PARAM_VALUE, INTEGER)
                  .optional()
                  .noting("Required unless the action is reset."))
          .withResult(
              coopResultWith(
                  of(CoopResponses.FIELD_SCORE, INTEGER)
                      .noting("The score afterwards, 0 after reset.")));

  public static final CommandContract CONTROL_SCOREBOARD_TEAM =
      worldSetup(
              CoopScoreboardTeamCommandHandler.COMMAND,
              "Asks the server to add, change or remove a team, or to move score holders into"
                  + " or out of one, as /team does.")
          .withParams(
              of(CoopScoreboardTeamCommandHandler.PARAM_ACTION, STRING)
                  .allowing(ScoreboardTeamAction.class)
                  .noting(
                      "add on an existing team changes its options instead. Only add and modify"
                          + " take team options, modify needs at least one."),
              of(CoopScoreboardTeamCommandHandler.PARAM_NAME, STRING)
                  .optional()
                  .noting(
                      "Required unless the action is leave, which takes none. "
                          + SCOREBOARD_NAME_NOTE),
              array(CoopScoreboardTeamCommandHandler.PARAM_MEMBERS, STRING)
                  .optional()
                  .noting(
                      "Only for join and leave, at most "
                          + CoopScoreboardTeamRequest.MAX_MEMBERS
                          + " score holder names, default the local player."),
              of(CoopScoreboardTeamCommandHandler.PARAM_DISPLAY_NAME, STRING)
                  .optional()
                  .noting(SCOREBOARD_TEXT_NOTE),
              of(CoopScoreboardTeamCommandHandler.PARAM_COLOR, STRING)
                  .optional()
                  .allowing(TeamColor.class),
              of(CoopScoreboardTeamCommandHandler.PARAM_PREFIX, STRING)
                  .optional()
                  .noting(SCOREBOARD_TEXT_NOTE + " An empty prefix removes it."),
              of(CoopScoreboardTeamCommandHandler.PARAM_SUFFIX, STRING)
                  .optional()
                  .noting(SCOREBOARD_TEXT_NOTE + " An empty suffix removes it."),
              of(CoopScoreboardTeamCommandHandler.PARAM_FRIENDLY_FIRE, BOOLEAN).optional(),
              of(CoopScoreboardTeamCommandHandler.PARAM_NAME_TAG_VISIBILITY, STRING)
                  .optional()
                  .allowing(TeamVisibility.class))
          .withResult(changedResult());

  private CommandContracts() {}

  private static CommandContract worldSetup(String command, String summary) {
    return CommandContract.of(command, summary)
        .withAvailability(CommandAvailability.SINGLEPLAYER, CommandAvailability.SERVER_GRANTED)
        .withErrors(INVALID_PARAMS, POLICY_DENIED, RATE_LIMITED, TIMEOUT);
  }

  private static FieldContract[] coopResult() {
    return new FieldContract[] {
      of(CoopResponses.FIELD_APPLIED, BOOLEAN)
          .noting(
              "The host of a singleplayer world may do this directly; on another server the server"
                  + " decides whether it runs the request at all, and it needs a server that runs"
                  + " the toolkit, grants this client cooperation and allows world setup."),
      of(ResponseField.GAME_TICK, INTEGER)
    };
  }

  private static FieldContract[] coopResultWith(FieldContract... fields) {
    FieldContract[] coopResult = coopResult();
    FieldContract[] result = Arrays.copyOf(coopResult, coopResult.length + fields.length);
    System.arraycopy(fields, 0, result, coopResult.length, fields.length);
    return result;
  }

  private static FieldContract[] changedResult() {
    return coopResultWith(
        of(CoopResponses.FIELD_CHANGED, BOOLEAN)
            .noting("false when the scoreboard already was in the requested state."));
  }

  private static FieldContract[] spawnResult() {
    return coopResultWith(
        of(CoopResponses.FIELD_UUID, STRING)
            .noting(
                "The spawned entity, tagged "
                    + CoopSpawnRequest.FIXTURE_TAG
                    + ". A level holds at most "
                    + CoopSpawnRequest.MAX_FIXTURES_PER_LEVEL
                    + " of them."));
  }

  private static FieldContract[] structureResult() {
    return coopResultWith(
        object(CoopResponses.FIELD_FROM, ShapeName.BLOCK_POSITION),
        object(CoopResponses.FIELD_TO, ShapeName.BLOCK_POSITION)
            .noting(
                "The box the template was placed into, both corners included. It holds at most "
                    + CoopProtocol.MAX_BLOCKS_PER_REQUEST
                    + " blocks."));
  }

  private static FieldContract[] resourcePackListing() {
    return new FieldContract[] {
      arrayOf(ResourceResponses.PACKS, ShapeName.RESOURCE_PACK)
          .noting("Every pack the client can load, selected or not."),
      array(ResourceResponses.SELECTED, STRING)
          .noting("The ids of the loaded packs, the lowest first, so the last one wins.")
    };
  }

  private static FieldContract[] windowListing() {
    return new FieldContract[] {
      of(GameWindowService.PARAM_STATE, STRING)
          .orNull()
          .allowing(WindowState.class)
          .noting("null means the toolkit leaves the window as the player has it.")
    };
  }

  private static FieldContract[] renderSettingsListing(String unsupportedNote) {
    return new FieldContract[] {
      object(RenderResponses.SETTINGS, ShapeName.RENDER_SETTINGS)
          .noting("null means the toolkit leaves that setting as the player has it."),
      arrayOf(RenderResponses.UNSUPPORTED, ShapeName.RENDER_SETTING_REFUSAL).noting(unsupportedNote),
      arrayOf(RenderResponses.RECIPE_VIEWERS, ShapeName.RECIPE_VIEWER_STATE)
          .noting(
              "Every loaded recipe viewer and whether its item list shows right now, empty when"
                  + " none is loaded.")
    };
  }

  private static CommandContract action(String command, String summary) {
    return CommandContract.of(command, summary).withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);
  }

  private static CommandContract guiAction(String command, String summary) {
    return action(command, summary)
        .withResult(guiResult())
        .withErrors(INVALID_PARAMS, ASSERTION_FAILED, QUEUE_FULL, TIMEOUT);
  }

  private static FieldContract durationTicksParam() {
    return of(ActionParam.DURATION_TICKS, INTEGER)
        .optional()
        .noting(
            "Glides the virtual cursor to its target over that many client ticks, 0 to "
                + CursorMotion.MAX_DURATION_TICKS
                + ", instead of jumping, and answers once it arrived. The next cursor action"
                + " completes a running glide at once, the end of the session or a world change"
                + " drops it. Without it cursor_glide_ticks of the runtime profile decides, and"
                + " such a default glide is dropped while no screen is open.");
  }

  private static FieldContract easingParam() {
    return of(ActionParam.EASING, STRING)
        .optional()
        .allowing(Easing.class)
        .noting(
            "How the glide of durationTicks speeds up and slows down, ease_in_out on a natural"
                + " path and linear otherwise.");
  }

  private static FieldContract pathParam() {
    return of(ActionParam.PATH, STRING)
        .optional()
        .allowing(CursorPath.class)
        .noting(
            "The line a glide follows. natural bends it by up to "
                + (int) CursorPaths.MAX_BEND_GUI_PIXELS
                + " GUI pixels like a hand, seeded from both end points, so a repeated move draws"
                + " the same curve. Without it cursor_path of the runtime profile decides.");
  }

  private static FieldContract onScreenParam() {
    return of(ActionParam.ON_SCREEN, STRING)
        .optional()
        .noting(
            "Names the screen the target was found on, none the closed screen; another screen"
                + " answers ASSERTION_FAILED before any input reaches the client.");
  }

  private static FieldContract[] stateResult(FieldContract... sections) {
    List<FieldContract> fields = new ArrayList<>();
    fields.add(of(ResponseField.SEQUENCE, INTEGER));
    fields.add(of(ResponseField.CAPTURED_AT, STRING));
    fields.add(of(ResponseField.GAME_TICK, INTEGER).orNull());
    fields.add(of(ResponseField.AVAILABLE, BOOLEAN));
    fields.add(of(ResponseField.SCOPE, STRING));
    fields.addAll(List.of(sections));
    return fields.toArray(FieldContract[]::new);
  }

  private static FieldContract[] recordingResult(FieldContract... extra) {
    List<FieldContract> fields = new ArrayList<>(RecordingStatusField.SHAPE.fields());
    fields.addAll(List.of(extra));
    return fields.toArray(FieldContract[]::new);
  }

  private static FieldContract[] guiResult() {
    return actionResult(
        object("target", ShapeName.GUI_TARGET).orNull(),
        object("screenAfter", ShapeName.SCREEN).orNull());
  }

  private static FieldContract[] actionResult(FieldContract... extra) {
    List<FieldContract> fields = new ArrayList<>();
    fields.add(of("actionId", STRING));
    fields.add(of("accepted", BOOLEAN));
    fields.add(of("executedAtTick", INTEGER).orNull());
    fields.add(of("sequenceAfter", INTEGER));
    fields.addAll(List.of(extra));
    return fields.toArray(FieldContract[]::new);
  }
}
