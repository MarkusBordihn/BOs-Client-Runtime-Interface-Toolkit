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

package de.markusbordihn.clientruntimeinterfacetoolkit.capture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ScreenshotRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCropField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import java.util.Objects;

public final class ScreenshotCommandHandler implements CommandHandler {

  public static final String COMMAND = "capture.screenshot";

  private static final String PARAM_SPACE = "space";
  private static final String PARAM_MAX_WIDTH = "maxWidth";
  private static final String PARAM_FORMAT = "format";
  private static final String PARAM_TRANSFER = "transfer";
  private static final String PARAM_CROP = "crop";

  private final ScreenshotService screenshotService;

  public ScreenshotCommandHandler(ScreenshotService screenshotService) {
    this.screenshotService = Objects.requireNonNull(screenshotService, "screenshotService");
  }

  private static ScreenshotRequest parse(JsonObject params) {
    ScreenshotRequest request = ScreenshotRequest.DEFAULT;
    if (params.has(PARAM_SPACE)) {
      request = request.withSpace(space(string(params, PARAM_SPACE)));
    }
    if (params.has(PARAM_MAX_WIDTH)) {
      request = request.withMaxWidth(maxWidth(params));
    }
    if (params.has(PARAM_FORMAT)) {
      request = request.withFormat(format(string(params, PARAM_FORMAT)));
    }
    if (params.has(PARAM_TRANSFER)) {
      request = request.withTransfer(transfer(string(params, PARAM_TRANSFER)));
    }
    if (params.has(PARAM_CROP)) {
      request = request.withCrop(crop(params));
    }

    return request;
  }

  private static CropRegion crop(JsonObject params) {
    JsonElement value = params.get(PARAM_CROP);
    if (value.isJsonNull()) {
      return null;
    }

    if (!value.isJsonObject()) {
      throw new IllegalArgumentException("Parameter crop must be an object.");
    }

    JsonObject crop = value.getAsJsonObject();
    return new CropRegion(
        cropValue(crop, CaptureCropField.X),
        cropValue(crop, CaptureCropField.Y),
        cropValue(crop, CaptureCropField.WIDTH),
        cropValue(crop, CaptureCropField.HEIGHT));
  }

  private static int cropValue(JsonObject crop, CaptureCropField field) {
    JsonElement value = crop.get(field.wireName());
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException(
          "Parameter crop." + field.wireName() + " must be a number.");
    }

    return value.getAsInt();
  }

  private static CoordinateSpace space(String wireName) {
    CoordinateSpace space = CoordinateSpace.fromWireName(wireName);
    if (space == null) {
      throw new IllegalArgumentException(
          "Parameter space must be one of gui, window but was " + wireName + ".");
    }

    return space;
  }

  private static ImageFormat format(String wireName) {
    ImageFormat format = ImageFormat.fromWireName(wireName);
    if (format == null) {
      throw new IllegalArgumentException(
          "Parameter format must be one of png, jpeg, auto but was " + wireName + ".");
    }

    return format;
  }

  private static ImageTransfer transfer(String wireName) {
    ImageTransfer transfer = ImageTransfer.fromWireName(wireName);
    if (transfer == null) {
      throw new IllegalArgumentException(
          "Parameter transfer must be one of binary, base64, file but was " + wireName + ".");
    }

    return transfer;
  }

  private static Integer maxWidth(JsonObject params) {
    JsonElement value = params.get(PARAM_MAX_WIDTH);
    if (value.isJsonNull()) {
      return null;
    }

    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("Parameter maxWidth must be a number.");
    }

    int maxWidth = value.getAsInt();
    if (maxWidth < 1) {
      throw new IllegalArgumentException("Parameter maxWidth must be positive but was " + maxWidth);
    }

    return maxWidth;
  }

  private static String string(JsonObject params, String name) {
    JsonElement value = params.get(name);
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Parameter " + name + " must be a string.");
    }

    return value.getAsString();
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CAPTURE_SCREENSHOT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ScreenshotRequest request;
    try {
      request = parse(params);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return this.screenshotService.request(context, request);
  }
}
