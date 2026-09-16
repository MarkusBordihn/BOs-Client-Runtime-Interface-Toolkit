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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.PAYLOAD_TOO_LARGE;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.QUEUE_FULL;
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

import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ScreenshotCommandHandler;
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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ShapeName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyModifier;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.StateSection;
import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventSubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.EventUnsubscribeCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gamecommand.GameCommandRunHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.GuiStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionRotateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BundledStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.HotbarStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.InventoryStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.PlayerStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ProfileStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.TargetStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.WorldStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.util.ArrayList;
import java.util.List;

public final class CommandContracts {

  public static final CommandContract STATUS =
      CommandContract.of(
              StatusCommandHandler.COMMAND,
              "Reports api version, loader, runtime profile and the capabilities active right now.")
          .withResult(
              of("apiVersion", STRING),
              of("toolkitVersion", STRING),
              of("minecraftVersion", STRING),
              of("loader", STRING),
              of("runtimeProfile", STRING),
              of("controlAccess", STRING),
              of("connectionMode", STRING),
              of("worldLoaded", BOOLEAN),
              of("playerAvailable", BOOLEAN),
              arrayOf("capabilities", ShapeName.CAPABILITY),
              object("limits", ShapeName.LIMITS));

  public static final CommandContract CONTRACT =
      CommandContract.of(
              ContractCommandHandler.COMMAND,
              "Describes every command, event, error code and capability this client exposes.")
          .withResult(
              of("apiVersion", STRING),
              of("toolkitVersion", STRING),
              array("commands", OBJECT),
              arrayOf("events", ShapeName.EVENT),
              array("errors", OBJECT),
              arrayOf("capabilities", ShapeName.CAPABILITY),
              of("shapes", OBJECT),
              of("stateSections", OBJECT));

