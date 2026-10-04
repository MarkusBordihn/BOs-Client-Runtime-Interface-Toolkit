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

package de.markusbordihn.clientruntimeinterfacetoolkit.gametest;

import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ImageEncoder;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ScreenCaptureTestHelper {

  private static final int FRAME_WIDTH = 128;
  private static final int FRAME_HEIGHT = 72;
  private static final int UNLIMITED_BUDGET_BYTES = Integer.MAX_VALUE;

  private ScreenCaptureTestHelper() {}

  private static CapturedFrame frame() {
    int[] argb = new int[FRAME_WIDTH * FRAME_HEIGHT];
    for (int y = 0; y < FRAME_HEIGHT; y++) {
      for (int x = 0; x < FRAME_WIDTH; x++) {
        argb[y * FRAME_WIDTH + x] = 0xFF000000 | x * 2 << 16 | y * 3 << 8 | (x + y) % 256;
      }
    }

    return new CapturedFrame(
        FRAME_WIDTH,
        FRAME_HEIGHT,
        argb,
        new WindowSnapshot(
            FRAME_WIDTH, FRAME_HEIGHT, 1, FRAME_WIDTH, FRAME_HEIGHT, true, false, false),
        ScreenSnapshot.CLOSED);
  }

  private static void assertDecodesBack(
      GameTestHelper helper, CapturedFrame frame, ImageFormat format, byte[] imageBytes)
      throws IOException {
    BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(imageBytes));
    GameTestHelpers.assertNotNull(
        helper, "No reader decoded the " + format.wireName() + " image!", decoded);
    GameTestHelpers.assertEquals(
        helper,
        "Width of the " + format.wireName() + " image is wrong!",
        frame.width(),
        decoded.getWidth());
    GameTestHelpers.assertEquals(
        helper,
        "Height of the " + format.wireName() + " image is wrong!",
        frame.height(),
        decoded.getHeight());
    if (!format.lossless()) {
      return;
    }

    for (int y = 0; y < frame.height(); y++) {
      for (int x = 0; x < frame.width(); x++) {
        GameTestHelpers.assertEquals(
            helper,
            "Pixel " + x + "," + y + " of the " + format.wireName() + " image changed!",
            frame.argb()[y * frame.width() + x],
            decoded.getRGB(x, y));
      }
    }
  }

  public static void everyFormatEncodesInsideTheGameRuntime(GameTestHelper helper) {
    CapturedFrame frame = frame();
    for (ImageFormat format : ImageFormat.values()) {
      if (!format.available()) {
        continue;
      }

      try {
        EncodedImage encoded = ImageEncoder.encode(frame, format, UNLIMITED_BUDGET_BYTES);
        GameTestHelpers.assertTrue(
            helper,
            "Encoder for " + format.wireName() + " produced no bytes!",
            encoded.imageBytes().length > 0);
        GameTestHelpers.assertTrue(
            helper,
            "Format "
                + format.wireName()
                + " resolved to the unavailable "
                + encoded.resolvedFormat().wireName()
                + "!",
            encoded.resolvedFormat().available());
        assertDecodesBack(helper, frame, encoded.resolvedFormat(), encoded.imageBytes());
      } catch (IOException e) {
        helper.fail("Encoding as " + format.wireName() + " failed: " + e.getMessage());
      }
    }

    helper.succeed();
  }
}
