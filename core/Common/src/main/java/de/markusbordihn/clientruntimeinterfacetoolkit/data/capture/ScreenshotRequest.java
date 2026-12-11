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

package de.markusbordihn.clientruntimeinterfacetoolkit.data.capture;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import java.util.Objects;

public record ScreenshotRequest(
    CoordinateSpace space,
    Integer maxWidth,
    ImageFormat format,
    ImageTransfer transfer,
    CropRegion crop,
    CropTarget cropTarget,
    String frameId) {

  public static final ScreenshotRequest DEFAULT =
      new ScreenshotRequest(
          CoordinateSpace.GUI, null, ImageFormat.PNG, ImageTransfer.BINARY, null, null, null);

  public ScreenshotRequest {
    Objects.requireNonNull(space, "space");
    Objects.requireNonNull(format, "format");
    Objects.requireNonNull(transfer, "transfer");
    if (maxWidth != null && maxWidth < 1) {
      throw new IllegalArgumentException("maxWidth must be positive: " + maxWidth);
    }

    if (crop != null && cropTarget != null) {
      throw new IllegalArgumentException("crop and cropTo exclude each other.");
    }
  }

  public ScreenshotRequest withSpace(CoordinateSpace space) {
    return new ScreenshotRequest(
        space,
        this.maxWidth,
        this.format,
        this.transfer,
        this.crop,
        this.cropTarget,
        this.frameId);
  }

  public ScreenshotRequest withMaxWidth(Integer maxWidth) {
    return new ScreenshotRequest(
        this.space,
        maxWidth,
        this.format,
        this.transfer,
        this.crop,
        this.cropTarget,
        this.frameId);
  }

  public ScreenshotRequest withFormat(ImageFormat format) {
    return new ScreenshotRequest(
        this.space,
        this.maxWidth,
        format,
        this.transfer,
        this.crop,
        this.cropTarget,
        this.frameId);
  }

  public ScreenshotRequest withTransfer(ImageTransfer transfer) {
    return new ScreenshotRequest(
        this.space,
        this.maxWidth,
        this.format,
        transfer,
        this.crop,
        this.cropTarget,
        this.frameId);
  }

  public ScreenshotRequest withCrop(CropRegion crop) {
    return new ScreenshotRequest(
        this.space, this.maxWidth, this.format, this.transfer, crop, this.cropTarget, this.frameId);
  }

  public ScreenshotRequest withCropTarget(CropTarget cropTarget) {
    return new ScreenshotRequest(
        this.space, this.maxWidth, this.format, this.transfer, this.crop, cropTarget, this.frameId);
  }

  public ScreenshotRequest withFrameId(String frameId) {
    return new ScreenshotRequest(
        this.space,
        this.maxWidth,
        this.format,
        this.transfer,
        this.crop,
        this.cropTarget,
        frameId);
  }
}
