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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;

public final class FrameCropper {

  private FrameCropper() {}

  public static CapturedFrame crop(
      CapturedFrame frame, CropRegion crop, int spaceWidth, int spaceHeight) {
    if (!crop.fitsInside(spaceWidth, spaceHeight)) {
      throw new InvalidParameterException(
          "A crop of "
              + crop.describe()
              + " leaves the "
              + spaceWidth
              + "x"
              + spaceHeight
              + " frame.");
    }

    int fromX = (int) ((long) crop.x() * frame.width() / spaceWidth);
    int fromY = (int) ((long) crop.y() * frame.height() / spaceHeight);
    int width =
        Math.min(
            frame.width() - fromX,
            Math.max(1, (int) ((long) crop.width() * frame.width() / spaceWidth)));
    int height =
        Math.min(
            frame.height() - fromY,
            Math.max(1, (int) ((long) crop.height() * frame.height() / spaceHeight)));
    if (fromX == 0 && fromY == 0 && width == frame.width() && height == frame.height()) {
      return frame;
    }

    int[] cropped = new int[width * height];
    for (int row = 0; row < height; row++) {
      System.arraycopy(
          frame.argb(), (fromY + row) * frame.width() + fromX, cropped, row * width, width);
    }

    return frame.withPixels(width, height, cropped);
  }
}
