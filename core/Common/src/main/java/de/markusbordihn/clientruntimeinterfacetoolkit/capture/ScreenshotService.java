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
import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.AwaitedRatio;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.FrameDifference;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ItemCaptureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.RetainedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ScreenshotRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskFailures;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.RequestRateLimiter;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.io.IOException;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ScreenshotService {

  public static final String TASK_NAME = ScreenshotCommandHandler.COMMAND;
  public static final String COMPARE_TASK_NAME = CompareCommandHandler.COMMAND;
  public static final String ITEM_TASK_NAME = ItemCaptureCommandHandler.COMMAND;
  public static final String EVIDENCE_TASK_NAME = "capture.evidence";
  public static final int BASE64_IMAGE_BUDGET_BYTES = ToolkitConfig.MAX_TEXT_FRAME_BYTES / 4 * 3;
  public static final int AUTO_MINIMUM_WIDTH = 320;
  public static final int EVIDENCE_MAXIMUM_WIDTH = 1280;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final long WORKER_SHUTDOWN_TIMEOUT_MILLIS = 2000L;
  private static final long MAX_QUEUE_WAIT_NANOS = TimeUnit.SECONDS.toNanos(1);
  private static final int IMAGE_WORKER_THREADS = 2;
  private static final AtomicInteger imageWorkerNumber = new AtomicInteger();

  private final ClientTaskExecutor clientTaskExecutor;
  private final RuntimeStateService runtimeStateService;
  private final RequestRateLimiter rateLimiter;
  private final FrameSource frameSource;
  private final CaptureFileSink captureFileSink;
  private final long maxWindowPixels;
  private final int maxBinaryFrameBytes;
  private final ExecutorService imageWorker =
      Executors.newFixedThreadPool(IMAGE_WORKER_THREADS, ScreenshotService::imageWorkerThread);
  private final AtomicLong frameSequence = new AtomicLong();
  private final RetainedFrameStore retainedFrames = new RetainedFrameStore();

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
    this.imageWorker.execute(ImageEncoder::loadWriters);
  }

  private static Thread imageWorkerThread(Runnable body) {
    Thread worker =
        new Thread(
            body, Constants.MOD_ID + "-image-worker-" + imageWorkerNumber.incrementAndGet());
    worker.setDaemon(true);
    return worker;
  }

  private static ApiError failureOf(Throwable throwable) {
    if (ClientTaskFailures.causeOf(throwable) instanceof RejectedExecutionException) {
      return ApiError.queueFull("The render frame task queue is full.");
    }

    return ClientTaskFailures.apiErrorOf(
        throwable,
        "No render frame was produced before the deadline.",
        "Screenshot capture failed.");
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

  private static ScreenshotRequest withScreenCrop(ScreenshotRequest request, CapturedFrame frame) {
    if (request.cropTarget() != CropTarget.SCREEN) {
      return request;
    }

    CropRegion screenPanel = screenPanelIn(request.space(), frame);
    if (screenPanel == null) {
      return request;
    }

    return request.withCropTarget(null).withCrop(screenPanel);
  }

  private static CropRegion screenPanelIn(CoordinateSpace space, CapturedFrame frame) {
    CropRegion guiScreenPanel = frame.guiScreenPanel();
    if (guiScreenPanel == null || space == CoordinateSpace.GUI) {
      return guiScreenPanel;
    }

    int guiScale = frame.window().guiScale();
    if (guiScale < 1) {
      return null;
    }

    return FrameRegionMapper.intersection(
        new CropRegion(
            guiScreenPanel.x() * guiScale,
            guiScreenPanel.y() * guiScale,
            guiScreenPanel.width() * guiScale,
            guiScreenPanel.height() * guiScale),
        new CropRegion(0, 0, frame.window().width(), frame.window().height()));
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

  private static CropRegion capturedRegion(ScreenshotRequest request, CapturedFrame frame) {
    if (request.crop() != null) {
      return request.crop();
    }

    return new CropRegion(0, 0, spaceWidth(request, frame), spaceHeight(request, frame));
  }

  private static String notRetained(String frameId) {
    return "Frame " + frameId + " is no longer retained, capture a new one with transfer=retain.";
  }

  private static CapturedFrame requestedSize(ScreenshotRequest request, CapturedFrame frame) {
    int unscaledWidth = unscaledWidth(request, frame);
    int unscaledHeight = unscaledHeight(request, frame);
    int targetWidth =
        request.maxWidth() == null ? unscaledWidth : Math.min(request.maxWidth(), unscaledWidth);

    return FrameScaler.scale(
        frame, targetWidth, FrameScaler.heightForWidth(unscaledWidth, unscaledHeight, targetWidth));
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
            FrameScaler.heightForWidth(unscaledWidth, unscaledHeight, targetWidth));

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

    if (request.frameId() != null) {
      return this.requestRetained(context, request);
    }

    CommandResult refusal = this.refuseOversizedWindowCapture(request);
    if (refusal != null) {
      return refusal;
    }

    return this.renderAndEncode(
        TASK_NAME,
        this.frameSource::captureFrame,
        frame -> this.encode(context, withScreenCrop(request, frame), frame));
  }

  public CommandResult requestItem(
      CommandContext context, ItemFrameSource itemFrameSource, ItemCaptureRequest request) {
    if (request.transfer() == ImageTransfer.FILE && this.captureFileSink == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("capture.item transfer=file, evidence is disabled"));
    }

    ScreenshotRequest encoding =
        ScreenshotRequest.DEFAULT
            .withSpace(CoordinateSpace.WINDOW)
            .withTransfer(request.transfer());

    return this.renderAndEncode(
        ITEM_TASK_NAME,
        () -> itemFrameSource.renderItem(request.item(), request.size()),
        frame -> this.encodeScaled(context, encoding, frame, frame.width()));
  }

  private CommandResult renderAndEncode(
      String taskName,
      Callable<CapturedFrame> render,
      Function<CapturedFrame, CommandResult> encode) {
    return this.throttled(
        () ->
            this.clientTaskExecutor
                .submit(ThreadAffinity.RENDER_FRAME, taskName, render)
                .thenApplyAsync(encode, this.imageWorker));
  }

  private CommandResult throttled(Supplier<CompletableFuture<CommandResult>> capture) {
    OptionalLong waitNanos = this.rateLimiter.reserveWithin(MAX_QUEUE_WAIT_NANOS);
    if (waitNanos.isEmpty()) {
      return CommandResult.failed(this.rateLimiter.exceeded());
    }

    CompletableFuture<CommandResult> result;
    if (waitNanos.getAsLong() == 0L) {
      result = capture.get();
    } else {
      result =
          CompletableFuture.supplyAsync(
                  capture,
                  CompletableFuture.delayedExecutor(waitNanos.getAsLong(), TimeUnit.NANOSECONDS))
              .thenCompose(Function.identity());
    }

    return CommandResult.deferred(
        result.exceptionally(throwable -> CommandResult.failed(failureOf(throwable))));
  }

  public CommandResult compare(CompareRequest request) {
    if (this.frameSource == null) {
      return CommandResult.failed(
          ApiError.capabilityUnavailable("capture.compare, no frame source is installed"));
    }

    RetainedFrame baseline = this.retainedFrames.get(request.baseline());
    if (baseline == null) {
      return CommandResult.failed(ApiError.invalidParams(notRetained(request.baseline())));
    }

    CropRegion spaceRegion = request.region();
    if (request.regionTarget() == CropTarget.SCREEN) {
      spaceRegion =
          FrameRegionMapper.intersection(
              screenPanelIn(baseline.request().space(), baseline.frame()),
              baseline.capturedRegion());
      if (spaceRegion == null) {
        return CommandResult.failed(
            ApiError.invalidParams(
                "The baseline shows no screen panel inside its captured region, regionTo screen"
                    + " has nothing to compare."));
      }
    }

    CropRegion pixelRegion;
    try {
      pixelRegion = FrameRegionMapper.toFramePixels(baseline, spaceRegion);
    } catch (InvalidParameterException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    return this.throttled(() -> new Comparison(baseline, request, pixelRegion).capture(null, 0, 0));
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
    this.retainedFrames.clear();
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

  private CommandResult requestRetained(CommandContext context, ScreenshotRequest request) {
    RetainedFrame retained = this.retainedFrames.get(request.frameId());
    if (retained == null) {
      return CommandResult.failed(ApiError.invalidParams(notRetained(request.frameId())));
    }

    ScreenshotRequest retainedRequest =
        request.withSpace(retained.request().space()).withCrop(retained.request().crop());
    return this.throttled(
        () ->
            CompletableFuture.supplyAsync(
                () ->
                    this.encodeScaled(
                        context, retainedRequest, retained.frame(), retained.sourceWidth()),
                this.imageWorker));
  }

  private RetainedFrame retain(
      ScreenshotRequest request, CapturedFrame scaled, CropRegion capturedRegion, int sourceWidth) {
    RetainedFrame retained =
        new RetainedFrame(
            Long.toString(this.frameSequence.incrementAndGet()),
            request,
            scaled,
            capturedRegion,
            sourceWidth);
    this.retainedFrames.put(retained);
    return retained;
  }

  private CommandResult encode(
      CommandContext context, ScreenshotRequest request, CapturedFrame frame) {
    CapturedFrame source;
    try {
      source = cropped(request, frame);
    } catch (InvalidParameterException e) {
      return CommandResult.failed(ApiError.invalidParams(e.getMessage()));
    }

    CapturedFrame scaled = requestedSize(request, source);
    if (request.transfer() == ImageTransfer.RETAIN) {
      RetainedFrame retained =
          this.retain(request, scaled, capturedRegion(request, frame), source.width());
      return CommandResult.ok(
          CaptureResponses.retained(this.runtimeStateService.latest(), retained));
    }

    return this.encodeScaled(context, request, scaled, source.width());
  }

  private CommandResult encodeScaled(
      CommandContext context, ScreenshotRequest request, CapturedFrame scaled, int sourceWidth) {
    long startedAtNanos = System.nanoTime();
    int budgetBytes = this.transportBudgetBytes(request);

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
            sourceWidth,
            request.space(),
            request.crop(),
            encoded.resolvedFormat(),
            request.transfer(),
            imageBytes.length);

    if (request.transfer() == ImageTransfer.BASE64) {
      return CaptureResponses.base64(result, imageBytes);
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

    return CaptureResponses.file(result, file);
  }

  private CommandResult completeBinary(
      CommandContext context, JsonObject result, EncodedImage encoded) {
    int byteCount = encoded.imageBytes().length;
    if (byteCount > this.maxBinaryFrameBytes) {
      return CaptureResponses.tooLargeForBinaryFrame(byteCount, this.maxBinaryFrameBytes);
    }

    return CaptureResponses.binaryFrame(
        result, Long.toString(this.frameSequence.incrementAndGet()), context.requestId(), encoded);
  }

  private final class Comparison {

    private final RetainedFrame baseline;
    private final CompareRequest request;
    private final CropRegion pixelRegion;
    private final long deadlineNanos;

    private Comparison(RetainedFrame baseline, CompareRequest request, CropRegion pixelRegion) {
      this.baseline = baseline;
      this.request = request;
      this.pixelRegion = pixelRegion;
      int timeoutMillis =
          request.awaitsRatio()
              ? request.awaitedRatio().timeoutMillis()
              : request.stableTimeoutMillis();
      this.deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
    }

    private CompletableFuture<CommandResult> capture(
        CapturedFrame previous, int matchingFrames, int capturedFrames) {
      return ScreenshotService.this
          .clientTaskExecutor
          .submit(
              ThreadAffinity.RENDER_FRAME,
              COMPARE_TASK_NAME,
              ScreenshotService.this.frameSource::captureFrame)
          .thenComposeAsync(
              frame -> this.evaluate(frame, previous, matchingFrames, capturedFrames + 1),
              ScreenshotService.this.imageWorker);
    }

    private CompletableFuture<CommandResult> evaluate(
        CapturedFrame frame, CapturedFrame previous, int matchingFrames, int capturedFrames) {
      ScreenshotRequest baselineRequest = this.baseline.request();
      CapturedFrame source;
      try {
        source = cropped(baselineRequest, frame);
      } catch (InvalidParameterException e) {
        return CompletableFuture.completedFuture(
            CommandResult.failed(ApiError.invalidParams(e.getMessage())));
      }

      CapturedFrame current = requestedSize(baselineRequest, source);
      CapturedFrame baselineFrame = this.baseline.frame();
      if (current.width() != baselineFrame.width() || current.height() != baselineFrame.height()) {
        return CompletableFuture.completedFuture(
            CommandResult.failed(
                ApiError.invalidParams(
                    "The baseline is "
                        + baselineFrame.width()
                        + "x"
                        + baselineFrame.height()
                        + " but the new frame is "
                        + current.width()
                        + "x"
                        + current.height()
                        + ", the window changed since the baseline was retained.")));
      }

      if (this.request.awaitsRatio()) {
        FrameDifference difference = this.differenceTo(current);
        boolean reached = this.reaches(difference.changedRatio());
        if (reached || System.nanoTime() >= this.deadlineNanos) {
          return CompletableFuture.completedFuture(
              this.answer(frame, source, current, difference, capturedFrames, reached));
        }

        return this.capture(current, 0, capturedFrames);
      }

      if (!this.request.awaitsStableFrames()) {
        return CompletableFuture.completedFuture(
            this.answer(frame, source, current, this.differenceTo(current), null, null));
      }

      int matching = this.matchesPrevious(previous, current) ? matchingFrames + 1 : 1;
      if (matching >= this.request.stableFrames()) {
        return CompletableFuture.completedFuture(
            this.answer(frame, source, current, this.differenceTo(current), capturedFrames, null));
      }

      if (System.nanoTime() >= this.deadlineNanos) {
        return CompletableFuture.completedFuture(
            CommandResult.failed(
                ApiError.timeout(
                    "The frame did not hold still for "
                        + this.request.stableFrames()
                        + " frames within "
                        + this.request.stableTimeoutMillis()
                        + " ms, "
                        + capturedFrames
                        + " frames were captured.")));
      }

      return this.capture(current, matching, capturedFrames);
    }

    private boolean matchesPrevious(CapturedFrame previous, CapturedFrame current) {
      return previous != null
          && FrameComparator.compare(
                  previous,
                  current,
                  this.pixelRegion,
                  this.request.tolerance(),
                  this.request.minimumClusterSize())
              .unchanged();
    }

    private FrameDifference differenceTo(CapturedFrame current) {
      return FrameComparator.compare(
          this.baseline.frame(),
          current,
          this.pixelRegion,
          this.request.tolerance(),
          this.request.minimumClusterSize());
    }

    private boolean reaches(double changedRatio) {
      AwaitedRatio awaitedRatio = this.request.awaitedRatio();
      return switch (awaitedRatio.bound()) {
        case ABOVE -> changedRatio > awaitedRatio.ratio();
        case AT_MOST -> changedRatio <= awaitedRatio.ratio();
      };
    }

    private CommandResult answer(
        CapturedFrame frame,
        CapturedFrame source,
        CapturedFrame current,
        FrameDifference difference,
        Integer capturedFrames,
        Boolean ratioReached) {
      FrameDifference inCaptureSpace =
          difference.withChangedBounds(
              FrameRegionMapper.toCaptureSpace(this.baseline, difference.changedBounds()));
      ScreenshotRequest baselineRequest = this.baseline.request();
      String frameId = null;
      if (this.request.retain()) {
        frameId =
            ScreenshotService.this
                .retain(
                    baselineRequest,
                    current,
                    capturedRegion(baselineRequest, frame),
                    source.width())
                .frameId();
      }

      return CommandResult.ok(
          CaptureResponses.comparison(
              ScreenshotService.this.runtimeStateService.latest(),
              inCaptureSpace,
              spaceWidth(baselineRequest, frame),
              spaceHeight(baselineRequest, frame),
              frameId,
              capturedFrames,
              ratioReached));
    }
  }
}
