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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.AwaitedRatio;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.AwaitedRatio.RatioBound;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompareCommandHandlerTest {

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final ScreenshotService screenshotService =
      new ScreenshotService(
          ToolkitConfig.DEFAULT,
          this.clientTaskExecutor,
          new RuntimeStateService(),
          () -> CaptureFixtures.frame(32, 18),
          null);
  private final CompareCommandHandler handler = new CompareCommandHandler(this.screenshotService);

  private static JsonObject baseline() {
    JsonObject params = new JsonObject();
    params.addProperty("baseline", "7");
    return params;
  }

  private static JsonObject awaitStable(int frames) {
    JsonObject awaitStable = new JsonObject();
    awaitStable.addProperty("frames", frames);
    return awaitStable;
  }

  @AfterEach
  void stopService() {
    this.clientTaskExecutor.cancelAll();
    this.screenshotService.stop();
  }

  @Test
  @DisplayName("The handler requires the screenshot capture capability")
  void handlerRequiresCaptureCapability() {
    Assertions.assertEquals("capture.compare", CompareCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.CAPTURE_SCREENSHOT.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Only a baseline compares once without tolerance and without retaining")
  void baselineAloneUsesTheDefaults() {
    CompareRequest request = CompareCommandHandler.parse(baseline());

    Assertions.assertEquals(CompareRequest.of("7"), request);
    Assertions.assertFalse(request.awaitsStableFrames());
  }

  @Test
  @DisplayName("Tolerance, region, awaitStable and retain are read into the request")
  void everyParameterIsRead() {
    JsonObject region = new JsonObject();
    region.addProperty("x", 2);
    region.addProperty("y", 3);
    region.addProperty("width", 8);
    region.addProperty("height", 6);
    JsonObject stable = awaitStable(4);
    stable.addProperty("timeoutMillis", 500);
    JsonObject params = baseline();
    params.addProperty("tolerance", 12);
    params.add("region", region);
    params.add("awaitStable", stable);
    params.addProperty("retain", true);

    Assertions.assertEquals(
        CompareRequest.of("7")
            .withTolerance(12)
            .withRegion(new CropRegion(2, 3, 8, 6))
            .withStableFrames(4, 500)
            .withRetain(true),
        CompareCommandHandler.parse(params));
  }

  @Test
  @DisplayName("A missing baseline and values beyond their range are refused")
  void missingBaselineAndOutOfRangeValuesAreRefused() {
    JsonObject highTolerance = baseline();
    highTolerance.addProperty("tolerance", CompareRequest.MAXIMUM_TOLERANCE + 1);
    JsonObject singleFrame = baseline();
    singleFrame.add("awaitStable", awaitStable(1));
    JsonObject manyFrames = baseline();
    manyFrames.add("awaitStable", awaitStable(CompareRequest.MAXIMUM_STABLE_FRAMES + 1));
    JsonObject longTimeout = baseline();
    JsonObject stable = awaitStable(2);
    stable.addProperty("timeoutMillis", CompareRequest.MAXIMUM_STABLE_TIMEOUT_MILLIS + 1);
    longTimeout.add("awaitStable", stable);
    JsonObject emptyRegion = baseline();
    JsonObject region = new JsonObject();
    region.addProperty("x", 0);
    emptyRegion.add("region", region);

    List<JsonObject> refused =
        List.of(new JsonObject(), highTolerance, singleFrame, manyFrames, longTimeout, emptyRegion);
    for (JsonObject params : refused) {
      Assertions.assertThrows(
          InvalidParameterException.class,
          () -> CompareCommandHandler.parse(params),
          params.toString());
    }
  }

  @Test
  @DisplayName("awaitRatio reads exactly one bound and its timeout")
  void awaitRatioReadsOneBound() {
    JsonObject atMost = new JsonObject();
    atMost.addProperty("atMost", 0.25);
    atMost.addProperty("timeoutMillis", 800);
    JsonObject params = baseline();
    params.add("awaitRatio", atMost);

    Assertions.assertEquals(
        CompareRequest.of("7").withAwaitedRatio(new AwaitedRatio(RatioBound.AT_MOST, 0.25, 800)),
        CompareCommandHandler.parse(params));
  }

  @Test
  @DisplayName("awaitRatio without a bound, with both bounds or next to awaitStable is refused")
  void awaitRatioMisuseIsRefused() {
    JsonObject noBound = baseline();
    noBound.add("awaitRatio", new JsonObject());
    JsonObject bothBounds = baseline();
    JsonObject both = new JsonObject();
    both.addProperty("above", 0.1);
    both.addProperty("atMost", 0.2);
    bothBounds.add("awaitRatio", both);
    JsonObject outOfRange = baseline();
    JsonObject tooHigh = new JsonObject();
    tooHigh.addProperty("above", 1.5);
    outOfRange.add("awaitRatio", tooHigh);
    JsonObject withStable = baseline();
    JsonObject above = new JsonObject();
    above.addProperty("above", 0.1);
    withStable.add("awaitRatio", above);
    withStable.add("awaitStable", awaitStable(2));

    for (JsonObject params : List.of(noBound, bothBounds, outOfRange, withStable)) {
      Assertions.assertThrows(
          InvalidParameterException.class,
          () -> CompareCommandHandler.parse(params),
          params.toString());
    }
  }

  @Test
  @DisplayName("A baseline that was never retained is refused")
  void unknownBaselineIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(
                CommandResult.Failed.class, CommandFixtures.handled(this.handler, baseline()))
            .error()
            .code());
  }
}
