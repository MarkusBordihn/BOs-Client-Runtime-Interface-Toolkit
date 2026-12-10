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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.params;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capability.ToolkitCapability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenshotCommandHandlerTest {

  private static final long RESULT_TIMEOUT_SECONDS = 10L;

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final ScreenshotService screenshotService =
      new ScreenshotService(
          ToolkitConfig.DEFAULT,
          this.clientTaskExecutor,
          new RuntimeStateService(),
          () -> CaptureFixtures.frame(32, 18),
          (extension, image) -> new CaptureFile("captures/capture." + extension, "/url"));
  private final ScreenshotCommandHandler handler =
      new ScreenshotCommandHandler(this.screenshotService);

  private static JsonObject crop(int x, int y, int width, int height) {
    JsonObject crop = new JsonObject();
    crop.addProperty("x", x);
    crop.addProperty("y", y);
    crop.addProperty("width", width);
    crop.addProperty("height", height);
    return crop;
  }

  private ApiErrorCode errorCodeOf(JsonObject params) {
    return Assertions.assertInstanceOf(
            CommandResult.Failed.class, CommandFixtures.handled(this.handler, params))
        .error()
        .code();
  }

  @AfterEach
  void stopService() {
    this.clientTaskExecutor.cancelAll();
    this.screenshotService.stop();
  }

  @Test
  @DisplayName("The handler requires the screenshot capture capability")
  void handlerRequiresCaptureCapability() {
    Assertions.assertEquals("capture.screenshot", ScreenshotCommandHandler.COMMAND);
    Assertions.assertEquals(
        ToolkitCapability.CAPTURE_SCREENSHOT.capability(), this.handler.capability());
  }

  @Test
  @DisplayName("Without any parameter the defaults are used and a capture is scheduled")
  void defaultsScheduleACapture() throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class, CommandFixtures.handled(this.handler, new JsonObject()));

    Assertions.assertFalse(deferred.future().isDone(), "The capture did not wait for a frame.");

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);

    Assertions.assertInstanceOf(
        CommandResult.OkWithBinaryFrame.class,
        deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS));
  }

  @Test
  @DisplayName("An unknown enum value names the accepted values")
  void unknownEnumValueNamesTheAcceptedValues() {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(params("space", "world")));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(params("format", "gif")));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(params("transfer", "stream")));
  }

  @Test
  @DisplayName("A parameter of the wrong type is refused instead of being coerced")
  void parameterOfTheWrongTypeIsRefused() {
    JsonObject numericSpace = new JsonObject();
    numericSpace.addProperty("space", 1);

    JsonObject textualMaxWidth = new JsonObject();
    textualMaxWidth.addProperty("maxWidth", "640");

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(numericSpace));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(textualMaxWidth));
  }

  @Test
  @DisplayName("A maxWidth below one pixel is refused")
  void maxWidthBelowOnePixelIsRefused() {
    JsonObject params = new JsonObject();
    params.addProperty("maxWidth", 0);

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(params));
  }

  @Test
  @DisplayName("An explicit null maxWidth falls back to the unscaled capture")
  void nullMaxWidthFallsBackToTheUnscaledCapture() {
    JsonObject params = new JsonObject();
    params.add("maxWidth", null);

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class, CommandFixtures.handled(this.handler, params));
  }

  @Test
  @DisplayName("A complete crop is accepted and scheduled")
  void completeCropIsAccepted() {
    JsonObject params = new JsonObject();
    params.add("crop", crop(2, 3, 8, 6));

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class, CommandFixtures.handled(this.handler, params));
  }

  @Test
  @DisplayName("cropTo screen is accepted alone and refused together with a crop")
  void cropToScreenExcludesCrop() {
    JsonObject both = params("cropTo", "screen");
    both.add("crop", crop(2, 3, 8, 6));

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        CommandFixtures.handled(this.handler, params("cropTo", "screen")));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(both));
  }

  @Test
  @DisplayName("A crop with a missing, non-numeric or empty side is refused")
  void incompleteOrEmptyCropIsRefused() {
    JsonObject missingHeight = crop(2, 3, 8, 6);
    missingHeight.remove("height");

    JsonObject textualWidth = crop(2, 3, 8, 6);
    textualWidth.addProperty("width", "8");

    JsonObject cropWithoutParams = new JsonObject();
    cropWithoutParams.add("crop", missingHeight);

    JsonObject textualParams = new JsonObject();
    textualParams.add("crop", textualWidth);

    JsonObject emptyParams = new JsonObject();
    emptyParams.add("crop", crop(2, 3, 0, 6));

    JsonObject negativeParams = new JsonObject();
    negativeParams.add("crop", crop(-1, 3, 8, 6));

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(cropWithoutParams));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(textualParams));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(emptyParams));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(negativeParams));
  }

  @Test
  @DisplayName("A frameId together with space, maxWidth, crop or transfer retain is refused")
  void frameIdWithCaptureParametersIsRefused() {
    JsonObject withSpace = params("frameId", "1");
    withSpace.addProperty("space", "window");
    JsonObject withMaxWidth = params("frameId", "1");
    withMaxWidth.addProperty("maxWidth", 16);
    JsonObject withCrop = params("frameId", "1");
    withCrop.add("crop", crop(0, 0, 8, 6));
    JsonObject retainedAgain = params("frameId", "1");
    retainedAgain.addProperty("transfer", "retain");

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(withSpace));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(withMaxWidth));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(withCrop));
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(retainedAgain));
  }

  @Test
  @DisplayName("A frameId that is not retained is refused")
  void unknownFrameIdIsRefused() {
    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, this.errorCodeOf(params("frameId", "1")));
  }
}
