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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CompareRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.FrameDifference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FrameComparatorTest {

  private static final int WIDTH = 16;
  private static final int HEIGHT = 8;
  private static final CapturedFrame BASELINE = CaptureFixtures.frame(WIDTH, HEIGHT);

  private static CapturedFrame withPixel(int x, int y, int argb) {
    int[] pixels = BASELINE.argb().clone();
    pixels[y * WIDTH + x] = argb;
    return BASELINE.withPixels(WIDTH, HEIGHT, pixels);
  }

  private static FrameDifference differenceOf(
      CapturedFrame current, CropRegion region, int tolerance) {
    return FrameComparator.compare(
        BASELINE, current, region, tolerance, CompareRequest.EVERY_CHANGED_PIXEL);
  }

  private static int pixelOf(int x, int y) {
    return BASELINE.argb()[y * WIDTH + x];
  }

  @Test
  @DisplayName("Identical frames report no change and no bounds")
  void identicalFramesReportNoChange() {
    FrameDifference difference = differenceOf(CaptureFixtures.frame(WIDTH, HEIGHT), null, 0);

    Assertions.assertTrue(difference.unchanged());
    Assertions.assertEquals(WIDTH * HEIGHT, difference.totalPixels());
    Assertions.assertNull(difference.changedBounds());
  }

  @Test
  @DisplayName("Changed pixels are counted and enclosed by the bounds")
  void changedPixelsAreCountedAndEnclosed() {
    CapturedFrame current = withPixel(3, 2, 0xFFFFFFFF);
    current.argb()[6 * WIDTH + 11] = 0xFF000000;

    FrameDifference difference = differenceOf(current, null, 0);

    Assertions.assertEquals(2, difference.changedPixels());
    Assertions.assertEquals(new CropRegion(3, 2, 9, 5), difference.changedBounds());
    Assertions.assertEquals(2.0d / (WIDTH * HEIGHT), difference.changedRatio());
  }

  @Test
  @DisplayName("A minimum cluster size drops smaller touching changes from count and bounds")
  void minimumClusterSizeDropsSmallerClusters() {
    CapturedFrame current = withPixel(0, 0, 0xFFFFFFFF);
    for (int y = 4; y <= 5; y++) {
      for (int x = 10; x <= 11; x++) {
        current.argb()[y * WIDTH + x] = 0xFFFFFFFF;
      }
    }
    current.argb()[6 * WIDTH + 12] = 0xFFFFFFFF;

    FrameDifference difference = FrameComparator.compare(BASELINE, current, null, 0, 5);

    Assertions.assertEquals(5, difference.changedPixels());
    Assertions.assertEquals(new CropRegion(10, 4, 3, 3), difference.changedBounds());
    Assertions.assertTrue(FrameComparator.compare(BASELINE, current, null, 0, 6).unchanged());
  }

  @Test
  @DisplayName("A channel difference up to the tolerance counts as unchanged")
  void differenceUpToTheToleranceIsUnchanged() {
    CapturedFrame current = withPixel(5, 5, pixelOf(5, 5) + 4);

    Assertions.assertTrue(differenceOf(current, null, 4).unchanged());
    Assertions.assertEquals(1, differenceOf(current, null, 3).changedPixels());
  }

  @Test
  @DisplayName("A change in alpha alone is ignored")
  void alphaAloneIsIgnored() {
    CapturedFrame current = withPixel(1, 1, pixelOf(1, 1) & 0x00FFFFFF);

    Assertions.assertTrue(differenceOf(current, null, 0).unchanged());
  }

  @Test
  @DisplayName("A region limits the comparison and the pixel total")
  void regionLimitsTheComparison() {
    CapturedFrame current = withPixel(12, 6, 0xFFFFFFFF);

    FrameDifference difference = differenceOf(current, new CropRegion(0, 0, 8, 4), 0);

    Assertions.assertTrue(difference.unchanged());
    Assertions.assertEquals(32, difference.totalPixels());
  }

  @Test
  @DisplayName("Frames of a different size or a region outside the frame are refused")
  void differentSizeOrOutsideRegionIsRefused() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> differenceOf(CaptureFixtures.frame(WIDTH, HEIGHT + 1), null, 0));
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> differenceOf(BASELINE, new CropRegion(10, 0, 8, 4), 0));
  }
}
