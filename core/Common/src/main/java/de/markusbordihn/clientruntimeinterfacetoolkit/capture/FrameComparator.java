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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.FrameDifference;
import java.util.Arrays;

public final class FrameComparator {

  private static final int RED_SHIFT = 16;
  private static final int GREEN_SHIFT = 8;
  private static final int BLUE_SHIFT = 0;
  private static final int INITIAL_PENDING_PIXELS = 64;

  private FrameComparator() {}

  public static FrameDifference compare(
      CapturedFrame baseline,
      CapturedFrame current,
      CropRegion pixelRegion,
      int tolerance,
      int minimumClusterSize) {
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

    int totalPixels = compared.width() * compared.height();
    if (minimumClusterSize <= CompareRequest.EVERY_CHANGED_PIXEL) {
      return everyChangedPixel(baseline, current, compared, tolerance).toDifference(totalPixels);
    }

    return clustersOfAtLeast(
            changedPixelsOf(baseline, current, compared, tolerance), compared, minimumClusterSize)
        .toDifference(totalPixels);
  }

  private static ChangedArea everyChangedPixel(
      CapturedFrame baseline, CapturedFrame current, CropRegion compared, int tolerance) {
    int[] baselinePixels = baseline.argb();
    int[] currentPixels = current.argb();
    ChangedArea changedArea = new ChangedArea();
    for (int y = compared.y(); y < compared.y() + compared.height(); y++) {
      for (int x = compared.x(); x < compared.x() + compared.width(); x++) {
        int index = y * baseline.width() + x;
        if (differs(baselinePixels[index], currentPixels[index], tolerance)) {
          changedArea.add(x, y);
        }
      }
    }
    return changedArea;
  }

  private static boolean[] changedPixelsOf(
      CapturedFrame baseline, CapturedFrame current, CropRegion compared, int tolerance) {
    int[] baselinePixels = baseline.argb();
    int[] currentPixels = current.argb();
    boolean[] changed = new boolean[compared.width() * compared.height()];
    for (int regionY = 0; regionY < compared.height(); regionY++) {
      int frameRowStart = (compared.y() + regionY) * baseline.width() + compared.x();
      for (int regionX = 0; regionX < compared.width(); regionX++) {
        int frameIndex = frameRowStart + regionX;
        changed[regionY * compared.width() + regionX] =
            differs(baselinePixels[frameIndex], currentPixels[frameIndex], tolerance);
      }
    }
    return changed;
  }

  private static ChangedArea clustersOfAtLeast(
      boolean[] changed, CropRegion compared, int minimumClusterSize) {
    int width = compared.width();
    int height = compared.height();
    ChangedArea keptArea = new ChangedArea();
    int[] pending = new int[INITIAL_PENDING_PIXELS];
    for (int start = 0; start < changed.length; start++) {
      if (!changed[start]) {
        continue;
      }

      changed[start] = false;
      pending[0] = start;
      int pendingCount = 1;
      ChangedArea cluster = new ChangedArea();
      while (pendingCount > 0) {
        int index = pending[--pendingCount];
        int regionX = index % width;
        int regionY = index / width;
        cluster.add(compared.x() + regionX, compared.y() + regionY);
        for (int neighborY = Math.max(0, regionY - 1);
            neighborY <= Math.min(height - 1, regionY + 1);
            neighborY++) {
          for (int neighborX = Math.max(0, regionX - 1);
              neighborX <= Math.min(width - 1, regionX + 1);
              neighborX++) {
            int neighbor = neighborY * width + neighborX;
            if (!changed[neighbor]) {
              continue;
            }

            changed[neighbor] = false;
            if (pendingCount == pending.length) {
              pending = Arrays.copyOf(pending, pending.length * 2);
            }
            pending[pendingCount++] = neighbor;
          }
        }
      }
      if (cluster.pixels >= minimumClusterSize) {
        keptArea.merge(cluster);
      }
    }
    return keptArea;
  }

  private static boolean differs(int baselinePixel, int currentPixel, int tolerance) {
    return channelDifference(baselinePixel, currentPixel, RED_SHIFT) > tolerance
        || channelDifference(baselinePixel, currentPixel, GREEN_SHIFT) > tolerance
        || channelDifference(baselinePixel, currentPixel, BLUE_SHIFT) > tolerance;
  }

  private static int channelDifference(int baselinePixel, int currentPixel, int shift) {
    return Math.abs((baselinePixel >>> shift & 0xFF) - (currentPixel >>> shift & 0xFF));
  }

  private static final class ChangedArea {

    private int pixels;
    private int left = Integer.MAX_VALUE;
    private int top = Integer.MAX_VALUE;
    private int right = -1;
    private int bottom = -1;

    private void add(int x, int y) {
      this.pixels++;
      this.left = Math.min(this.left, x);
      this.top = Math.min(this.top, y);
      this.right = Math.max(this.right, x);
      this.bottom = Math.max(this.bottom, y);
    }

    private void merge(ChangedArea other) {
      this.pixels += other.pixels;
      this.left = Math.min(this.left, other.left);
      this.top = Math.min(this.top, other.top);
      this.right = Math.max(this.right, other.right);
      this.bottom = Math.max(this.bottom, other.bottom);
    }

    private FrameDifference toDifference(int totalPixels) {
      if (this.pixels == 0) {
        return new FrameDifference(0, totalPixels, null);
      }

      return new FrameDifference(
          this.pixels,
          totalPixels,
          new CropRegion(
              this.left, this.top, this.right - this.left + 1, this.bottom - this.top + 1));
    }
  }
}
