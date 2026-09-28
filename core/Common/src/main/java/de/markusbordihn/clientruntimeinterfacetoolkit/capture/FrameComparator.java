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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.FrameDifference;

public final class FrameComparator {

  private static final int RED_SHIFT = 16;
  private static final int GREEN_SHIFT = 8;
  private static final int BLUE_SHIFT = 0;

  private FrameComparator() {}

  public static FrameDifference compare(
      CapturedFrame baseline, CapturedFrame current, CropRegion pixelRegion, int tolerance) {
    if (baseline.width() != current.width() || baseline.height() != current.height()) {
      throw new IllegalArgumentException(
          "Frames differ in size: "
              + baseline.width()
              + "x"
              + baseline.height()
              + " and "
              + current.width()
              + "x"
              + current.height());
    }

    CropRegion compared = pixelRegion;
    if (compared == null) {
      compared = new CropRegion(0, 0, baseline.width(), baseline.height());
    }
    if (!compared.fitsInside(baseline.width(), baseline.height())) {
      throw new IllegalArgumentException("Region " + compared.describe() + " leaves the frame.");
    }

    int[] baselinePixels = baseline.argb();
    int[] currentPixels = current.argb();
    int changedPixels = 0;
    int left = Integer.MAX_VALUE;
    int top = Integer.MAX_VALUE;
    int right = -1;
    int bottom = -1;
    for (int y = compared.y(); y < compared.y() + compared.height(); y++) {
      for (int x = compared.x(); x < compared.x() + compared.width(); x++) {
        int index = y * baseline.width() + x;
        if (differs(baselinePixels[index], currentPixels[index], tolerance)) {
          changedPixels++;
          left = Math.min(left, x);
          top = Math.min(top, y);
          right = Math.max(right, x);
          bottom = Math.max(bottom, y);
        }
      }
    }

    CropRegion changedBounds =
        changedPixels == 0 ? null : new CropRegion(left, top, right - left + 1, bottom - top + 1);
    return new FrameDifference(changedPixels, compared.width() * compared.height(), changedBounds);
  }

  private static boolean differs(int baselinePixel, int currentPixel, int tolerance) {
    return channelDifference(baselinePixel, currentPixel, RED_SHIFT) > tolerance
        || channelDifference(baselinePixel, currentPixel, GREEN_SHIFT) > tolerance
        || channelDifference(baselinePixel, currentPixel, BLUE_SHIFT) > tolerance;
  }

  private static int channelDifference(int baselinePixel, int currentPixel, int shift) {
    return Math.abs((baselinePixel >>> shift & 0xFF) - (currentPixel >>> shift & 0xFF));
  }
}
