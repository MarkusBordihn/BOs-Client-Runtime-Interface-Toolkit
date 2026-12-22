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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraBob;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraBobAxis;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMove;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveLook;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMovePreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPath;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraRangeOverride;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CommandContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CameraMoveCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.move";

  static final String PARAM_PRESETS = "presets";
  static final String PARAM_ANGLE = "angle";
  static final String PARAM_DISTANCE = "distance";
  static final String PARAM_HEIGHT = "height";
  static final String PARAM_SIDE = "side";
  static final String PARAM_LOOK = "look";
  static final String PARAM_BOB = "bob";
  static final String PARAM_DRY_RUN = "dryRun";
  static final String FIELD_FROM = "from";
  static final String FIELD_TO = "to";
  static final String FIELD_BY = "by";
  static final String FIELD_AMPLITUDE = "amplitude";
  static final String FIELD_PERIOD_TICKS = "periodTicks";
  static final String FIELD_AXIS = "axis";
  static final int MAXIMUM_PRESETS = 8;
  static final int DEFAULT_BOB_PERIOD_TICKS = 80;

  private static final FieldContract[] RESULT_FIELDS = resultFields();

  public static final CommandContract CONTRACT =
      CommandContract.of(
              COMMAND,
              "Moves the view around a target in one request: the client computes every frame and"
                  + " answers once the move started, like "
                  + CameraPlayCommandHandler.COMMAND
                  + ". Presets combine in the given order; angle, distance, height and side refine"
                  + " them.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withParams(
              of(CameraResponses.FIELD_LOOK_AT, OBJECT)
                  .noting(
                      "The target the move is placed around, in the shape of "
                          + CameraPlayCommandHandler.COMMAND
                          + "'s lookAt."),
              of(PARAM_PRESETS, ARRAY)
                  .optional()
                  .allowing(CameraMovePreset.class)
                  .noting(
                      "Up to "
                          + MAXIMUM_PRESETS
                          + " presets, applied in order: orbit turns 90 degrees around the target,"
                          + " push_in and pull_out change the distance, truck slides sideways, crane"
                          + " rises 4 blocks, flyover sweeps in from high above and hover bobs the"
                          + " view. Without presets the view stays at its start pose apart from the"
                          + " ranges."),
              rangeParam(
                  PARAM_ANGLE,
                  "The yaw the camera faces the target with, so 0 places it north of the target"
                      + " looking south; starts where the current view stands."),
              rangeParam(
                  PARAM_DISTANCE,
                  "Horizontal blocks from the target, "
                      + CameraMove.MINIMUM_DISTANCE
                      + " to "
                      + CameraMove.MAXIMUM_DISTANCE
                      + "; starts at the current view's distance, kept between 2 and 12."),
              rangeParam(
                  PARAM_HEIGHT,
                  "Blocks above the target; starts at the current view's height, kept between -2"
                      + " and 8."),
              rangeParam(
                  PARAM_SIDE, "Blocks to the right of the line towards the target; starts at 0."),
              of(CameraPlayCommandHandler.PARAM_DURATION_TICKS, INTEGER)
                  .noting(
                      "Ticks of the move, 1 to "
                          + CameraPath.MAXIMUM_TICKS
                          + "; the move stops while the game is paused."),
              of(CameraPlayCommandHandler.PARAM_HOLD_BEFORE_TICKS, INTEGER)
                  .optional()
                  .noting("Ticks held on the start pose; defaults to 0."),
              of(CameraPlayCommandHandler.PARAM_HOLD_AFTER_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "Ticks held on the end pose; defaults to 0. The view stays there until "
                          + CameraReleaseCommandHandler.COMMAND
                          + "."),
              of(CameraPlayCommandHandler.PARAM_EASING, STRING)
                  .optional()
                  .allowing(Easing.class)
                  .noting("Defaults to ease_in_out."),
              of(PARAM_LOOK, STRING)
                  .optional()
                  .allowing(CameraMoveLook.class)
                  .noting(
                      "target keeps facing the target, fixed keeps the start facing while the"
                          + " camera moves; defaults to target."),
              of(PARAM_BOB, OBJECT)
                  .optional()
                  .noting(
                      "A slow wave on top of the move as amplitude in blocks (0 to "
                          + CameraBob.MAXIMUM_AMPLITUDE
                          + "), periodTicks ("
                          + CameraBob.MINIMUM_PERIOD_TICKS
                          + " to "
                          + CameraBob.MAXIMUM_PERIOD_TICKS
                          + ", defaults to "
                          + DEFAULT_BOB_PERIOD_TICKS
                          + ") and axis vertical or sideways (defaults to vertical); overrides the"
                          + " hover preset."),
              CameraResponses.SHAKE_PARAM,
              CameraResponses.SHOW_PLAYER_PARAM,
              of(PARAM_DRY_RUN, BOOLEAN)
                  .optional()
                  .noting(
                      "Answers the start and end pose without moving the view; defaults to"
                          + " false."))
          .withResult(RESULT_FIELDS)
          .withErrors(INVALID_PARAMS, CAPABILITY_UNAVAILABLE, QUEUE_FULL, TIMEOUT);

  private final CameraService cameraService;
  private final ClientTaskExecutor clientTaskExecutor;

  public CameraMoveCommandHandler(
      CameraService cameraService, ClientTaskExecutor clientTaskExecutor) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  private static FieldContract[] resultFields() {
    List<FieldContract> fields = new ArrayList<>(List.of(CameraResponses.STATE_FIELDS));
    fields.add(
        of(FIELD_FROM, OBJECT)
            .noting("The start pose as position, yaw and pitch, without bob and shake."));
    fields.add(
        of(FIELD_TO, OBJECT)
            .noting(
                "The end pose in the same shape, for the target's current position. "
                    + CameraPlayCommandHandler.COMMAND
                    + " takes both as keyframes."));
    return fields.toArray(FieldContract[]::new);
  }

  private static FieldContract rangeParam(String name, String meaning) {
    return of(name, OBJECT)
        .optional()
        .noting(meaning + " Takes from and either to or by; a lone from keeps the presets' change.");
  }

  static CameraMoveRequest requestOf(JsonObject params) {
    CameraTarget lookAt = CameraResponses.lookAtOf(params);
    if (lookAt == null) {
      throw new InvalidParameterException(
          "Parameter " + CameraResponses.FIELD_LOOK_AT + " is required.");
    }

    List<CameraMovePreset> presets = presetsOf(params);
    CameraRangeOverride angle = rangeOf(params, PARAM_ANGLE);
    CameraRangeOverride distance = rangeOf(params, PARAM_DISTANCE);
    CameraRangeOverride height = rangeOf(params, PARAM_HEIGHT);
    CameraRangeOverride side = rangeOf(params, PARAM_SIDE);
    int durationTicks =
        Parameters.requiredBoundedInt(
            params, CameraPlayCommandHandler.PARAM_DURATION_TICKS, 1, CameraPath.MAXIMUM_TICKS);
    int holdBeforeTicks =
        Parameters.optionalBoundedInt(
            params, CameraPlayCommandHandler.PARAM_HOLD_BEFORE_TICKS, 0, 0, CameraPath.MAXIMUM_TICKS);
    int holdAfterTicks =
        Parameters.optionalBoundedInt(
            params, CameraPlayCommandHandler.PARAM_HOLD_AFTER_TICKS, 0, 0, CameraPath.MAXIMUM_TICKS);
    Easing easing =
        Parameters.optionalEnum(params, CameraPlayCommandHandler.PARAM_EASING, Easing.EASE_IN_OUT);
    CameraMoveLook look = Parameters.optionalEnum(params, PARAM_LOOK, CameraMoveLook.TARGET);
    CameraBob bob = bobOf(params);

    return new CameraMoveRequest(
        lookAt,
        presets,
        angle,
        distance,
        height,
        side,
        durationTicks,
        holdBeforeTicks,
        holdAfterTicks,
        easing,
        look,
        bob);
  }

  private static List<CameraMovePreset> presetsOf(JsonObject params) {
    if (Parameters.isAbsent(params, PARAM_PRESETS)) {
      return List.of();
    }

    if (!params.get(PARAM_PRESETS).isJsonArray()) {
      throw new InvalidParameterException(
          "Parameter " + PARAM_PRESETS + " must be an array of preset names.");
    }

    JsonArray entries = params.getAsJsonArray(PARAM_PRESETS);
    if (entries.size() > MAXIMUM_PRESETS) {
      throw new InvalidParameterException(
          "Parameter " + PARAM_PRESETS + " must hold at most " + MAXIMUM_PRESETS + " presets.");
    }

    List<CameraMovePreset> presets = new ArrayList<>(entries.size());
    for (int i = 0; i < entries.size(); i++) {
      String subject = PARAM_PRESETS + "[" + i + "]";
      String wireName = Parameters.stringOf(subject, entries.get(i));
      CameraMovePreset preset = WireNamed.fromWireName(CameraMovePreset.class, wireName);
      if (preset == null) {
        throw new InvalidParameterException(
            subject
                + " must be one of "
                + WireNamed.wireNames(CameraMovePreset.class)
                + " but was "
                + wireName
                + ".");
      }
      presets.add(preset);
    }

    return presets;
  }

  private static CameraRangeOverride rangeOf(JsonObject params, String name) {
    JsonObject range = Parameters.optionalObject(params, name);
    if (range == null) {
      return CameraRangeOverride.NONE;
    }

    String subject = "Parameter " + name;
    Double from = optionalNumberField(subject, range, FIELD_FROM);
    Double to = optionalNumberField(subject, range, FIELD_TO);
    Double by = optionalNumberField(subject, range, FIELD_BY);
    if (to != null && by != null) {
      throw new InvalidParameterException(
          subject + " takes " + FIELD_TO + " or " + FIELD_BY + ", not both.");
    }

    return new CameraRangeOverride(from, to, by);
  }

  private static Double optionalNumberField(String subject, JsonObject object, String field) {
    JsonElement value = object.get(field);
    if (value == null || value.isJsonNull()) {
      return null;
    }

    return Parameters.numberOf(subject + "." + field, value);
  }

  private static CameraBob bobOf(JsonObject params) {
    JsonObject bob = Parameters.optionalObject(params, PARAM_BOB);
    if (bob == null) {
      return null;
    }

    String subject = "Parameter " + PARAM_BOB;
    double amplitude = Parameters.requiredNumberField(subject, bob, FIELD_AMPLITUDE);
    int periodTicks =
        Parameters.optionalBoundedIntField(
            subject,
            bob,
            FIELD_PERIOD_TICKS,
            DEFAULT_BOB_PERIOD_TICKS,
            CameraBob.MINIMUM_PERIOD_TICKS,
            CameraBob.MAXIMUM_PERIOD_TICKS);
    CameraBobAxis axis = axisOf(subject, bob);

    return InvalidParameterException.rejecting(() -> new CameraBob(amplitude, periodTicks, axis));
  }

  private static CameraBobAxis axisOf(String subject, JsonObject bob) {
    String wireName = Parameters.optionalStringField(subject, bob, FIELD_AXIS);
    if (wireName == null) {
      return CameraBobAxis.VERTICAL;
    }

    CameraBobAxis axis = WireNamed.fromWireName(CameraBobAxis.class, wireName);
    if (axis == null) {
      throw new InvalidParameterException(
          subject
              + "."
              + FIELD_AXIS
              + " must be one of "
              + WireNamed.wireNames(CameraBobAxis.class)
              + " but was "
              + wireName
              + ".");
    }

    return axis;
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CameraMoveRequest request = requestOf(params);
    double shakeStrength = CameraResponses.shakeOf(params);
    boolean showsPlayer =
        Parameters.optionalFlag(params, CameraResponses.FIELD_SHOW_PLAYER, false);
    boolean dryRun = Parameters.optionalFlag(params, PARAM_DRY_RUN, false);
    String sessionId = context.session().id();

    return CommandResult.deferred(
        this.cameraService
            .resolved(request.lookAt())
            .thenCompose(
                lookAt ->
                    this.clientTaskExecutor.submit(
                        ThreadAffinity.CLIENT_TICK,
                        COMMAND,
                        () ->
                            this.moveOnClientThread(
                                sessionId,
                                request.withLookAt(lookAt),
                                showsPlayer,
                                shakeStrength,
                                dryRun)))
            .exceptionally(
                throwable -> CommandResult.failed(CameraResponses.failureOf(throwable))));
  }

  private CommandResult moveOnClientThread(
      String sessionId,
      CameraMoveRequest request,
      boolean showsPlayer,
      double shakeStrength,
      boolean dryRun) {
    CameraKeyframe from;
    CameraKeyframe to;
    CameraPathStatus status = this.cameraService.pathStatus();
    try {
      CameraMove move = this.cameraService.moveOnClientThread(request);
      from = this.cameraService.poseOnClientThread(move, 0.0d);
      to = this.cameraService.poseOnClientThread(move, move.totalTicks());
      if (!dryRun) {
        status =
            this.cameraService.playOnClientThread(sessionId, move, showsPlayer, shakeStrength);
      }
    } catch (IllegalArgumentException | IllegalStateException e) {
      return CommandResult.failed(CameraResponses.failureOf(e));
    }

    JsonObject result = CameraResponses.state(this.cameraService.shot(), status);
    result.add(FIELD_FROM, CameraResponses.keyframe(from));
    result.add(FIELD_TO, CameraResponses.keyframe(to));
    return CommandResult.ok(result);
  }
}
