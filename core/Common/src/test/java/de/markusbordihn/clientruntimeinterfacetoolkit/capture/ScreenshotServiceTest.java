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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.AwaitedRatio;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.AwaitedRatio.RatioBound;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Deque;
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
  private static final ToolkitConfig UNTHROTTLED =
      ToolkitConfig.DEFAULT.with(ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND, "1000");
  private static final ScreenshotRequest WINDOW_RETAIN =
      ScreenshotRequest.DEFAULT
          .withSpace(CoordinateSpace.WINDOW)
          .withTransfer(ImageTransfer.RETAIN);
  private static final CapturedFrame WINDOW_FRAME =
      CaptureFixtures.frame(WINDOW, ScreenSnapshot.CLOSED);
  private static final CropRegion CHANGED_BLOCK = new CropRegion(40, 20, 20, 10);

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
  private final Deque<CapturedFrame> queuedFrames = new ArrayDeque<>();
  private ScreenshotService screenshotService = this.serviceOf(ToolkitConfig.DEFAULT, WINDOW);
  private int capturedFrames;

  private static CapturedFrame withChangedBlock(CapturedFrame frame) {
    int[] pixels = frame.argb().clone();
    for (int y = CHANGED_BLOCK.y(); y < CHANGED_BLOCK.y() + CHANGED_BLOCK.height(); y++) {
      for (int x = CHANGED_BLOCK.x(); x < CHANGED_BLOCK.x() + CHANGED_BLOCK.width(); x++) {
        pixels[y * frame.width() + x] = 0xFFFFFFFF;
      }
    }

    return frame.withPixels(frame.width(), frame.height(), pixels);
  }

  private static JsonObject imageOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Ok.class, result)
        .result()
        .getAsJsonObject()
        .getAsJsonObject("image");
  }

  private static JsonObject comparisonOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Ok.class, result)
        .result()
        .getAsJsonObject()
        .getAsJsonObject("comparison");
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

  private void useQueuedFrames(CapturedFrame... frames) {
    this.queuedFrames.addAll(List.of(frames));
    this.screenshotService.stop();
    this.screenshotService =
        new ScreenshotService(
            UNTHROTTLED,
            this.clientTaskExecutor,
            this.runtimeStateService,
            () -> {
              this.capturedFrames++;
              return this.queuedFrames.size() > 1
                  ? this.queuedFrames.poll()
                  : this.queuedFrames.peek();
            },
            this.captureFileSink);
  }

  private String retainedFrameId(ScreenshotRequest request) throws Exception {
    return imageOf(this.awaitResult(request)).get("frameId").getAsString();
  }

  private CommandResult awaitComparison(CompareRequest request) throws Exception {
    CommandResult.Deferred deferred =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class, this.screenshotService.compare(request));
    long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(RESULT_TIMEOUT_SECONDS);
    while (!deferred.future().isDone() && System.nanoTime() < deadlineNanos) {
      this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);
      Thread.onSpinWait();
    }

    return deferred.future().get(RESULT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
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
  @DisplayName("Requests within a second of the rate limit queue, later ones are refused")
  void requestsBeyondTheRateLimitQueueThenAreRefused() {
    this.useConfig(ToolkitConfig.DEFAULT.with(ConfigKey.SCREENSHOT_RATE_LIMIT_PER_SECOND, "2"));

    List<CommandResult> results = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      results.add(
          this.screenshotService.request(CommandFixtures.context(), ScreenshotRequest.DEFAULT));
    }

    for (int i = 0; i < 4; i++) {
      Assertions.assertInstanceOf(CommandResult.Deferred.class, results.get(i), "Request " + i);
    }
    Assertions.assertEquals(ApiErrorCode.RATE_LIMITED, errorCodeOf(results.get(4)));

    this.clientTaskExecutor.drain(ThreadAffinity.RENDER_FRAME);
  }

  @Test
  @DisplayName("A retained screenshot keeps the frame and answers without image bytes")
  void retainedScreenshotAnswersWithoutImageBytes() throws Exception {
    JsonObject image =
        imageOf(this.awaitResult(ScreenshotRequest.DEFAULT.withTransfer(ImageTransfer.RETAIN)));

    Assertions.assertEquals("retain", image.get("transfer").getAsString());
    Assertions.assertEquals("png", image.get("format").getAsString());
    Assertions.assertEquals(WINDOW.guiWidth(), image.get("width").getAsInt());
    Assertions.assertTrue(image.has("frameId"));
    Assertions.assertFalse(image.has("byteCount"));
    Assertions.assertFalse(image.has("base64"));
  }

  @Test
  @DisplayName("A frameId encodes the retained frame without capturing a new one")
  void frameIdEncodesTheRetainedFrame() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME);
    String frameId = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject image =
        imageOf(
            this.awaitResult(
                ScreenshotRequest.DEFAULT.withFrameId(frameId).withTransfer(ImageTransfer.BASE64)));

    Assertions.assertEquals(1, this.capturedFrames);
    Assertions.assertEquals("window", image.get("space").getAsString());
    Assertions.assertEquals(WINDOW.width(), image.get("width").getAsInt());
    Assertions.assertEquals(
        image.get("byteCount").getAsInt(),
        Base64.getDecoder().decode(image.get("base64").getAsString()).length);
  }

  @Test
  @DisplayName("Only the newest retained frames are kept")
  void onlyTheNewestRetainedFramesAreKept() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME);
    String evicted = this.retainedFrameId(WINDOW_RETAIN);
    for (int i = 0; i < RetainedFrameStore.MAXIMUM_FRAMES; i++) {
      this.retainedFrameId(WINDOW_RETAIN);
    }

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.screenshotService.request(
                CommandFixtures.context(),
                ScreenshotRequest.DEFAULT
                    .withFrameId(evicted)
                    .withTransfer(ImageTransfer.BASE64))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.screenshotService.compare(CompareRequest.of(evicted))));
  }

  @Test
  @DisplayName("An unchanged frame compares without changed pixels or bounds")
  void unchangedFrameComparesWithoutChanges() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME);
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject comparison = comparisonOf(this.awaitComparison(CompareRequest.of(baseline)));

    Assertions.assertEquals(0, comparison.get("changedPixels").getAsInt());
    Assertions.assertEquals(
        WINDOW.width() * WINDOW.height(), comparison.get("totalPixels").getAsInt());
    Assertions.assertTrue(comparison.get("changedBounds").isJsonNull());
    Assertions.assertFalse(comparison.has("frameId"));
    Assertions.assertFalse(comparison.has("capturedFrames"));
  }

  @Test
  @DisplayName("Changed bounds are reported in the space of the cropped baseline")
  void changedBoundsAreReportedInTheSpaceOfTheBaseline() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME, withChangedBlock(WINDOW_FRAME));
    String baseline = this.retainedFrameId(WINDOW_RETAIN.withCrop(new CropRegion(16, 8, 64, 36)));

    JsonObject comparison = comparisonOf(this.awaitComparison(CompareRequest.of(baseline)));
    JsonObject changedBounds = comparison.getAsJsonObject("changedBounds");

    Assertions.assertEquals(
        CHANGED_BLOCK.width() * CHANGED_BLOCK.height(), comparison.get("changedPixels").getAsInt());
    Assertions.assertEquals(64 * 36, comparison.get("totalPixels").getAsInt());
    Assertions.assertEquals(CHANGED_BLOCK.x(), changedBounds.get("x").getAsInt());
    Assertions.assertEquals(CHANGED_BLOCK.y(), changedBounds.get("y").getAsInt());
    Assertions.assertEquals(CHANGED_BLOCK.width(), changedBounds.get("width").getAsInt());
    Assertions.assertEquals(CHANGED_BLOCK.height(), changedBounds.get("height").getAsInt());
  }

  @Test
  @DisplayName("A region limits the comparison and one outside the baseline is refused")
  void regionLimitsTheComparison() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME, withChangedBlock(WINDOW_FRAME));
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject comparison =
        comparisonOf(
            this.awaitComparison(
                CompareRequest.of(baseline).withRegion(new CropRegion(0, 0, 16, 16))));

    Assertions.assertEquals(0, comparison.get("changedPixels").getAsInt());
    Assertions.assertEquals(256, comparison.get("totalPixels").getAsInt());
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(
            this.screenshotService.compare(
                CompareRequest.of(baseline)
                    .withRegion(new CropRegion(WINDOW.width() - 8, 0, 16, 16)))));
  }

  @Test
  @DisplayName("A new frame of a different size than the baseline is refused")
  void differentSizeThanTheBaselineIsRefused() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME, CaptureFixtures.frame(WIDE_WINDOW, ScreenSnapshot.CLOSED));
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        errorCodeOf(this.awaitComparison(CompareRequest.of(baseline))));
  }

  @Test
  @DisplayName("A retained comparison frame serves as a later baseline")
  void retainedComparisonFrameServesAsBaseline() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME, withChangedBlock(WINDOW_FRAME));
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject changed =
        comparisonOf(this.awaitComparison(CompareRequest.of(baseline).withRetain(true)));
    JsonObject unchanged =
        comparisonOf(this.awaitComparison(CompareRequest.of(changed.get("frameId").getAsString())));

    Assertions.assertTrue(changed.get("changedPixels").getAsInt() > 0);
    Assertions.assertEquals(0, unchanged.get("changedPixels").getAsInt());
  }

  @Test
  @DisplayName("awaitStable compares once the frame held still for the requested frames")
  void awaitStableComparesOnceTheFrameHeldStill() throws Exception {
    CapturedFrame changed = withChangedBlock(WINDOW_FRAME);
    this.useQueuedFrames(WINDOW_FRAME, WINDOW_FRAME, changed, changed, changed);
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject comparison =
        comparisonOf(
            this.awaitComparison(
                CompareRequest.of(baseline)
                    .withStableFrames(3, CompareRequest.DEFAULT_STABLE_TIMEOUT_MILLIS)));

    Assertions.assertEquals(4, comparison.get("capturedFrames").getAsInt());
    Assertions.assertEquals(
        CHANGED_BLOCK.width() * CHANGED_BLOCK.height(), comparison.get("changedPixels").getAsInt());
  }

  @Test
  @DisplayName("awaitStable times out while the frame keeps changing")
  void awaitStableTimesOutWhileTheFrameKeepsChanging() throws Exception {
    CapturedFrame changed = withChangedBlock(WINDOW_FRAME);
    this.useQueuedFrames(WINDOW_FRAME);
    String baseline = this.retainedFrameId(WINDOW_RETAIN);
    for (int i = 0; i < 10_000; i++) {
      this.queuedFrames.addFirst(i % 2 == 0 ? changed : WINDOW_FRAME);
    }

    Assertions.assertEquals(
        ApiErrorCode.TIMEOUT,
        errorCodeOf(this.awaitComparison(CompareRequest.of(baseline).withStableFrames(2, 50))));
  }

  @Test
  @DisplayName("awaitRatio captures until the changed ratio passes its bound")
  void awaitRatioCapturesUntilTheBoundIsReached() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME, WINDOW_FRAME, WINDOW_FRAME, withChangedBlock(WINDOW_FRAME));
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject comparison =
        comparisonOf(
            this.awaitComparison(
                CompareRequest.of(baseline)
                    .withAwaitedRatio(
                        new AwaitedRatio(
                            RatioBound.ABOVE, 0.0, CompareRequest.DEFAULT_STABLE_TIMEOUT_MILLIS))));

    Assertions.assertEquals(3, comparison.get("capturedFrames").getAsInt());
    Assertions.assertTrue(comparison.get("ratioReached").getAsBoolean());
  }

  @Test
  @DisplayName("awaitRatio answers the last comparison once its timeout passed")
  void awaitRatioAnswersTheLastComparisonAfterItsTimeout() throws Exception {
    this.useQueuedFrames(WINDOW_FRAME);
    String baseline = this.retainedFrameId(WINDOW_RETAIN);

    JsonObject comparison =
        comparisonOf(
            this.awaitComparison(
                CompareRequest.of(baseline)
                    .withAwaitedRatio(new AwaitedRatio(RatioBound.ABOVE, 0.0, 50))));

    Assertions.assertFalse(comparison.get("ratioReached").getAsBoolean());
    Assertions.assertEquals(0, comparison.get("changedPixels").getAsInt());
  }
}
