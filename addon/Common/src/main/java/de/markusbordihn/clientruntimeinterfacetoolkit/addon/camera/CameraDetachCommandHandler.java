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
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.INTEGER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.ToolkitAddonExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraAnchor;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraFollow;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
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
import java.util.Objects;
import java.util.UUID;

public final class CameraDetachCommandHandler implements CommandHandler {

  public static final String COMMAND = ToolkitAddonExtension.COMMAND_PREFIX + ".camera.detach";

  public static final int MINIMUM_PITCH_DEGREES = -90;
  public static final int MAXIMUM_PITCH_DEGREES = 90;

  static final String PARAM_OFFSET = "offset";
  static final String PARAM_SMOOTHING_TICKS = "smoothingTicks";

  public static final CommandContract CONTRACT =
      CommandContract.of(COMMAND, "Shows the world from a point of its own instead of the player.")
          .withAvailability(CommandAvailability.SINGLEPLAYER)
          .withParams(
              of(CameraResponses.FIELD_MODE, STRING)
                  .optional()
                  .allowing(CameraMode.class)
                  .noting(
                      "fixed holds position and rotation, follow keeps offset from an entity;"
                          + " defaults to fixed. A path starts with "
                          + CameraPlayCommandHandler.COMMAND
                          + "."),
              of(CameraResponses.FIELD_POSITION, OBJECT)
                  .optional()
                  .noting(
                      "Required for fixed: the eye position as the numbers x, y and z, fractions"
                          + " included, inside a loaded chunk."),
              of(CameraResponses.FIELD_ENTITY, STRING)
                  .optional()
                  .noting("Required for follow: the UUID of a loaded entity."),
              of(CameraResponses.FIELD_ANCHOR, STRING)
                  .optional()
                  .allowing(CameraAnchor.class)
                  .noting("The point of the followed entity offset starts from; defaults to eyes."),
              of(PARAM_OFFSET, OBJECT)
                  .optional()
                  .noting(
                      "Required for follow: the eye position relative to anchor as x, y and z."),
              of(PARAM_SMOOTHING_TICKS, INTEGER)
                  .optional()
                  .noting(
                      "Follow only: 0 to "
                          + CameraFollow.MAXIMUM_SMOOTHING_TICKS
                          + " ticks the view trails the entity by, defaults to 0. The view faces"
                          + " the entity unless lookAt is set."),
              CameraResponses.LOOK_AT_PARAM,
              of(CameraResponses.FIELD_YAW, NUMBER)
                  .optional()
                  .noting("Degrees, 0 faces south and 90 west; defaults to 0."),
              of(CameraResponses.FIELD_PITCH, NUMBER)
                  .optional()
                  .noting("Degrees from -90 straight up to 90 straight down; defaults to 0."),
              CameraResponses.SHOW_PLAYER_PARAM)
          .withResult(CameraResponses.STATE_FIELDS)
          .withErrors(INVALID_PARAMS, CAPABILITY_UNAVAILABLE, QUEUE_FULL, TIMEOUT);

  private final CameraService cameraService;
  private final ClientTaskExecutor clientTaskExecutor;

  public CameraDetachCommandHandler(
      CameraService cameraService, ClientTaskExecutor clientTaskExecutor) {
    this.cameraService = Objects.requireNonNull(cameraService, "cameraService");
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
  }

  static CameraMode modeOf(JsonObject params) {
    CameraMode mode = Parameters.optionalEnum(params, CameraResponses.FIELD_MODE, CameraMode.FIXED);
    if (mode == CameraMode.PATH) {
      throw new InvalidParameterException(
          "Parameter "
              + CameraResponses.FIELD_MODE
              + " must be fixed or follow, a path starts with "
              + CameraPlayCommandHandler.COMMAND
              + ".");
    }

    return mode;
  }

  static CameraFollow followOf(JsonObject params) {
    UUID entity = Parameters.requiredUuid(params, CameraResponses.FIELD_ENTITY);
    CameraAnchor anchor =
        Parameters.optionalEnum(params, CameraResponses.FIELD_ANCHOR, CameraAnchor.EYES);
    if (Parameters.isAbsent(params, PARAM_OFFSET)) {
      throw new InvalidParameterException("Parameter " + PARAM_OFFSET + " is required.");
    }

    PositionSnapshot offset =
        Parameters.positionOf("Parameter " + PARAM_OFFSET, params.get(PARAM_OFFSET));
    int smoothingTicks =
        Parameters.optionalBoundedInt(
            params, PARAM_SMOOTHING_TICKS, 0, 0, CameraFollow.MAXIMUM_SMOOTHING_TICKS);

    return new CameraFollow(new CameraEntityTarget(entity, anchor), offset, smoothingTicks);
  }

  static CameraPlacement placementOf(JsonObject params) {
    if (Parameters.isAbsent(params, CameraResponses.FIELD_POSITION)) {
      throw new InvalidParameterException(
          "Parameter " + CameraResponses.FIELD_POSITION + " is required.");
    }

    double pitch = Parameters.optionalNumber(params, CameraResponses.FIELD_PITCH, 0.0d);
    if (pitch < MINIMUM_PITCH_DEGREES || pitch > MAXIMUM_PITCH_DEGREES) {
      throw new InvalidParameterException(
          "Parameter "
              + CameraResponses.FIELD_PITCH
              + " must be between "
              + MINIMUM_PITCH_DEGREES
              + " and "
              + MAXIMUM_PITCH_DEGREES
              + " but was "
              + pitch
              + ".");
    }

    PositionSnapshot position =
        Parameters.positionOf(
            "Parameter " + CameraResponses.FIELD_POSITION,
            params.get(CameraResponses.FIELD_POSITION));
    return new CameraPlacement(
        position.x(),
        position.y(),
        position.z(),
        (float) Parameters.optionalNumber(params, CameraResponses.FIELD_YAW, 0.0d),
        (float) pitch);
  }

  @Override
  public Capability capability() {
    return CameraService.CAPABILITY;
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    CameraTarget lookAt = CameraResponses.lookAtOf(params);
    boolean showsPlayer = Parameters.optionalFlag(params, CameraResponses.FIELD_SHOW_PLAYER, false);
    String sessionId = context.session().id();
    Runnable detach;
    if (modeOf(params) == CameraMode.FOLLOW) {
      CameraFollow follow = followOf(params);
      detach =
          () -> this.cameraService.followOnClientThread(sessionId, follow, lookAt, showsPlayer);
    } else {
      CameraPlacement placement = placementOf(params);
      detach =
          () -> this.cameraService.detachOnClientThread(sessionId, placement, lookAt, showsPlayer);
    }

    return CommandResult.deferred(
        this.clientTaskExecutor
            .submit(ThreadAffinity.CLIENT_TICK, COMMAND, () -> this.detachOnClientThread(detach))
            .exceptionally(
                throwable -> CommandResult.failed(CameraResponses.failureOf(throwable))));
  }

  private CommandResult detachOnClientThread(Runnable detach) {
    try {
      detach.run();
    } catch (IllegalArgumentException | IllegalStateException e) {
      return CommandResult.failed(CameraResponses.failureOf(e));
    }

    return CommandResult.ok(
        CameraResponses.state(this.cameraService.shot(), this.cameraService.pathStatus()));
  }
}
