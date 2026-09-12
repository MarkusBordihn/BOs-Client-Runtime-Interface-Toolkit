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

public final class FrameScaler {

  private FrameScaler() {}

  public static CapturedFrame scale(CapturedFrame frame, int targetWidth, int targetHeight) {
    if (targetWidth == frame.width() && targetHeight == frame.height()) {
      return frame;
    }

    return frame.withPixels(
        targetWidth,
        targetHeight,
        scale(frame.argb(), frame.width(), frame.height(), targetWidth, targetHeight));
  }

  public static int heightForWidth(int sourceWidth, int sourceHeight, int targetWidth) {
    return Math.max(1, Math.round((float) sourceHeight * targetWidth / sourceWidth));
  }

  public static int[] scale(
      int[] argb, int sourceWidth, int sourceHeight, int targetWidth, int targetHeight) {
    if (targetWidth < 1 || targetHeight < 1) {
      throw new IllegalArgumentException(
          "Target must not be empty: " + targetWidth + "x" + targetHeight);
    }

    int[] scaled = new int[targetWidth * targetHeight];
    for (int targetY = 0; targetY < targetHeight; targetY++) {
      int fromY = (int) ((long) targetY * sourceHeight / targetHeight);
      int toY = Math.max(fromY + 1, (int) ((long) (targetY + 1) * sourceHeight / targetHeight));
      for (int targetX = 0; targetX < targetWidth; targetX++) {
        int fromX = (int) ((long) targetX * sourceWidth / targetWidth);
        int toX = Math.max(fromX + 1, (int) ((long) (targetX + 1) * sourceWidth / targetWidth));
        scaled[targetY * targetWidth + targetX] =
            averageArea(argb, sourceWidth, fromX, toX, fromY, toY);
      }
    }

    return scaled;
  }

  private static int averageArea(
      int[] argb, int sourceWidth, int fromX, int toX, int fromY, int toY) {
    long alpha = 0L;
    long red = 0L;
    long green = 0L;
    long blue = 0L;
    for (int y = fromY; y < toY; y++) {
      int rowOffset = y * sourceWidth;
      for (int x = fromX; x < toX; x++) {
        int pixel = argb[rowOffset + x];
        alpha += pixel >>> 24;
        red += (pixel >> 16) & 0xFF;
        green += (pixel >> 8) & 0xFF;
        blue += pixel & 0xFF;
      }
    }

    long sampleCount = (long) (toX - fromX) * (toY - fromY);
    return (int)
        ((alpha / sampleCount) << 24
            | (red / sampleCount) << 16
            | (green / sampleCount) << 8
            | (blue / sampleCount));
  }
}
