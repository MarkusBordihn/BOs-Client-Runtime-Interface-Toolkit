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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImageEncoderTest {

  private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

  private static final int UNLIMITED_BUDGET_BYTES = Integer.MAX_VALUE;
  private static final int UNREACHABLE_BUDGET_BYTES = 1024;

  private final CapturedFrame frame = CaptureFixtures.frame(32, 18);

  private static BufferedImage decode(byte[] imageBytes) throws IOException {
    return ImageIO.read(new ByteArrayInputStream(imageBytes));
  }

  private static EncodedImage encode(CapturedFrame frame, ImageFormat format) throws IOException {
    return ImageEncoder.encode(frame, format, UNLIMITED_BUDGET_BYTES);
  }

  @Test
  @DisplayName("A PNG starts with the PNG signature")
  void pngStartsWithTheSignature() throws IOException {
    EncodedImage encoded = encode(this.frame, ImageFormat.PNG);

    Assertions.assertEquals(ImageFormat.PNG, encoded.resolvedFormat());
    for (int index = 0; index < PNG_SIGNATURE.length; index++) {
      Assertions.assertEquals(PNG_SIGNATURE[index], encoded.imageBytes()[index], "Byte " + index);
    }
  }

  @Test
  @DisplayName("A PNG keeps every pixel of the frame")
  void pngKeepsEveryPixel() throws IOException {
    BufferedImage decoded = decode(encode(this.frame, ImageFormat.PNG).imageBytes());

    Assertions.assertEquals(this.frame.width(), decoded.getWidth());
    Assertions.assertEquals(this.frame.height(), decoded.getHeight());
    for (int y = 0; y < this.frame.height(); y++) {
      for (int x = 0; x < this.frame.width(); x++) {
        Assertions.assertEquals(
            this.frame.argb()[y * this.frame.width() + x],
            decoded.getRGB(x, y),
            "Pixel " + x + "," + y);
      }
    }
  }

  @Test
  @DisplayName("A JPEG starts with the JPEG marker and keeps the frame size")
  void jpegStartsWithTheMarker() throws IOException {
    EncodedImage encoded = encode(this.frame, ImageFormat.JPEG);

    Assertions.assertEquals(ImageFormat.JPEG, encoded.resolvedFormat());
    Assertions.assertEquals((byte) 0xFF, encoded.imageBytes()[0]);
    Assertions.assertEquals((byte) 0xD8, encoded.imageBytes()[1]);

    BufferedImage decoded = decode(encoded.imageBytes());

    Assertions.assertEquals(this.frame.width(), decoded.getWidth());
    Assertions.assertEquals(this.frame.height(), decoded.getHeight());
  }

  @Test
  @DisplayName("WebP is refused because no encoder ships with the runtime")
  void webpIsRefused() {
    Assertions.assertThrows(IOException.class, () -> encode(this.frame, ImageFormat.WEBP));
  }

  @Test
  @DisplayName("Auto keeps the PNG while it fits the transport budget")
  void autoKeepsThePngInsideTheBudget() throws IOException {
    CapturedFrame world = CaptureFixtures.frame(640, 360, CaptureFixtures.worldScene(640, 360));
    byte[] png = encode(world, ImageFormat.PNG).imageBytes();

    EncodedImage encoded = ImageEncoder.encode(world, ImageFormat.AUTO, png.length);

    Assertions.assertEquals(ImageFormat.PNG, encoded.resolvedFormat());
    Assertions.assertArrayEquals(png, encoded.imageBytes());
  }

  @Test
  @DisplayName("Auto compresses the PNG harder before it gives up on a lossless image")
  void autoCompressesThePngHarderBeforeItTurnsLossy() throws IOException {
    CapturedFrame world = CaptureFixtures.frame(640, 360, CaptureFixtures.worldScene(640, 360));
    byte[] png = encode(world, ImageFormat.PNG).imageBytes();

    EncodedImage encoded = ImageEncoder.encode(world, ImageFormat.AUTO, png.length - 1);

    Assertions.assertEquals(ImageFormat.PNG, encoded.resolvedFormat());
    Assertions.assertTrue(
        encoded.imageBytes().length < png.length,
        "The harder compressed PNG is not smaller than the default one.");
  }

  @Test
  @DisplayName("Auto switches to JPEG once no PNG fits the transport budget")
  void autoSwitchesToJpegOutsideTheBudget() throws IOException {
    CapturedFrame world = CaptureFixtures.frame(640, 360, CaptureFixtures.worldScene(640, 360));
    byte[] png = encode(world, ImageFormat.PNG).imageBytes();

    EncodedImage encoded = ImageEncoder.encode(world, ImageFormat.AUTO, UNREACHABLE_BUDGET_BYTES);

    Assertions.assertEquals(ImageFormat.JPEG, encoded.resolvedFormat());
    Assertions.assertTrue(
        encoded.imageBytes().length < png.length,
        "The JPEG fallback is not smaller than the PNG it replaced.");
  }

  @Test
  @DisplayName("Auto keeps the PNG when no budget can be met and the JPEG is no smaller")
  void autoKeepsTheSmallerPngOfAFrameNoFormatFits() throws IOException {
    CapturedFrame menu = CaptureFixtures.frame(640, 360, CaptureFixtures.menuScreen(640, 360));

    EncodedImage encoded = ImageEncoder.encode(menu, ImageFormat.AUTO, 0);

    Assertions.assertEquals(ImageFormat.PNG, encoded.resolvedFormat());
    Assertions.assertArrayEquals(encode(menu, ImageFormat.PNG).imageBytes(), encoded.imageBytes());
  }

  @Test
  @DisplayName("Auto never resolves to a format a response cannot name")
  void autoNeverResolvesToAnUnavailableFormat() throws IOException {
    for (CapturedFrame candidate :
        new CapturedFrame[] {
          this.frame,
          CaptureFixtures.frame(320, 180, CaptureFixtures.menuScreen(320, 180)),
          CaptureFixtures.frame(320, 180, CaptureFixtures.worldScene(320, 180))
        }) {
      for (int budgetBytes : new int[] {0, UNLIMITED_BUDGET_BYTES}) {
        ImageFormat resolved =
            ImageEncoder.encode(candidate, ImageFormat.AUTO, budgetBytes).resolvedFormat();

        Assertions.assertNotEquals(ImageFormat.AUTO, resolved);
        Assertions.assertTrue(resolved.available(), resolved.wireName());
      }
    }
  }
}
