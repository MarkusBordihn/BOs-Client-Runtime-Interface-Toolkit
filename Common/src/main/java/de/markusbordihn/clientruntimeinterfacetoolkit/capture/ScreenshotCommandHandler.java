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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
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

  private final ScreenshotService screenshotService;

  public ScreenshotCommandHandler(ScreenshotService screenshotService) {
    this.screenshotService = Objects.requireNonNull(screenshotService, "screenshotService");
  }

  private static ScreenshotRequest parse(JsonObject params) {
    ScreenshotRequest request = ScreenshotRequest.DEFAULT;
    request =
        request
            .withSpace(Parameters.optionalEnum(params, PARAM_SPACE, request.space()))
            .withMaxWidth(Parameters.boxedIntAtLeast(params, PARAM_MAX_WIDTH, 1))
            .withTransfer(Parameters.optionalEnum(params, PARAM_TRANSFER, request.transfer()))
            .withCrop(crop(Parameters.optionalObject(params, PARAM_CROP)));
    if (!Parameters.isAbsent(params, PARAM_FORMAT)) {
      request = request.withFormat(format(Parameters.requiredString(params, PARAM_FORMAT)));
    }

    return request;
  }

  private static CropRegion crop(JsonObject crop) {
    if (crop == null) {
      return null;
    }

    return InvalidParameterException.rejecting(
        () ->
            new CropRegion(
                cropValue(crop, CaptureCropField.X),
                cropValue(crop, CaptureCropField.Y),
                cropValue(crop, CaptureCropField.WIDTH),
                cropValue(crop, CaptureCropField.HEIGHT)));
  }

  private static int cropValue(JsonObject crop, CaptureCropField field) {
    JsonElement value = crop.get(field.wireName());
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new InvalidParameterException(
          "Parameter crop." + field.wireName() + " must be a number.");
    }
    double number = value.getAsDouble();
    int whole = (int) number;
    if (whole != number) {
      throw new InvalidParameterException(
          "Parameter crop." + field.wireName() + " must be a whole number.");
    }

    return whole;
  }

  private static ImageFormat format(String wireName) {
    ImageFormat format = ImageFormat.fromWireName(wireName);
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
