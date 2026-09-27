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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FrameScalerTest {

  @Test
  @DisplayName("Scaling to the source size hands back the very same frame")
  void scalingToTheSourceSizeKeepsTheFrame() {
    CapturedFrame frame = CaptureFixtures.frame(64, 36);

    Assertions.assertSame(frame, FrameScaler.scale(frame, 64, 36));
  }

  @Test
  @DisplayName("A scaled frame keeps the window and screen of its source")
  void scaledFrameKeepsWindowAndScreen() {
    CapturedFrame frame = CaptureFixtures.frame(64, 36);
    CapturedFrame scaled = FrameScaler.scale(frame, 32, 18);

    Assertions.assertEquals(32, scaled.width());
    Assertions.assertEquals(18, scaled.height());
    Assertions.assertEquals(32 * 18, scaled.argb().length);
    Assertions.assertSame(frame.window(), scaled.window());
    Assertions.assertSame(frame.screen(), scaled.screen());
  }

  @Test
  @DisplayName("The target height follows the source aspect ratio")
  void targetHeightFollowsTheAspectRatio() {
    Assertions.assertEquals(360, FrameScaler.heightForWidth(1920, 1080, 640));
    Assertions.assertEquals(540, FrameScaler.heightForWidth(1920, 1080, 960));
    Assertions.assertEquals(1080, FrameScaler.heightForWidth(1920, 1080, 1920));
  }

  @Test
  @DisplayName("A target height that would round to zero stays at one pixel")
  void targetHeightNeverRoundsToZero() {
    Assertions.assertEquals(1, FrameScaler.heightForWidth(1920, 100, 1));
  }

  @Test
  @DisplayName("Halving averages every source pixel of the covered area")
  void halvingAveragesTheCoveredArea() {
    int[] argb = {0xFF000000, 0xFF0A0000, 0xFF140000, 0xFF1E0000};

    int[] scaled = FrameScaler.scale(argb, 2, 2, 1, 1);

    Assertions.assertArrayEquals(new int[] {0xFF0F0000}, scaled);
  }

  @Test
  @DisplayName("Every target pixel of a wider downscale is averaged on its own")
  void everyTargetPixelIsAveragedOnItsOwn() {
    int[] argb = {0xFF000000, 0xFF0A0000, 0xFF001400, 0xFF001E00};

    int[] scaled = FrameScaler.scale(argb, 2, 2, 1, 2);

    Assertions.assertArrayEquals(new int[] {0xFF050000, 0xFF001900}, scaled);
  }

  @Test
  @DisplayName("An empty target is refused instead of producing an empty frame")
  void emptyTargetIsRefused() {
    int[] argb = CaptureFixtures.gradient(4, 4);

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> FrameScaler.scale(argb, 4, 4, 0, 4));
    Assertions.assertThrows(
        IllegalArgumentException.class, () -> FrameScaler.scale(argb, 4, 4, 4, 0));
  }
}
