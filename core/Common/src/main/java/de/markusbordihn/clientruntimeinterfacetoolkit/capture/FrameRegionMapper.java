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

import de.markusbordihn.clientruntimeinterfacetoolkit.command.InvalidParameterException;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.RetainedFrame;

public final class FrameRegionMapper {

  private FrameRegionMapper() {}

  public static CropRegion toFramePixels(RetainedFrame retained, CropRegion spaceRegion) {
    if (spaceRegion == null) {
      return null;
    }

    CropRegion captured = retained.capturedRegion();
    if (spaceRegion.x() < captured.x()
        || spaceRegion.y() < captured.y()
        || spaceRegion.x() + spaceRegion.width() > captured.x() + captured.width()
        || spaceRegion.y() + spaceRegion.height() > captured.y() + captured.height()) {
      throw new InvalidParameterException(
          "Parameter region "
              + spaceRegion.describe()
              + " leaves the captured region "
              + captured.describe()
              + ".");
    }

    double horizontalScale = horizontalScale(retained);
    double verticalScale = verticalScale(retained);
    int frameWidth = retained.frame().width();
    int frameHeight = retained.frame().height();
    int left =
        Math.min(
            (int) Math.floor((spaceRegion.x() - captured.x()) * horizontalScale), frameWidth - 1);
    int top =
        Math.min(
            (int) Math.floor((spaceRegion.y() - captured.y()) * verticalScale), frameHeight - 1);
    int right =
        Math.min(
            (int)
                Math.ceil((spaceRegion.x() + spaceRegion.width() - captured.x()) * horizontalScale),
            frameWidth);
    int bottom =
        Math.min(
            (int)
                Math.ceil((spaceRegion.y() + spaceRegion.height() - captured.y()) * verticalScale),
            frameHeight);

    return new CropRegion(left, top, Math.max(right - left, 1), Math.max(bottom - top, 1));
  }

  public static CropRegion toCaptureSpace(RetainedFrame retained, CropRegion pixelRegion) {
    if (pixelRegion == null) {
      return null;
    }

    CropRegion captured = retained.capturedRegion();
    double horizontalScale = horizontalScale(retained);
    double verticalScale = verticalScale(retained);
    int left = captured.x() + (int) Math.floor(pixelRegion.x() / horizontalScale);
    int top = captured.y() + (int) Math.floor(pixelRegion.y() / verticalScale);
    int right =
        Math.min(
            captured.x()
                + (int) Math.ceil((pixelRegion.x() + pixelRegion.width()) / horizontalScale),
            captured.x() + captured.width());
    int bottom =
        Math.min(
            captured.y()
                + (int) Math.ceil((pixelRegion.y() + pixelRegion.height()) / verticalScale),
            captured.y() + captured.height());

    return new CropRegion(left, top, Math.max(right - left, 1), Math.max(bottom - top, 1));
  }

  public static CropRegion intersection(CropRegion first, CropRegion second) {
    if (first == null || second == null) {
      return null;
    }

    int left = Math.max(first.x(), second.x());
    int top = Math.max(first.y(), second.y());
    int right = Math.min(first.x() + first.width(), second.x() + second.width());
    int bottom = Math.min(first.y() + first.height(), second.y() + second.height());
    if (right <= left || bottom <= top) {
      return null;
    }

    return new CropRegion(left, top, right - left, bottom - top);
  }

  private static double horizontalScale(RetainedFrame retained) {
    return (double) retained.frame().width() / retained.capturedRegion().width();
  }

  private static double verticalScale(RetainedFrame retained) {
    return (double) retained.frame().height() / retained.capturedRegion().height();
  }
}
