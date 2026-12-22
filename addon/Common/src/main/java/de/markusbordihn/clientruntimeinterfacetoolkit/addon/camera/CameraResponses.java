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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract.of;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.BOOLEAN;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.NUMBER;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.OBJECT;
import static de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.ValueType.STRING;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraAnchor;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraEntityTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraKeyframe;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPathStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPointTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTaggedTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class CameraResponses {

  static final String FIELD_DETACHED = "detached";
  static final String FIELD_MODE = "mode";
  static final String FIELD_POSITION = "position";
  static final String FIELD_X = "x";
  static final String FIELD_Y = "y";
  static final String FIELD_Z = "z";
  static final String FIELD_YAW = "yaw";
  static final String FIELD_PITCH = "pitch";
  static final String FIELD_SHOW_PLAYER = "showPlayer";
  static final String FIELD_SHAKE = "shake";
  static final String FIELD_TARGET_LOST = "targetLost";
  static final String FIELD_LOOK_AT = "lookAt";
  static final String FIELD_ENTITY = "entity";
  static final String FIELD_TAG = "tag";
  static final String FIELD_ANCHOR = "anchor";
  static final String FIELD_PATH = "path";
  static final String FIELD_PATH_ID = "pathId";
  static final String FIELD_STATE = "state";
  static final String FIELD_ELAPSED_TICKS = "elapsedTicks";
  static final String FIELD_DURATION_TICKS = "durationTicks";
  static final String FIELD_DETAIL = "detail";

  static final FieldContract[] STATE_FIELDS = {
    of(FIELD_DETACHED, BOOLEAN).noting("False while the view follows the player's eyes."),
    of(FIELD_MODE, STRING).orNull().allowing(CameraMode.class),
    of(FIELD_POSITION, OBJECT).orNull().noting("The eye position as x, y and z."),
    of(FIELD_YAW, NUMBER).orNull(),
    of(FIELD_PITCH, NUMBER).orNull(),
    of(FIELD_SHOW_PLAYER, BOOLEAN).orNull(),
    of(FIELD_TARGET_LOST, BOOLEAN)
        .orNull()
        .noting(
            "True while the entity the view faces or follows is not loaded; the view holds its"
                + " last known position meanwhile."),
    of(FIELD_PATH, OBJECT)
        .orNull()
        .noting(
            "The last path played as pathId, state (running, completed, cancelled or failed),"
                + " elapsedTicks, durationTicks including both holds and detail with the reason"
                + " it ended; kept until the next play.")
  };

  static final FieldContract SHOW_PLAYER_PARAM =
      of(FIELD_SHOW_PLAYER, BOOLEAN)
          .optional()
          .noting(
              "Draws the player like the third person view, without its name tag; defaults to"
                  + " false.");

  static final FieldContract SHAKE_PARAM =
      of(FIELD_SHAKE, NUMBER)
          .optional()
          .noting(
              "0 to "
                  + CameraShake.MAXIMUM_STRENGTH
                  + ", defaults to 0. Adds a handheld unrest on top of the move; 1 sways up to "
                  + CameraShake.YAW_DEGREES
                  + " degrees, the same on every take.");

  static final FieldContract LOOK_AT_PARAM =
      of(FIELD_LOOK_AT, OBJECT)
          .optional()
          .noting(
              "What the view keeps facing, overriding yaw and pitch: a point as x, y and z, or an"
                  + " entity as its UUID in entity or its scoreboard tag in tag, with anchor eyes"
                  + " or center, defaulting to eyes. The entity must be loaded at the start, and a"
                  + " tag must be carried by exactly one entity in the player's dimension.");

  private static final int MAXIMUM_TAG_LENGTH = 64;
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private CameraResponses() {}

  static JsonObject state(CameraShot shot, CameraPathStatus pathStatus) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_DETACHED, shot != null);
    if (shot == null) {
      result.add(FIELD_MODE, null);
      result.add(FIELD_POSITION, null);
      result.add(FIELD_YAW, null);
      result.add(FIELD_PITCH, null);
      result.add(FIELD_SHOW_PLAYER, null);
      result.add(FIELD_TARGET_LOST, null);
    } else {
      CameraPlacement placement = shot.lastKnownPlacement();
      result.addProperty(FIELD_MODE, shot.mode().wireName());
      result.add(
          FIELD_POSITION,
          positionOf(new PositionSnapshot(placement.eyeX(), placement.eyeY(), placement.eyeZ())));
      result.addProperty(FIELD_YAW, placement.yawDegrees());
      result.addProperty(FIELD_PITCH, placement.pitchDegrees());
      result.addProperty(FIELD_SHOW_PLAYER, shot.showsPlayer());
      result.addProperty(FIELD_TARGET_LOST, shot.targetLost());
    }
    result.add(FIELD_PATH, pathStatus == null ? null : pathOf(pathStatus));

    return result;
  }

  static double shakeOf(JsonObject params) {
    double strength = Parameters.optionalNumber(params, FIELD_SHAKE, 0.0d);
    if (!(strength >= 0.0d && strength <= CameraShake.MAXIMUM_STRENGTH)) {
      throw new InvalidParameterException(
          "Parameter "
              + FIELD_SHAKE
              + " must be between 0 and "
              + CameraShake.MAXIMUM_STRENGTH
              + " but was "
              + strength
              + ".");
    }

    return strength;
  }

  static CameraTarget lookAtOf(JsonObject params) {
    if (Parameters.isAbsent(params, FIELD_LOOK_AT)) {
      return null;
    }

    String subject = "Parameter " + FIELD_LOOK_AT;
    JsonObject lookAt = Parameters.objectOf(subject, params.get(FIELD_LOOK_AT));
    UUID entity = Parameters.optionalUuidField(subject, lookAt, FIELD_ENTITY);
    String tag =
        tagOf(
            subject + "." + FIELD_TAG, Parameters.optionalStringField(subject, lookAt, FIELD_TAG));
    if (entity == null && tag == null) {
      return new CameraPointTarget(Parameters.positionOf(subject, lookAt));
    }

    return entityTargetOf(
        subject, entity, tag, Parameters.optionalEnum(lookAt, FIELD_ANCHOR, CameraAnchor.EYES));
  }

  static CameraTarget entityTargetOf(
      String subject, UUID entity, String tag, CameraAnchor anchor) {
    if (entity != null && tag != null) {
      throw new InvalidParameterException(
          subject + " takes " + FIELD_ENTITY + " or " + FIELD_TAG + ", not both.");
    }

    if (tag != null) {
      return new CameraTaggedTarget(tag, anchor);
    }

    return new CameraEntityTarget(entity, anchor);
  }

  static String tagOf(String subject, String tag) {
    if (tag == null) {
      return null;
    }

    if (tag.isBlank() || tag.length() > MAXIMUM_TAG_LENGTH) {
      throw new InvalidParameterException(
          subject + " must not be blank and at most " + MAXIMUM_TAG_LENGTH + " characters.");
    }

    return tag;
  }

  static JsonObject keyframe(CameraKeyframe keyframe) {
    JsonObject result = new JsonObject();
    result.add(FIELD_POSITION, positionOf(keyframe.position()));
    result.addProperty(FIELD_YAW, keyframe.yawDegrees());
    result.addProperty(FIELD_PITCH, keyframe.pitchDegrees());

    return result;
  }

  static JsonObject positionOf(PositionSnapshot position) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_X, position.x());
    result.addProperty(FIELD_Y, position.y());
    result.addProperty(FIELD_Z, position.z());

    return result;
  }

  private static JsonObject pathOf(CameraPathStatus status) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_PATH_ID, status.pathId());
    result.addProperty(FIELD_STATE, status.state().wireName());
    result.addProperty(FIELD_ELAPSED_TICKS, status.elapsedTicks());
    result.addProperty(FIELD_DURATION_TICKS, status.durationTicks());
    result.addProperty(FIELD_DETAIL, status.detail());

    return result;
  }

  static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof IllegalArgumentException) {
      return ApiError.invalidParams(cause.getMessage());
    }

    if (cause instanceof IllegalStateException) {
      return ApiError.playerUnavailable();
    }

    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The client tick task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("The camera was not placed before the deadline.");
    }

    log.error("Placing the camera failed.", cause);
    return ApiError.internal();
  }
}
