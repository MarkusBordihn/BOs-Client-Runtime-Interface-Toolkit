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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.WireNamed;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ScreenshotRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCropField;
import java.util.Objects;

public final class ScreenshotCommandHandler implements CommandHandler {

  public static final String COMMAND = "capture.screenshot";

  private static final String PARAM_SPACE = "space";
  private static final String PARAM_MAX_WIDTH = "maxWidth";
  private static final String PARAM_FORMAT = "format";
  private static final String PARAM_TRANSFER = "transfer";
  private static final String PARAM_CROP = "crop";
  private static final String PARAM_CROP_TO = "cropTo";
  private static final String PARAM_FRAME_ID = "frameId";

  private final ScreenshotService screenshotService;

  public ScreenshotCommandHandler(ScreenshotService screenshotService) {
    this.screenshotService = Objects.requireNonNull(screenshotService, "screenshotService");
  }

  private static ScreenshotRequest parse(JsonObject params) {
    ScreenshotRequest request = ScreenshotRequest.DEFAULT;
    request =
        request
            .withSpace(Parameters.optionalEnum(params, PARAM_SPACE, request.space()))
            .withMaxWidth(Parameters.boxedBoundedInt(params, PARAM_MAX_WIDTH, 1, Integer.MAX_VALUE))
            .withTransfer(Parameters.optionalEnum(params, PARAM_TRANSFER, request.transfer()))
            .withCrop(region(params, PARAM_CROP))
            .withCropTarget(cropTarget(params, PARAM_CROP, PARAM_CROP_TO))
            .withFrameId(Parameters.optionalString(params, PARAM_FRAME_ID, null));
    if (!Parameters.isAbsent(params, PARAM_FORMAT)) {
      request = request.withFormat(format(Parameters.requiredString(params, PARAM_FORMAT)));
    }

    if (request.frameId() != null) {
      requireRetainedFrameParameters(params, request);
    }

    return request;
  }

  private static void requireRetainedFrameParameters(JsonObject params, ScreenshotRequest request) {
    if (!Parameters.isAbsent(params, PARAM_SPACE)
        || !Parameters.isAbsent(params, PARAM_MAX_WIDTH)
        || !Parameters.isAbsent(params, PARAM_CROP)
        || !Parameters.isAbsent(params, PARAM_CROP_TO)) {
      throw new InvalidParameterException(
          "Parameter frameId encodes the retained frame as it is and refuses space, maxWidth,"
              + " crop and cropTo.");
    }

    if (request.transfer() == ImageTransfer.RETAIN) {
      throw new InvalidParameterException(
          "Parameter frameId needs transfer binary, base64 or file, the frame is retained"
              + " already.");
    }
  }

  static CropRegion region(JsonObject params, String name) {
    JsonObject region = Parameters.optionalObject(params, name);
    if (region == null) {
      return null;
    }

    return InvalidParameterException.rejecting(
        () ->
            new CropRegion(
                regionValue(region, name, CaptureCropField.X),
                regionValue(region, name, CaptureCropField.Y),
                regionValue(region, name, CaptureCropField.WIDTH),
                regionValue(region, name, CaptureCropField.HEIGHT)));
  }

  static CropTarget cropTarget(JsonObject params, String regionName, String targetName) {
    CropTarget cropTarget = Parameters.boxedEnum(params, targetName, CropTarget.class);
    if (cropTarget != null && !Parameters.isAbsent(params, regionName)) {
      throw new InvalidParameterException(
          "Parameters " + regionName + " and " + targetName + " exclude each other.");
    }

    return cropTarget;
  }

  private static int regionValue(JsonObject region, String name, CaptureCropField field) {
    JsonElement value = region.get(field.wireName());
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new InvalidParameterException(
          "Parameter " + name + "." + field.wireName() + " must be a number.");
    }
    double number = value.getAsDouble();
    int whole = (int) number;
    if (whole != number) {
      throw new InvalidParameterException(
          "Parameter " + name + "." + field.wireName() + " must be a whole number.");
    }

    return whole;
  }

  private static ImageFormat format(String wireName) {
    ImageFormat format = WireNamed.fromWireName(ImageFormat.class, wireName);
    if (format == null) {
      throw new InvalidParameterException(
          "Parameter format must be one of png, jpeg, auto but was " + wireName + ".");
    }

    return format;
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CAPTURE_SCREENSHOT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ScreenshotRequest request = parse(params);

    return this.screenshotService.request(context, request);
  }
}