  public static final CommandContract DIAGNOSTICS =
      CommandContract.of(
              DiagnosticsCommandHandler.COMMAND,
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

  public static final CommandContract STATE_PLAYER =
      CommandContract.of(
              PlayerStateCommandHandler.COMMAND, "Reads position, rotation, vitals and movement.")
          .withResult(stateResult(object("player", ShapeName.PLAYER).orNull()));

  public static final CommandContract STATE_HOTBAR =
      CommandContract.of(
              HotbarStateCommandHandler.COMMAND, "Reads the nine hotbar slots and the selection.")
          .withResult(stateResult(object("hotbar", ShapeName.HOTBAR).orNull()));

  public static final CommandContract STATE_INVENTORY =
      CommandContract.of(
              InventoryStateCommandHandler.COMMAND,
              "Reads all inventory slots and the carried stack.")
          .withResult(stateResult(object("inventory", ShapeName.INVENTORY).orNull()))
          .withErrors(TIMEOUT);

  public static final CommandContract STATE_TARGET =
      CommandContract.of(
              TargetStateCommandHandler.COMMAND, "Reads the block or entity under the crosshair.")
          .withResult(stateResult(object("target", ShapeName.TARGET).orNull()));

  public static final CommandContract STATE_WORLD =
      CommandContract.of(
              WorldStateCommandHandler.COMMAND,
              "Reads dimension, time, weather, difficulty and spawn point.")
          .withResult(stateResult(object("world", ShapeName.WORLD).orNull()));

  public static final CommandContract STATE_SCREEN =
      CommandContract.of(
              ScreenStateCommandHandler.COMMAND,
              "Reads the open screen together with window and cursor.")
          .withResult(
              stateResult(
                  object("screen", ShapeName.SCREEN),
                  object("window", ShapeName.WINDOW),
                  object("cursor", ShapeName.CURSOR)));

  public static final CommandContract STATE_PROFILE =
      CommandContract.of(
              ProfileStateCommandHandler.COMMAND,
              "Reads the local player profile with skin and cape textures.")
          .withResult(
              of("available", BOOLEAN),
              of("scope", STRING),
              object("profile", ShapeName.PROFILE).orNull());

  public static final CommandContract STATE_BUNDLE =
      CommandContract.of(
              BundledStateCommandHandler.COMMAND, "Reads several state sections in one request.")
          .withParams(array("include", STRING).allowing(StateSection.class))
          .withResult(
              stateResult(
                  object("state", ShapeName.STATE_BUNDLE),
                  array("unavailable", STRING).allowing(StateSection.class)))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract STATE_GUI =
      CommandContract.of(
              GuiStateCommandHandler.COMMAND,
              "Lists the widgets and container slots of the open screen.")
          .withParams(
              of("includeInvisible", BOOLEAN).optional(),
              of("maxDepth", INTEGER).optional(),
              of("maxWidgets", INTEGER).optional())
          .withResult(
              of("sequence", INTEGER),
              of("available", BOOLEAN),
              of("scope", STRING),
              of("truncated", BOOLEAN),
              object("screen", ShapeName.SCREEN),
              arrayOf("widgets", ShapeName.GUI_WIDGET),
              arrayOf("slots", ShapeName.GUI_SLOT))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract CAPTURE_SCREENSHOT =
      CommandContract.of(
              ScreenshotCommandHandler.COMMAND, "Captures the current frame as an image.")
          .withParams(
              of("space", STRING).optional().allowing(CoordinateSpace.class),
              of("maxWidth", INTEGER).optional(),
              of("format", STRING).optional().allowing("png", "jpeg", "auto"),
              of("transfer", STRING).optional().allowing("binary", "base64"))
          .withResult(
              of("sequence", INTEGER),
              of("gameTick", INTEGER).orNull(),
              of("capturedAt", STRING),
              object("image", ShapeName.CAPTURE_IMAGE),
              object("window", ShapeName.CAPTURE_WINDOW),
              object("screen", ShapeName.CAPTURE_SCREEN))
          .withErrors(INVALID_PARAMS, PAYLOAD_TOO_LARGE, TIMEOUT);

  public static final CommandContract EVENTS_SUBSCRIBE =
      CommandContract.of(
              EventSubscribeCommandHandler.COMMAND,
              "Subscribes the session to event families or single event names.")
          .withParams(
              array("families", STRING).optional().allowing(EventFamily.class),
              array("events", STRING).optional().allowing(EventName.class))
          .withResult(
              array("subscribed", STRING), array("events", STRING), of("queueCapacity", INTEGER))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract EVENTS_UNSUBSCRIBE =
      CommandContract.of(
              EventUnsubscribeCommandHandler.COMMAND,
              "Removes event families or single event names from the subscription.")
          .withParams(
              array("families", STRING).optional().allowing(EventFamily.class),
              array("events", STRING).optional().allowing(EventName.class))
          .withResult(array("subscribed", STRING), array("events", STRING))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract WAIT_UNTIL =
      CommandContract.of(
              WaitCommandHandler.COMMAND,
              "Waits until the given conditions hold or time runs out. Exactly one of all and any"
                  + " is required, and every entry names exactly one condition. With include the"
                  + " answer carries the state the wait matched on.")
          .withParams(
              arrayOf("all", ShapeName.WAIT_CONDITION).optional(),
              arrayOf("any", ShapeName.WAIT_CONDITION).optional(),
              array("include", STRING).optional().allowing(StateSection.class),
              of("timeoutMillis", INTEGER).optional())
          .withResult(
              of("satisfied", BOOLEAN),
              of("sequence", INTEGER),
              of("elapsedMillis", INTEGER),
              of("capturedAt", STRING).optional(),
              object("state", ShapeName.STATE_BUNDLE).optional(),
              array("unavailable", STRING).optional().allowing(StateSection.class))
          .withErrors(INVALID_PARAMS, TIMEOUT);

  public static final CommandContract COMMAND_RUN =
      CommandContract.of(
              GameCommandRunHandler.COMMAND,
              "Sends a game command as the local player. A true sent means the command left the"
                  + " client, never that the server accepted or executed it.")
          .withParams(of("command", STRING))
          .withResult(
              of("sent", BOOLEAN),
              of("command", STRING),
              of("root", STRING),
              of("releasedBy", STRING).orNull(),
              of("sequence", INTEGER))
          .withErrors(INVALID_PARAMS);

  public static final CommandContract INPUT_KEY =
      action(
              KeyInputAction.COMMAND,
              "Presses, releases or taps a key or a client key binding. A binding answers the key it"
                  + " resolved to and, in keySharedWith, every other binding on that same key.")
          .withParams(
              of("key", STRING).optional(),
              of("binding", STRING).optional(),
              of("action", STRING).optional().allowing(KeyAction.class),
              array("modifiers", STRING).optional().allowing(KeyModifier.class),
              of("holdTicks", INTEGER).optional())
          .withResult(actionResult(of("key", STRING), array("keySharedWith", STRING)));

  public static final CommandContract INPUT_TEXT =
      action(TextInputAction.COMMAND, "Types text into the focused edit box.")
          .withParams(
              of("text", STRING),
              of("target", OBJECT).optional(),
              of("clear", BOOLEAN).optional(),
              of("submit", BOOLEAN).optional())
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_MOVE =
      action(MouseMoveAction.COMMAND, "Moves the virtual cursor in gui coordinates.")
          .withParams(
              of("mode", STRING).optional().allowing(MoveMode.class),
              of("x", NUMBER).optional(),
              of("y", NUMBER).optional(),
              of("dx", NUMBER).optional(),
              of("dy", NUMBER).optional())
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_BUTTON =
      action(MouseButtonAction.COMMAND, "Presses, releases or clicks a mouse button.")
          .withParams(
              of("button", STRING).optional().allowing(MouseButton.class),
              of("action", STRING).optional().allowing(MouseAction.class),
              of("x", NUMBER).optional(),
              of("y", NUMBER).optional())
          .withResult(actionResult());

  public static final CommandContract INPUT_MOUSE_SCROLL =
      action(MouseScrollAction.COMMAND, "Scrolls the mouse wheel.")
          .withParams(of("delta", NUMBER))
          .withResult(actionResult());

  public static final CommandContract CAMERA_LOOK =
      action(CameraLookAction.COMMAND, "Turns the camera to or by the given angles.")
          .withParams(
              of("mode", STRING).optional().allowing(MoveMode.class),
              of("yaw", NUMBER).optional(),
              of("pitch", NUMBER).optional(),
              of("ticks", INTEGER).optional())
          .withResult(actionResult());

  public static final CommandContract CONTROL_PLAYER_MOVE =
      action(PlayerMoveAction.COMMAND, "Holds movement input for a number of ticks.")
          .withParams(
              of("forward", NUMBER).optional(),
              of("strafe", NUMBER).optional(),
              of("jump", BOOLEAN).optional(),
              of("sneak", BOOLEAN).optional(),
              of("sprint", BOOLEAN).optional(),
              of("ticks", INTEGER).optional())
          .withResult(actionResult());

  public static final CommandContract CONTROL_HOTBAR_SELECT =
      action(HotbarSelectAction.COMMAND, "Selects a hotbar slot.")
          .withParams(of("slot", INTEGER))
          .withResult(actionResult());

  public static final CommandContract CONTROL_RELEASE_ALL =
      action(ReleaseAllAction.COMMAND, "Releases every key and button the toolkit holds.")
          .withResult(actionResult());

  public static final CommandContract GUI_CLICK =
      action(GuiClickAction.COMMAND, "Clicks a widget or container slot of the open screen.")
          .withParams(
              of("target", OBJECT).optional(),
              of("id", STRING).optional(),
              of("text", STRING).optional(),
              of("translationKey", STRING).optional(),
              of("slot", INTEGER).optional(),
              of("x", NUMBER).optional(),
              of("y", NUMBER).optional(),
              of("button", STRING).optional().allowing(MouseButton.class),
              of("waitTicks", INTEGER).optional())
          .withResult(
              actionResult(
                  object("target", ShapeName.GUI_TARGET).orNull(),
                  object("screenAfter", ShapeName.SCREEN).orNull()));

  public static final CommandContract GUI_HOVER =
      action(GuiHoverAction.COMMAND, "Moves the virtual cursor onto a widget or slot.")
          .withParams(
              of("target", OBJECT).optional(),
              of("id", STRING).optional(),
              of("text", STRING).optional(),
              of("translationKey", STRING).optional(),
              of("slot", INTEGER).optional(),
              of("x", NUMBER).optional(),
              of("y", NUMBER).optional())
          .withResult(
              actionResult(
                  object("target", ShapeName.GUI_TARGET).orNull(),
                  object("screenAfter", ShapeName.SCREEN).orNull()));

  public static final CommandContract GUI_TYPE =
      action(GuiTypeAction.COMMAND, "Types text into an edit box of the open screen.")
          .withParams(
              of("text", STRING),
              of("target", OBJECT).optional(),
              of("id", STRING).optional(),
              of("translationKey", STRING).optional(),
              of("slot", INTEGER).optional(),
              of("x", NUMBER).optional(),
              of("y", NUMBER).optional(),
              of("clear", BOOLEAN).optional(),
              of("submit", BOOLEAN).optional())
          .withResult(
              actionResult(
                  object("target", ShapeName.GUI_TARGET).orNull(),
                  object("screenAfter", ShapeName.SCREEN).orNull()));

  public static final CommandContract GUI_CLOSE =
      action(GuiCloseAction.COMMAND, "Closes the open screen.")
          .withResult(
              actionResult(
                  object("target", ShapeName.GUI_TARGET).orNull(),
                  object("screenAfter", ShapeName.SCREEN).orNull()));

  private CommandContracts() {}

  private static CommandContract action(String command, String summary) {
    return CommandContract.of(command, summary).withErrors(INVALID_PARAMS, QUEUE_FULL, TIMEOUT);
  }

  private static FieldContract[] stateResult(FieldContract... sections) {
    List<FieldContract> fields = new ArrayList<>();
    fields.add(of("sequence", INTEGER));
    fields.add(of("capturedAt", STRING));
    fields.add(of("gameTick", INTEGER).orNull());
    fields.add(of("available", BOOLEAN));
    fields.add(of("scope", STRING));
    fields.addAll(List.of(sections));
    return fields.toArray(FieldContract[]::new);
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
