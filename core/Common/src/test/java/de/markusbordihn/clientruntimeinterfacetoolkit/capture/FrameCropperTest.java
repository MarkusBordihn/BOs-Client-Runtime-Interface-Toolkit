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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CropRegion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FrameCropperTest {

  private static final WindowSnapshot DOUBLE_SCALE_WINDOW =
      new WindowSnapshot(128, 72, 2, 64, 36, true, false, false);

  private static CapturedFrame frame() {
    return CaptureFixtures.frame(DOUBLE_SCALE_WINDOW, ScreenSnapshot.CLOSED);
  }

  private static int pixelAt(CapturedFrame frame, int x, int y) {
    return frame.argb()[y * frame.width() + x];
  }

  @Test
  @DisplayName("A crop in physical pixels copies exactly that rectangle")
  void physicalCropCopiesThatRectangle() {
    CapturedFrame source = frame();

    CapturedFrame cropped = FrameCropper.crop(source, new CropRegion(10, 6, 20, 12), 128, 72);

    Assertions.assertEquals(20, cropped.width());
    Assertions.assertEquals(12, cropped.height());
    Assertions.assertEquals(pixelAt(source, 10, 6), pixelAt(cropped, 0, 0));
    Assertions.assertEquals(pixelAt(source, 29, 17), pixelAt(cropped, 19, 11));
  }

  @Test
  @DisplayName("A GUI crop on a two times scaled frame hits the doubled physical pixels")
  void guiCropOnDoubleScaledFrameHitsDoubledPixels() {
    CapturedFrame source = frame();

    CapturedFrame cropped = FrameCropper.crop(source, new CropRegion(5, 3, 10, 6), 64, 36);

    Assertions.assertEquals(20, cropped.width());
    Assertions.assertEquals(12, cropped.height());
    Assertions.assertEquals(pixelAt(source, 10, 6), pixelAt(cropped, 0, 0));
    Assertions.assertEquals(pixelAt(source, 29, 17), pixelAt(cropped, 19, 11));
  }

  @Test
  @DisplayName("A crop covering the whole space returns the frame unchanged")
  void cropCoveringTheWholeSpaceReturnsTheFrame() {
    CapturedFrame source = frame();

    Assertions.assertSame(source, FrameCropper.crop(source, new CropRegion(0, 0, 64, 36), 64, 36));
  }

  @Test
  @DisplayName("A crop reaching past the space is refused with its measurements")
  void cropReachingPastTheSpaceIsRefused() {
    CapturedFrame source = frame();

    IllegalArgumentException failure =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> FrameCropper.crop(source, new CropRegion(40, 3, 32, 6), 64, 36));

    Assertions.assertTrue(failure.getMessage().contains("32x6 at 40,3"), failure.getMessage());
  }

  @Test
  @DisplayName("A crop whose end overflows an int is refused, not wrapped into the frame")
  void cropOverflowingIntIsRefused() {
    CapturedFrame source = frame();
    CropRegion overflowing = new CropRegion(Integer.MAX_VALUE, 0, Integer.MAX_VALUE, 6);

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> FrameCropper.crop(source, overflowing, 64, 36));
  }

  @Test
  @DisplayName("A crop keeps the window and screen of the frame it was cut from")
  void cropKeepsTheWindowAndScreen() {
    CapturedFrame cropped = FrameCropper.crop(frame(), new CropRegion(5, 3, 10, 6), 64, 36);

    Assertions.assertEquals(DOUBLE_SCALE_WINDOW, cropped.window());
    Assertions.assertEquals(ScreenSnapshot.CLOSED, cropped.screen());
  }
}
