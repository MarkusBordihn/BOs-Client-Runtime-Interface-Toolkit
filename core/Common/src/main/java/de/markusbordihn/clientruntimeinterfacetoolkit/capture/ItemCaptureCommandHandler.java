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

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ItemCaptureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.Objects;

public final class ItemCaptureCommandHandler implements CommandHandler {

  public static final String COMMAND = "capture.item";

  private static final String PARAM_ITEM = "item";
  private static final String PARAM_SIZE = "size";
  private static final String PARAM_TRANSFER = "transfer";

  private final ScreenshotService screenshotService;
  private final RuntimeStateService runtimeStateService;
  private final ItemFrameSource itemFrameSource;

  public ItemCaptureCommandHandler(
      ScreenshotService screenshotService,
      RuntimeStateService runtimeStateService,
      ItemFrameSource itemFrameSource) {
    this.screenshotService = Objects.requireNonNull(screenshotService, "screenshotService");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.itemFrameSource = itemFrameSource;
  }

  private static ItemCaptureRequest parse(JsonObject params) {
    ImageTransfer transfer = Parameters.optionalEnum(params, PARAM_TRANSFER, ImageTransfer.BINARY);
    if (transfer == ImageTransfer.RETAIN) {
      throw new InvalidParameterException(
          "Parameter transfer must be one of binary, base64, file, an item render is never"
              + " retained.");
    }

    return new ItemCaptureRequest(
        Parameters.requiredString(params, PARAM_ITEM),
        Parameters.optionalBoundedInt(
            params,
            PARAM_SIZE,
            ItemCaptureRequest.DEFAULT_SIZE,
            ItemCaptureRequest.MINIMUM_SIZE,
            ItemCaptureRequest.MAXIMUM_SIZE),
        transfer);
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CAPTURE_SCREENSHOT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    ItemCaptureRequest request = parse(params);
    if (this.itemFrameSource == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable(COMMAND + ", no item renderer is installed"));
    }

    if (!this.runtimeStateService.latest().connectionMode().hasWorld()) {
      return CommandResult.failed(ApiError.worldNotLoaded(COMMAND));
    }

    if (!this.itemFrameSource.isRegisteredItem(request.item())) {
      return CommandResult.failed(
          ApiError.invalidParams("Item " + request.item() + " is not registered."));
    }

    return this.screenshotService.requestItem(context, this.itemFrameSource, request);
  }
}
