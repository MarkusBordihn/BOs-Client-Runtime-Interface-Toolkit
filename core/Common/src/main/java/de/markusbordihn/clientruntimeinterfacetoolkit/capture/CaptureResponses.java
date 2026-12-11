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

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ResponseField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.FrameDifference;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageTransfer;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.RetainedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCompareField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureCropField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureImageField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureScreenField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.CaptureWindowField;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import java.time.Instant;
import java.util.Base64;

public final class CaptureResponses {

  public static final String IMAGE = "image";
  public static final String COMPARISON = "comparison";

  private CaptureResponses() {}

  public static JsonObject screenshot(
      RuntimeSnapshot snapshot,
      CapturedFrame scaledFrame,
      int sourceWidth,
      CoordinateSpace space,
      CropRegion crop,
      ImageFormat format,
      ImageTransfer transfer,
      int byteCount) {
    JsonObject result =
        describe(snapshot, scaledFrame, sourceWidth, space, crop, format, transfer);
    result.getAsJsonObject(IMAGE).addProperty(CaptureImageField.BYTE_COUNT.wireName(), byteCount);
    return result;
  }

  public static JsonObject retained(RuntimeSnapshot snapshot, RetainedFrame retained) {
    JsonObject result =
        describe(
            snapshot,
            retained.frame(),
            retained.sourceWidth(),
            retained.request().space(),
            retained.request().crop(),
            retained.request().format(),
            ImageTransfer.RETAIN);
    result
        .getAsJsonObject(IMAGE)
        .addProperty(CaptureImageField.FRAME_ID.wireName(), retained.frameId());
    return result;
  }

  public static JsonObject comparison(
      RuntimeSnapshot snapshot,
      FrameDifference difference,
      int spaceWidth,
      int spaceHeight,
      String frameId,
      Integer capturedFrames,
      Boolean ratioReached) {
    JsonObject comparison = new JsonObject();
    comparison.addProperty(
        CaptureCompareField.CHANGED_PIXELS.wireName(), difference.changedPixels());
    comparison.addProperty(CaptureCompareField.TOTAL_PIXELS.wireName(), difference.totalPixels());
    comparison.addProperty(CaptureCompareField.CHANGED_RATIO.wireName(), difference.changedRatio());
    comparison.add(
        CaptureCompareField.CHANGED_BOUNDS.wireName(),
        difference.changedBounds() == null
            ? JsonNull.INSTANCE
            : describeRegion(difference.changedBounds()));
    comparison.addProperty(CaptureCompareField.SPACE_WIDTH.wireName(), spaceWidth);
    comparison.addProperty(CaptureCompareField.SPACE_HEIGHT.wireName(), spaceHeight);
    if (frameId != null) {
      comparison.addProperty(CaptureCompareField.FRAME_ID.wireName(), frameId);
    }
    if (capturedFrames != null) {
      comparison.addProperty(CaptureCompareField.CAPTURED_FRAMES.wireName(), capturedFrames);
    }
    if (ratioReached != null) {
      comparison.addProperty(CaptureCompareField.RATIO_REACHED.wireName(), ratioReached);
    }

    JsonObject result = stamped(snapshot);
    result.add(COMPARISON, comparison);
    return result;
  }

  private static JsonObject stamped(RuntimeSnapshot snapshot) {
    JsonObject result = new JsonObject();
    result.addProperty(ResponseField.SEQUENCE.wireName(), snapshot.sequence());
    result.addProperty(ResponseField.GAME_TICK.wireName(), snapshot.gameTick());
    result.addProperty(ResponseField.CAPTURED_AT.wireName(), Instant.now().toString());
    return result;
  }

  private static JsonObject describe(
      RuntimeSnapshot snapshot,
      CapturedFrame scaledFrame,
      int sourceWidth,
      CoordinateSpace space,
      CropRegion crop,
      ImageFormat format,
      ImageTransfer transfer) {
    JsonObject image = new JsonObject();
    image.addProperty(CaptureImageField.FORMAT.wireName(), format.wireName());
    image.addProperty(CaptureImageField.WIDTH.wireName(), scaledFrame.width());
    image.addProperty(CaptureImageField.HEIGHT.wireName(), scaledFrame.height());
    image.addProperty(CaptureImageField.SPACE.wireName(), space.wireName());
    image.addProperty(
        CaptureImageField.SCALE.wireName(), (double) scaledFrame.width() / sourceWidth);
    if (crop != null) {
      image.add(CaptureImageField.CROP.wireName(), describeRegion(crop));
    }
    image.addProperty(CaptureImageField.TRANSFER.wireName(), transfer.wireName());

    JsonObject result = stamped(snapshot);
    result.add(IMAGE, image);
    result.add("window", describeWindow(scaledFrame.window()));
    result.add("screen", describeCapturedScreen(scaledFrame.screen()));
    return result;
  }

  public static CommandResult base64(JsonObject result, byte[] imageBytes) {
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

    result.getAsJsonObject(IMAGE).addProperty(CaptureImageField.BASE64.wireName(), encoded);
    return CommandResult.ok(result);
  }

  public static CommandResult file(JsonObject result, CaptureFile file) {
    JsonObject image = result.getAsJsonObject(IMAGE);
    image.addProperty(CaptureImageField.PATH.wireName(), file.gameDirectoryPath());
    image.addProperty(CaptureImageField.URL.wireName(), file.url());
    return CommandResult.ok(result);
  }

  public static CommandResult binaryFrame(
      JsonObject result, String frameId, String requestId, EncodedImage encoded) {
    result.getAsJsonObject(IMAGE).addProperty(CaptureImageField.FRAME_ID.wireName(), frameId);
    return CommandResult.okWithBinaryFrame(
        result,
        BinaryFrameWriter.frame(
            frameId, requestId, encoded.resolvedFormat(), encoded.imageBytes()));
  }

  public static CommandResult tooLargeForBinaryFrame(int byteCount, int limitBytes) {
    return CommandResult.failed(
        ApiError.payloadTooLarge(
            "The encoded image is "
                + byteCount
                + " bytes and exceeds the binary frame limit of "
                + limitBytes
                + " bytes, retry with a smaller maxWidth."));
  }

  private static JsonObject describeRegion(CropRegion region) {
    JsonObject described = new JsonObject();
    described.addProperty(CaptureCropField.X.wireName(), region.x());
    described.addProperty(CaptureCropField.Y.wireName(), region.y());
    described.addProperty(CaptureCropField.WIDTH.wireName(), region.width());
    described.addProperty(CaptureCropField.HEIGHT.wireName(), region.height());
    return described;
  }

  private static JsonObject describeWindow(WindowSnapshot window) {
    JsonObject described = new JsonObject();
    described.addProperty(CaptureWindowField.WIDTH.wireName(), window.width());
    described.addProperty(CaptureWindowField.HEIGHT.wireName(), window.height());
    described.addProperty(CaptureWindowField.GUI_SCALE.wireName(), window.guiScale());
    described.addProperty(CaptureWindowField.GUI_WIDTH.wireName(), window.guiWidth());
    described.addProperty(CaptureWindowField.GUI_HEIGHT.wireName(), window.guiHeight());
    return described;
  }

  private static JsonObject describeCapturedScreen(ScreenSnapshot screen) {
    JsonObject described = new JsonObject();
    described.addProperty(CaptureScreenField.OPEN.wireName(), screen.open());
    if (screen.open()) {
      described.addProperty(CaptureScreenField.ID.wireName(), screen.id());
    }

    return described;
  }
}
