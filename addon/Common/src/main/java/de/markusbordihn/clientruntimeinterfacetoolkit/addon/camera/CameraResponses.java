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
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.addon.data.camera.CameraPlacement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.FieldContract;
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

  static final FieldContract[] STATE_FIELDS = {
    of(FIELD_DETACHED, BOOLEAN).noting("False while the view follows the player's eyes."),
    of(FIELD_MODE, STRING).orNull().allowing(CameraMode.class),
    of(FIELD_POSITION, OBJECT).orNull().noting("The eye position as x, y and z."),
    of(FIELD_YAW, NUMBER).orNull(),
    of(FIELD_PITCH, NUMBER).orNull()
  };

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private CameraResponses() {}

  static JsonObject state(CameraPlacement placement) {
    JsonObject result = new JsonObject();
    result.addProperty(FIELD_DETACHED, placement != null);
    if (placement == null) {
      result.add(FIELD_MODE, null);
      result.add(FIELD_POSITION, null);
      result.add(FIELD_YAW, null);
      result.add(FIELD_PITCH, null);
      return result;
    }

    JsonObject position = new JsonObject();
    position.addProperty(FIELD_X, placement.eyeX());
    position.addProperty(FIELD_Y, placement.eyeY());
    position.addProperty(FIELD_Z, placement.eyeZ());
    result.addProperty(FIELD_MODE, CameraMode.FIXED.wireName());
    result.add(FIELD_POSITION, position);
    result.addProperty(FIELD_YAW, placement.yawDegrees());
    result.addProperty(FIELD_PITCH, placement.pitchDegrees());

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
