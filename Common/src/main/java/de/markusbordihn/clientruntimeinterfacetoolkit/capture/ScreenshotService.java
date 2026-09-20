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
import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ScreenshotRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureImageField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.io.IOException;
import java.util.Base64;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ScreenshotService {

  public static final String TASK_NAME = ScreenshotCommandHandler.COMMAND;
  public static final String EVIDENCE_TASK_NAME = "capture.evidence";
  public static final int BASE64_IMAGE_BUDGET_BYTES = ToolkitConfig.MAX_TEXT_FRAME_BYTES / 4 * 3;
  public static final int AUTO_MINIMUM_WIDTH = 320;
  public static final int EVIDENCE_MAXIMUM_WIDTH = 1280;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long WORKER_SHUTDOWN_TIMEOUT_MILLIS = 2000L;

  private final ClientTaskExecutor clientTaskExecutor;
  private final RuntimeStateService runtimeStateService;
  private final RequestRateLimiter rateLimiter;
  private final FrameSource frameSource;
  private final CaptureFileSink captureFileSink;
  private final long maxWindowPixels;
  private final int maxBinaryFrameBytes;
  private final ExecutorService imageWorker =
      Executors.newSingleThreadExecutor(ScreenshotService::imageWorkerThread);
  private final AtomicLong frameSequence = new AtomicLong();

  public ScreenshotService(
      ToolkitConfig config,
      ClientTaskExecutor clientTaskExecutor,
      RuntimeStateService runtimeStateService,
      FrameSource frameSource,
      CaptureFileSink captureFileSink) {
    this.clientTaskExecutor = Objects.requireNonNull(clientTaskExecutor, "clientTaskExecutor");
    this.runtimeStateService = Objects.requireNonNull(runtimeStateService, "runtimeStateService");
    this.frameSource = frameSource;
    this.captureFileSink = captureFileSink;
    this.rateLimiter =
        new RequestRateLimiter(
            config.screenshotRateLimitPerSecond(), config.screenshotRateLimitPerSecond());
    this.maxWindowPixels = config.screenshotMaxWindowPixels();
    this.maxBinaryFrameBytes = config.maxBinaryFrameBytes();
  }

  private static Thread imageWorkerThread(Runnable body) {
    Thread worker = new Thread(body, Constants.MOD_ID + "-image-worker");
    worker.setDaemon(true);
    return worker;
  }

  private static ApiError failureOf(Throwable throwable) {
    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
    if (cause instanceof RejectedExecutionException) {
      return ApiError.queueFull("The render frame task queue is full.");
    }

    if (cause instanceof TimeoutException) {
      return ApiError.timeout("No render frame was produced before the deadline.");
    }

    log.error("Screenshot capture failed.", cause);
    return ApiError.internal();
  }

  private static int spaceWidth(ScreenshotRequest request, CapturedFrame frame) {
    if (request.space() != CoordinateSpace.GUI || frame.window().guiWidth() < 1) {
      return frame.width();
    }

    return frame.window().guiWidth();
  }

  private static int spaceHeight(ScreenshotRequest request, CapturedFrame frame) {
    if (request.space() != CoordinateSpace.GUI || frame.window().guiHeight() < 1) {
      return frame.height();
    }

    return frame.window().guiHeight();
  }

  private static CapturedFrame cropped(ScreenshotRequest request, CapturedFrame frame) {
    if (request.crop() == null) {
      return frame;
    }

    return FrameCropper.crop(
        frame, request.crop(), spaceWidth(request, frame), spaceHeight(request, frame));
  }

  private static int unscaledWidth(ScreenshotRequest request, CapturedFrame frame) {
    if (request.crop() != null) {
      return request.crop().width();
    }

    return spaceWidth(request, frame);
  }

  private static int unscaledHeight(ScreenshotRequest request, CapturedFrame frame) {
    if (request.crop() != null) {
      return request.crop().height();
    }

    return spaceHeight(request, frame);
  }

  private static CapturedFrame requestedSize(ScreenshotRequest request, CapturedFrame frame) {
    int unscaledWidth = unscaledWidth(request, frame);
    int unscaledHeight = unscaledHeight(request, frame);
    int targetWidth =
        request.maxWidth() == null ? unscaledWidth : Math.min(request.maxWidth(), unscaledWidth);

    return FrameScaler.scale(
        frame,
        targetWidth,
        targetWidth == unscaledWidth
            ? unscaledHeight
            : FrameScaler.heightForWidth(unscaledWidth, unscaledHeight, targetWidth));
  }

  private static byte[] encodeEvidenceImage(CapturedFrame frame) {
    int unscaledWidth = frame.window().guiWidth() < 1 ? frame.width() : frame.window().guiWidth();
    int unscaledHeight =
        frame.window().guiHeight() < 1 ? frame.height() : frame.window().guiHeight();
    int targetWidth = Math.min(EVIDENCE_MAXIMUM_WIDTH, unscaledWidth);
    CapturedFrame scaled =
        FrameScaler.scale(
            frame,
            targetWidth,
            targetWidth == unscaledWidth
                ? unscaledHeight
                : FrameScaler.heightForWidth(unscaledWidth, unscaledHeight, targetWidth));

    try {
      return ImageEncoder.encode(scaled, ImageFormat.PNG, 0).imageBytes();
    } catch (IOException e) {
      throw new CompletionException(e);
    }
  }

  private static CapturedFrame halved(CapturedFrame frame) {
    return FrameScaler.scale(
        frame,
        frame.width() / 2,
        FrameScaler.heightForWidth(frame.width(), frame.height(), frame.width() / 2));
  }

  private static CommandResult completeBase64(JsonObject result, byte[] imageBytes) {
    String encoded = Base64.getEncoder().encodeToString(imageBytes);
    if (encoded.length() > ToolkitConfig.MAX_TEXT_FRAME_BYTES) {
      return CommandResult.failed(
          ApiError.payloadTooLarge(
              "The base64 image is "
                  + encoded.length()
                  + " bytes and exceeds the text frame limit of "
                  + ToolkitConfig.MAX_TEXT_FRAME_BYTES
                  + " bytes, retry with transfer=binary or a smaller maxWidth."));
    }

    result
        .getAsJsonObject(CaptureResponses.IMAGE)
        .addProperty(CaptureImageField.BASE64.wireName(), encoded);
    return CommandResult.ok(result);
  }

  public CommandResult request(CommandContext context, ScreenshotRequest request) {
    if (this.frameSource == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("capture.screenshot, no frame source is installed"));
    }

    if (!request.format().available()) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("image format " + request.format().wireName()));
    }

    if (request.transfer() == ImageTransfer.FILE && this.captureFileSink == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("capture.screenshot transfer=file, evidence is disabled"));
    }

    CommandResult refusal = this.refuseOversizedWindowCapture(request);
    if (refusal != null) {
      return refusal;
    }

    if (!this.rateLimiter.tryAcquire()) {
      return CommandResult.failed(ApiError.rateLimited());
    }

    CompletableFuture<CommandResult> result =
        this.clientTaskExecutor
            .submit(ThreadAffinity.RENDER_FRAME, TASK_NAME, this.frameSource::captureFrame)
            .thenApplyAsync(frame -> this.encode(context, request, frame), this.imageWorker)
            .exceptionally(throwable -> CommandResult.failed(failureOf(throwable)));

    return CommandResult.deferred(result);
  }

  public boolean hasFrameSource() {
    return this.frameSource != null;
  }

  public CompletableFuture<byte[]> captureEvidenceImage() {
    if (this.frameSource == null) {
      return CompletableFuture.failedFuture(
          new IllegalStateException("No frame source is installed."));
    }

    return this.clientTaskExecutor
        .submit(ThreadAffinity.RENDER_FRAME, EVIDENCE_TASK_NAME, this.frameSource::captureFrame)
        .thenApplyAsync(ScreenshotService::encodeEvidenceImage, this.imageWorker);
  }

  public void stop() {
    this.imageWorker.shutdownNow();
    try {
      this.imageWorker.awaitTermination(WORKER_SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private CommandResult refuseOversizedWindowCapture(ScreenshotRequest request) {
    if (request.space() != CoordinateSpace.WINDOW) {
      return null;
    }

    WindowSnapshot window = this.runtimeStateService.latest().window();
    if (window.pixelCount() <= this.maxWindowPixels) {
      return null;
    }

    return CommandResult.failed(
        ApiError.invalidParams(
            "A "
                + window.width()
                + "x"
                + window.height()
                + " window capture exceeds the limit of "
                + this.maxWindowPixels
                + " pixels, request space=gui or a smaller maxWidth."));
  }

  private CommandResult encode(
      CommandContext context, ScreenshotRequest request, CapturedFrame frame) {
    long startedAtNanos = System.nanoTime();
    int budgetBytes = this.transportBudgetBytes(request);

    CapturedFrame source;
    try {
      source = cropped(request, frame);
    } catch (IllegalArgumentException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    CapturedFrame scaled = requestedSize(request, source);

    EncodedImage encoded;
    try {
      encoded = ImageEncoder.encode(scaled, request.format(), budgetBytes);
      while (request.format() == ImageFormat.AUTO
          && encoded.imageBytes().length > budgetBytes
          && scaled.width() / 2 >= AUTO_MINIMUM_WIDTH) {
        scaled = halved(scaled);
        encoded = ImageEncoder.encode(scaled, request.format(), budgetBytes);
      }
    } catch (Exception e) {
      log.error("Unable to encode the captured frame as {}.", request.format().wireName(), e);
      return CommandResult.failed(ApiError.internal());
    }

    byte[] imageBytes = encoded.imageBytes();
    log.debug(
        "Encoded a {}x{} {} screenshot into {} bytes in {} ns.",
        scaled.width(),
        scaled.height(),
        encoded.resolvedFormat().wireName(),
        imageBytes.length,
        System.nanoTime() - startedAtNanos);

    JsonObject result =
        CaptureResponses.screenshot(
            this.runtimeStateService.latest(),
            scaled,
            source.width(),
            request.space(),
            encoded.resolvedFormat(),
            request.transfer(),
            imageBytes.length);

    if (request.transfer() == ImageTransfer.BASE64) {
      return completeBase64(result, imageBytes);
    }

    if (request.transfer() == ImageTransfer.FILE) {
      return this.completeFile(result, encoded);
    }

    return this.completeBinary(context, result, encoded);
  }

  private int transportBudgetBytes(ScreenshotRequest request) {
    if (request.transfer() == ImageTransfer.BASE64) {
      return BASE64_IMAGE_BUDGET_BYTES;
    }

    if (request.transfer() == ImageTransfer.FILE) {
      return Integer.MAX_VALUE;
    }

    return this.maxBinaryFrameBytes;
  }

  private CommandResult completeFile(JsonObject result, EncodedImage encoded) {
    CaptureFile file;
    try {
      file = this.captureFileSink.write(encoded.resolvedFormat().wireName(), encoded.imageBytes());
    } catch (IOException e) {
      log.error("Unable to store the captured frame.", e);
      return CommandResult.failed(ApiError.internal());
    }

    JsonObject image = result.getAsJsonObject(CaptureResponses.IMAGE);
    image.addProperty(CaptureImageField.PATH.wireName(), file.gameDirectoryPath());
    image.addProperty(CaptureImageField.URL.wireName(), file.url());
    return CommandResult.ok(result);
  }

  private CommandResult completeBinary(
      CommandContext context, JsonObject result, EncodedImage encoded) {
    byte[] imageBytes = encoded.imageBytes();
    if (imageBytes.length > this.maxBinaryFrameBytes) {
      return CommandResult.failed(
          ApiError.payloadTooLarge(
              "The encoded image is "
                  + imageBytes.length
                  + " bytes and exceeds the binary frame limit of "
                  + this.maxBinaryFrameBytes
                  + " bytes, retry with a smaller maxWidth."));
    }

    String frameId = Long.toString(this.frameSequence.incrementAndGet());
    result
        .getAsJsonObject(CaptureResponses.IMAGE)
        .addProperty(CaptureImageField.FRAME_ID.wireName(), frameId);
    return CommandResult.okWithBinaryFrame(
        result,
        BinaryFrameWriter.frame(
            frameId, context.requestId(), encoded.resolvedFormat(), imageBytes));
  }
}
