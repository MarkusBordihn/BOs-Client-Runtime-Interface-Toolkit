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
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ScreenshotRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenshotServiceTest {

  private static final WindowSnapshot WINDOW =
      new WindowSnapshot(128, 72, 2, 64, 36, true, false, false);
  private static final WindowSnapshot WIDE_WINDOW =
      new WindowSnapshot(1280, 720, 1, 1280, 720, true, false, false);
  private static final long RESULT_TIMEOUT_SECONDS = 10L;

  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final List<byte[]> storedFiles = new ArrayList<>();
  private final CaptureFileSink captureFileSink =
      (extension, image) -> {
        this.storedFiles.add(image);
        return new CaptureFile(
            "config/client_runtime_interface_toolkit/evidence/captures/capture." + extension,
            "/api/v1/evidence/captures/capture." + extension);
      };
  private ScreenshotService screenshotService = this.serviceOf(ToolkitConfig.DEFAULT, WINDOW);

  private static ApiErrorCode errorCodeOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private static JsonObject binaryFrameHeaderOf(CommandResult.OkWithBinaryFrame result) {
    byte[] binaryFrame = result.binaryFrame();
    int headerLength =
        (binaryFrame[BinaryFrameWriter.HEADER_PREFIX_BYTES - 2] & 0xFF) << 8
            | binaryFrame[BinaryFrameWriter.HEADER_PREFIX_BYTES - 1] & 0xFF;

    return JsonParser.parseString(
            new String(
                binaryFrame,
                BinaryFrameWriter.HEADER_PREFIX_BYTES,
                headerLength,
                StandardCharsets.UTF_8))
        .getAsJsonObject();
  }

  private ScreenshotService serviceOf(ToolkitConfig config, WindowSnapshot window) {
    return new ScreenshotService(
        config,
        this.clientTaskExecutor,
        this.runtimeStateService,
        () -> CaptureFixtures.frame(window, ScreenSnapshot.CLOSED),
        this.captureFileSink);
  }

  private void useConfig(ToolkitConfig config) {
    this.useCapture(config, WINDOW);
  }

  private void useCapture(ToolkitConfig config, WindowSnapshot window) {
    this.screenshotService.stop();
    this.screenshotService = this.serviceOf(config, window);
  }

  private void publishWindow() {
    this.runtimeStateService.publish(
        RuntimeSnapshot.captured(
            ConnectionMode.SINGLEPLAYER,
            12L,
            null,
            null,
            ScreenSnapshot.CLOSED,
            WINDOW,
            CursorSnapshot.ORIGIN));
  }

  private CommandResult awaitResult(ScreenshotRequest request) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            this.screenshotService.request(CommandFixtures.context(), request));

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);

    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  @AfterEach
  void stopService() {
    this.screenshotService.stop();
  }

  @Test
  @DisplayName("A binary screenshot answers with the metadata and one binary frame")
  void binaryScreenshotAnswersWithMetadataAndFrame() throws Exception {
    CommandResult.OkWithBinaryFrame result =
        Assertions.assertInstanceOf(
            CommandResult.OkWithBinaryFrame.class, this.awaitResult(ScreenshotRequest.DEFAULT));
    JsonObject image = result.result().getAsJsonObject().getAsJsonObject("image");

    Assertions.assertEquals("png", image.get("format").getAsString());
    Assertions.assertEquals("binary", image.get("transfer").getAsString());
    Assertions.assertEquals(WINDOW.guiWidth(), image.get("width").getAsInt());
    Assertions.assertEquals(WINDOW.guiHeight(), image.get("height").getAsInt());
    Assertions.assertEquals(0.5d, image.get("scale").getAsDouble());
    Assertions.assertEquals("1", image.get("frameId").getAsString());
    Assertions.assertArrayEquals(
        BinaryFrameWriter.MAGIC,
        Arrays.copyOf(result.binaryFrame(), BinaryFrameWriter.MAGIC.length));
  }

  @Test
  @DisplayName("A base64 screenshot carries the image inside the text result")
  void base64ScreenshotCarriesTheImageInTheResult() throws Exception {
    CommandResult.Ok result =
        Assertions.assertInstanceOf(
            CommandResult.Ok.class,
            this.awaitResult(ScreenshotRequest.DEFAULT.withTransfer(ImageTransfer.BASE64)));
    JsonObject image = result.result().getAsJsonObject().getAsJsonObject("image");

    Assertions.assertEquals("base64", image.get("transfer").getAsString());
    Assertions.assertFalse(image.has("frameId"));
    Assertions.assertEquals(
        image.get("byteCount").getAsInt(),
        Base64.getDecoder().decode(image.get("base64").getAsString()).length);
  }

  @Test
  @DisplayName("A file screenshot stores the image and answers with its path and url")
  void fileScreenshotStoresTheImageAndAnswersWithPathAndUrl() throws Exception {
    CommandResult.Ok result =
        Assertions.assertInstanceOf(
            CommandResult.Ok.class,
            this.awaitResult(ScreenshotRequest.DEFAULT.withTransfer(ImageTransfer.FILE)));
    JsonObject image = result.result().getAsJsonObject().getAsJsonObject("image");

    Assertions.assertEquals("file", image.get("transfer").getAsString());
    Assertions.assertFalse(image.has("frameId"));
    Assertions.assertTrue(image.get("path").getAsString().endsWith("captures/capture.png"));
    Assertions.assertEquals(
        "/api/v1/evidence/captures/capture.png", image.get("url").getAsString());
    Assertions.assertEquals(1, this.storedFiles.size());
    Assertions.assertEquals(image.get("byteCount").getAsInt(), this.storedFiles.get(0).length);
  }

  @Test
  @DisplayName("A file screenshot is never downscaled by the transport budget")
  void fileScreenshotIsNeverDownscaledByTheTransportBudget() throws Exception {
    this.useCapture(
        ToolkitConfig.DEFAULT.with(ConfigKey.MAX_BINARY_FRAME_BYTES, "16"), WIDE_WINDOW);

    CommandResult result =
        this.awaitResult(
            ScreenshotRequest.DEFAULT
                .withTransfer(ImageTransfer.FILE)
                .withFormat(ImageFormat.AUTO));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.Ok.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertEquals("png", image.get("format").getAsString());
    Assertions.assertEquals(WIDE_WINDOW.guiWidth(), image.get("width").getAsInt());
  }

  @Test
  @DisplayName("Without a capture file sink a file screenshot is unavailable")
  void withoutACaptureFileSinkAFileScreenshotIsUnavailable() {
    ScreenshotService withoutSink =
        new ScreenshotService(
            ToolkitConfig.DEFAULT,
            this.clientTaskExecutor,
            this.runtimeStateService,
            () -> CaptureFixtures.frame(WINDOW, ScreenSnapshot.CLOSED),
            null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(
            withoutSink.request(
                CommandFixtures.context(),
                ScreenshotRequest.DEFAULT.withTransfer(ImageTransfer.FILE))));

    withoutSink.stop();
  }

  @Test
  @DisplayName("A crop answers with the requested region and rescales from it")
  void cropAnswersWithTheRequestedRegion() throws Exception {
    CommandResult result =
        this.awaitResult(ScreenshotRequest.DEFAULT.withCrop(new CropRegion(8, 4, 32, 18)));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.OkWithBinaryFrame.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertEquals(32, image.get("width").getAsInt());
    Assertions.assertEquals(18, image.get("height").getAsInt());
    Assertions.assertEquals(0.5d, image.get("scale").getAsDouble());
  }

  @Test
  @DisplayName("A crop that leaves the frame is refused")
  void cropThatLeavesTheFrameIsRefused() throws Exception {
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.awaitResult(
                ScreenshotRequest.DEFAULT.withCrop(new CropRegion(8, 4, WINDOW.guiWidth(), 18)))));
  }

  @Test
  @DisplayName("A window capture returns the unscaled framebuffer size")
  void windowCaptureReturnsTheFramebufferSize() throws Exception {
    this.publishWindow();

    CommandResult result =
        this.awaitResult(ScreenshotRequest.DEFAULT.withSpace(CoordinateSpace.WINDOW));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.OkWithBinaryFrame.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertEquals(WINDOW.width(), image.get("width").getAsInt());
    Assertions.assertEquals(WINDOW.height(), image.get("height").getAsInt());
    Assertions.assertEquals(1.0d, image.get("scale").getAsDouble());
  }

  @Test
  @DisplayName("A maxWidth below the frame width downscales and keeps the aspect ratio")
  void maxWidthDownscalesAndKeepsTheAspectRatio() throws Exception {
    CommandResult result = this.awaitResult(ScreenshotRequest.DEFAULT.withMaxWidth(32));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.OkWithBinaryFrame.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertEquals(32, image.get("width").getAsInt());
    Assertions.assertEquals(18, image.get("height").getAsInt());
  }

  @Test
  @DisplayName("A maxWidth above the frame width never upscales")
  void maxWidthAboveTheFrameWidthNeverUpscales() throws Exception {
    CommandResult result = this.awaitResult(ScreenshotRequest.DEFAULT.withMaxWidth(4096));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.OkWithBinaryFrame.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertEquals(WINDOW.guiWidth(), image.get("width").getAsInt());
  }

  @Test
  @DisplayName("Without a frame source the capture capability is unavailable")
  void withoutAFrameSourceTheCapabilityIsUnavailable() {
    ScreenshotService withoutFrameSource =
        new ScreenshotService(
            ToolkitConfig.DEFAULT,
            this.clientTaskExecutor,
            this.runtimeStateService,
            null,
            this.captureFileSink);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(
            withoutFrameSource.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT)));

    withoutFrameSource.stop();
  }

  @Test
  @DisplayName("A format without an encoder is refused before a frame is captured")
  void formatWithoutAnEncoderIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(
            this.screenshotService.request(
                CommandFixtures.context(),
                ScreenshotRequest.DEFAULT.withFormat(ImageFormat.WEBP))));
  }

  @Test
  @DisplayName("An auto request answers with the format the encoder settled on")
  void autoRequestAnswersWithTheResolvedFormat() throws Exception {
    CommandResult.OkWithBinaryFrame result =
        Assertions.assertInstanceOf(
            CommandResult.OkWithBinaryFrame.class,
            this.awaitResult(ScreenshotRequest.DEFAULT.withFormat(ImageFormat.AUTO)));
    String format =
        result.result().getAsJsonObject().getAsJsonObject("image").get("format").getAsString();

    Assertions.assertNotEquals(ImageFormat.AUTO.wireName(), format);
    Assertions.assertTrue(
        List.of(ImageFormat.PNG.wireName(), ImageFormat.JPEG.wireName()).contains(format), format);
    Assertions.assertEquals(format, binaryFrameHeaderOf(result).get("format").getAsString());
  }

  @Test
  @DisplayName("An auto capture that outgrows the transport is downscaled until it fits")
  void autoCaptureIsDownscaledUntilItFits() throws Exception {
    this.useCapture(
        ToolkitConfig.DEFAULT.with(ConfigKey.MAX_BINARY_FRAME_BYTES, "20000"), WIDE_WINDOW);

    CommandResult result = this.awaitResult(ScreenshotRequest.DEFAULT.withFormat(ImageFormat.AUTO));
    JsonObject image =
        Assertions.assertInstanceOf(CommandResult.OkWithBinaryFrame.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonObject("image");

    Assertions.assertTrue(
        image.get("width").getAsInt() < WIDE_WINDOW.width(), image.get("width").getAsString());
    Assertions.assertTrue(
        image.get("width").getAsInt() >= ScreenshotService.AUTO_MINIMUM_WIDTH,
        image.get("width").getAsString());
    Assertions.assertTrue(image.get("byteCount").getAsInt() <= 20000, image.toString());
    Assertions.assertEquals(
        (double) image.get("width").getAsInt() / WIDE_WINDOW.width(),
        image.get("scale").getAsDouble());
  }

  @Test
  @DisplayName("An explicit format is never downscaled behind the caller's back")
  void explicitFormatIsNeverDownscaled() throws Exception {
    this.useCapture(
        ToolkitConfig.DEFAULT.with(ConfigKey.MAX_BINARY_FRAME_BYTES, "20000"), WIDE_WINDOW);

    Assertions.assertEquals(
        ApiErrorCode.PAYLOAD_TOO_LARGE,
        errorCodeOf(this.awaitResult(ScreenshotRequest.DEFAULT.withFormat(ImageFormat.PNG))));
  }

  @Test
  @DisplayName("A window capture beyond the pixel limit is refused with a hint")
  void oversizedWindowCaptureIsRefused() {
    this.useConfig(ToolkitConfig.DEFAULT.with(ConfigKey.SCREENSHOT_MAX_WINDOW_PIXELS, "100"));
    this.publishWindow();

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.screenshotService.request(
                CommandFixtures.context(),
                ScreenshotRequest.DEFAULT.withSpace(CoordinateSpace.WINDOW))));
  }

  @Test
  @DisplayName("A GUI capture stays allowed while a window capture is too large")
  void guiCaptureStaysAllowedWhileWindowCaptureIsTooLarge() {
    this.useConfig(ToolkitConfig.DEFAULT.with(ConfigKey.SCREENSHOT_MAX_WINDOW_PIXELS, "100"));
    this.publishWindow();

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        this.screenshotService.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT));
  }

  @Test
  @DisplayName("An image beyond the binary frame limit is refused instead of being sent")
  void imageBeyondTheBinaryFrameLimitIsRefused() throws Exception {
    this.useConfig(ToolkitConfig.DEFAULT.with(ConfigKey.MAX_BINARY_FRAME_BYTES, "16"));

    Assertions.assertEquals(
        ApiErrorCode.PAYLOAD_TOO_LARGE, errorCodeOf(this.awaitResult(ScreenshotRequest.DEFAULT)));
  }

  @Test
  @DisplayName("Requests beyond the screenshot rate limit are refused")
  void requestsBeyondTheRateLimitAreRefused() {
    this.useConfig(ToolkitConfig.DEFAULT.with(ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND, "2"));

    List<CommandResult> results =
        List.of(
            this.screenshotService.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT),
            this.screenshotService.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT),
            this.screenshotService.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT));

    Assertions.assertInstanceOf(CommandResult.Deferred.class, results.get(0));
    Assertions.assertInstanceOf(CommandResult.Deferred.class, results.get(1));
    Assertions.assertEquals(ApiErrorCode.RATE_LIMITED, errorCodeOf(results.get(2)));

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);
  }
}
