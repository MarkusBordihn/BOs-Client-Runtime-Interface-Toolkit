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

package de.markusbordihn.clientruntimeinterfacetoolkit.addon.camera;

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.CAPABILITY_UNAVAILABLE;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.INVALID_PARAMS;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.QUEUE_FULL;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode.TIMEOUT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.ARRAY;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEasing;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CameraPlayCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.play";

  static final String PARAM_KEYFRAMES = "keyframes";
  static final String PARAM_LOOK_AT = "lookAt";
  static final String PARAM_DURATION_TICKS = "durationTicks";
  static final String PARAM_HOLD_BEFORE_TICKS = "holdBeforeTicks";
  static final String PARAM_HOLD_AFTER_TICKS = "holdAfterTicks";
  static final String PARAM_EASING = "easing";
  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Moves the view along keyframes, replacing a fixed view or a running path. The"
                  + " field of view stays the game's, fov is refused.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withParams(
              of(PARAM_KEYFRAMES, ARRAY)
                  .noting(
                      CameraPath.MINIMUM_KEYFRAMES
                          + " to "
                          + CameraPath.MAXIMUM_KEYFRAMES
                          + " keyframes, each a position as x, y and z inside a loaded chunk and,"
                          + " without lookAt, yaw and pitch. "
                          + CameraKeyframeCaptureCommandHandler.COMMAND
                          + " answers in this shape."),
              of(PARAM_LOOK_AT, OBJECT)
                  .optional()
                  .noting(
                      "A point as x, y and z the view keeps facing, overriding the keyframes'"
                          + " yaw and pitch."),
              of(PARAM_DURATION_TICKS, INTEGER)
                  .noting(
                      "Ticks from the first to the last keyframe, 1 to "
                          + CameraPath.MAXIMUM_TICKS
                          + "; the path stops while the game is paused."),
              of(PARAM_HOLD_BEFORE_TICKS, INTEGER)
                  .optional()
                  .noting("Ticks held on the first keyframe; defaults to 0."),
              of(PARAM_HOLD_AFTER_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "Ticks held on the last keyframe; defaults to 0. The view stays there after"
                          + " the path completed until "
                          + CameraReleaseCommandHandler.COMMAND
                          + "."),
              of(PARAM_EASING, STRING)
                  .optional()
                  .allowing(CameraEasing.class)
                  .noting("Defaults to linear."),
              CameraResponses.SHOW_PLAYER_PARAM)
          .withResult(CameraResponses.STATE_FIELDS)
          .withErrors(INVALID_PARAMS, CAPABILITY_UNAVAILABLE, QUEUE_FULL, TIMEOUT);
  static final String PARAM_FIELD_OF_VIEW = "fov";
  private final CameraService cameraService;
  private final ClientTaskExecutor clientTaskExecutor;

  public CameraPlayCommandHandler(
      CameraService cameraService, ClientTaskExecutor clientTaskExecutor) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  static CameraPath pathOf(JsonObject params) {
    if (params.has(PARAM_FIELD_OF_VIEW)) {
      throw new InvalidParameterException(
          "Parameter "
              + PARAM_FIELD_OF_VIEW
              + " is not supported yet, the view keeps the game's field of view.");
    }

    List<CameraKeyframe> keyframes = keyframesOf(params);
    PositionSnapshot lookAt =
        Parameters.isAbsent(params, PARAM_LOOK_AT)
            ? null
            : Parameters.positionOf("Parameter " + PARAM_LOOK_AT, params.get(PARAM_LOOK_AT));
    int durationTicks =
        Parameters.requiredBoundedInt(params, PARAM_DURATION_TICKS, 1, CameraPath.MAXIMUM_TICKS);
    int holdBeforeTicks =
        Parameters.optionalBoundedInt(
            params, PARAM_HOLD_BEFORE_TICKS, 0, 0, CameraPath.MAXIMUM_TICKS);
    int holdAfterTicks =
        Parameters.optionalBoundedInt(
            params, PARAM_HOLD_AFTER_TICKS, 0, 0, CameraPath.MAXIMUM_TICKS);
    CameraEasing easing = Parameters.optionalEnum(params, PARAM_EASING, CameraEasing.LINEAR);

    return InvalidParameterException.rejecting(
        () ->
            new CameraPath(
                keyframes, lookAt, durationTicks, holdBeforeTicks, holdAfterTicks, easing));
  }

  private static List<CameraKeyframe> keyframesOf(JsonObject params) {
    if (Parameters.isAbsent(params, PARAM_KEYFRAMES)
        || !params.get(PARAM_KEYFRAMES).isJsonArray()) {
      throw new InvalidParameterException(
          "Parameter " + PARAM_KEYFRAMES + " must be an array of keyframes.");
    }

    JsonArray entries = params.getAsJsonArray(PARAM_KEYFRAMES);
    List<CameraKeyframe> keyframes = new ArrayList<>(entries.size());
    for (int i = 0; i < entries.size(); i++) {
      keyframes.add(keyframeOf(PARAM_KEYFRAMES + "[" + i + "]", entries.get(i)));
    }

    return keyframes;
  }

  private static CameraKeyframe keyframeOf(String subject, JsonElement value) {
    JsonObject entry = Parameters.objectOf(subject, value);
    if (Parameters.isAbsent(entry, CameraResponses.FIELD_POSITION)) {
      throw new InvalidParameterException(
          subject + "." + CameraResponses.FIELD_POSITION + " is required.");
    }

    PositionSnapshot position =
        Parameters.positionOf(
            subject + "." + CameraResponses.FIELD_POSITION,
            entry.get(CameraResponses.FIELD_POSITION));
    Float yaw = angleOf(subject, entry, CameraResponses.FIELD_YAW);
    Float pitch = angleOf(subject, entry, CameraResponses.FIELD_PITCH);

    return InvalidParameterException.rejecting(() -> new CameraKeyframe(position, yaw, pitch));
  }

  private static Float angleOf(String subject, JsonObject entry, String field) {
    if (Parameters.isAbsent(entry, field)) {
      return null;
    }

    return (float) Parameters.numberOf(subject + "." + field, entry.get(field));
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CameraPath path = pathOf(params);
    boolean showsPlayer =
        Parameters.optionalFlag(params, CameraResponses.FIELD_SHOW_PLAYER, false);
    String sessionId = context.session().id();

    return CommandResult.deferred(
        this.clientTaskExecutor
            .submit(
                ThreadAffinity.CLIENT_TICK,
                COMMAND,
                () -> this.playOnClientThread(sessionId, path, showsPlayer))
            .exceptionally(
                throwable -> CommandResult.failed(CameraResponses.failureOf(throwable))));
  }

  private CommandResult playOnClientThread(String sessionId, CameraPath path, boolean showsPlayer) {
    CameraPathStatus status;
    try {
      status = this.cameraService.playOnClientThread(sessionId, path, showsPlayer);
    } catch (IllegalArgumentException | IllegalStateException e) {
      return CommandResult.failed(CameraResponses.failureOf(e));
    }

    return CommandResult.ok(CameraResponses.state(this.cameraService.shot(), status));
  }
}
