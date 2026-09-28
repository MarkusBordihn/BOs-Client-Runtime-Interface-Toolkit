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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.Capability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureStableField;
import java.util.Objects;

public final class CompareCommandHandler implements CommandHandler {

  public static final String COMMAND = "capture.compare";

  private static final String PARAM_BASELINE = "baseline";
  private static final String PARAM_TOLERANCE = "tolerance";
  private static final String PARAM_REGION = "region";
  private static final String PARAM_AWAIT_STABLE = "awaitStable";
  private static final String PARAM_RETAIN = "retain";

  private final ScreenshotService screenshotService;

  public CompareCommandHandler(ScreenshotService screenshotService) {
    this.screenshotService = Objects.requireNonNull(screenshotService, "screenshotService");
  }

  static CompareRequest parse(JsonObject params) {
    CompareRequest request =
        CompareRequest.of(Parameters.requiredString(params, PARAM_BASELINE))
            .withTolerance(
                Parameters.optionalBoundedInt(
                    params, PARAM_TOLERANCE, 0, 0, CompareRequest.MAXIMUM_TOLERANCE))
            .withRegion(ScreenshotCommandHandler.region(params, PARAM_REGION))
            .withRetain(Parameters.optionalFlag(params, PARAM_RETAIN, false));
    JsonObject awaitStable = Parameters.optionalObject(params, PARAM_AWAIT_STABLE);
    if (awaitStable == null) {
      return request;
    }

    return request.withStableFrames(
        Parameters.requiredBoundedInt(
            awaitStable,
            CaptureStableField.FRAMES.wireName(),
            CompareRequest.MINIMUM_STABLE_FRAMES,
            CompareRequest.MAXIMUM_STABLE_FRAMES),
        Parameters.optionalBoundedInt(
            awaitStable,
            CaptureStableField.TIMEOUT_MILLIS.wireName(),
            CompareRequest.DEFAULT_STABLE_TIMEOUT_MILLIS,
            1,
            CompareRequest.MAXIMUM_STABLE_TIMEOUT_MILLIS));
  }

  @Override
  public Capability capability() {
    return ToolkitCapability.CAPTURE_SCREENSHOT.capability();
  }

  @Override
  public CommandResult handle(CommandContext context, JsonObject params) {
    return this.screenshotService.compare(parse(params));
  }
}
