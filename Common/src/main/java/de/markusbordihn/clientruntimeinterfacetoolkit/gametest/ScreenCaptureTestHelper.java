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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.BinaryFrameWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.ImageEncoder;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.ScreenSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import javax.imageio.ImageIO;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ScreenCaptureTestHelper {

  private static final int FRAME_WIDTH = 128;
  private static final int FRAME_HEIGHT = 72;
  private static final int TILE_SIZE = 16;
  private static final long TEXTURE_SEED = 11L;
  private static final String FRAME_ID = "gametest-frame";
  private static final String REQUEST_ID = "gametest-request";
  private static final int UNLIMITED_BUDGET_BYTES = Integer.MAX_VALUE;
  private static final int EXHAUSTED_BUDGET_BYTES = 0;

  private ScreenCaptureTestHelper() {}

  private static EncodedImage encode(CapturedFrame frame, ImageFormat format) throws IOException {
    return ImageEncoder.encode(frame, format, UNLIMITED_BUDGET_BYTES);
  }

  private static CapturedFrame frameOf(int[] argb) {
    return new CapturedFrame(
        FRAME_WIDTH,
        FRAME_HEIGHT,
        argb,
        new WindowSnapshot(
            FRAME_WIDTH, FRAME_HEIGHT, 1, FRAME_WIDTH, FRAME_HEIGHT, true, false, false),
        ScreenSnapshot.CLOSED);
  }

  private static CapturedFrame frame() {
    int[] argb = new int[FRAME_WIDTH * FRAME_HEIGHT];
    for (int y = 0; y < FRAME_HEIGHT; y++) {
      for (int x = 0; x < FRAME_WIDTH; x++) {
        argb[y * FRAME_WIDTH + x] = 0xFF000000 | x * 2 << 16 | y * 3 << 8 | (x + y) % 256;
      }
    }

    return frameOf(argb);
  }

  private static CapturedFrame menuFrame() {
    int[] argb = new int[FRAME_WIDTH * FRAME_HEIGHT];
    Arrays.fill(argb, 0xFF2B2B2B);
    for (int y = FRAME_HEIGHT / 4; y < FRAME_HEIGHT - FRAME_HEIGHT / 4; y++) {
      for (int x = FRAME_WIDTH / 4; x < FRAME_WIDTH - FRAME_WIDTH / 4; x++) {
        argb[y * FRAME_WIDTH + x] = 0xFFC6C6C6;
      }
    }

    return frameOf(argb);
  }

  private static CapturedFrame worldFrame() {
    int[] texture = new int[TILE_SIZE * TILE_SIZE];
    Random random = new Random(TEXTURE_SEED);
    for (int index = 0; index < texture.length; index++) {
      int green = 90 + random.nextInt(60);
      texture[index] = 0xFF000000 | green / 2 << 16 | green << 8 | green / 3;
    }

    int[] argb = new int[FRAME_WIDTH * FRAME_HEIGHT];
    int horizon = FRAME_HEIGHT / 3;
    for (int y = 0; y < FRAME_HEIGHT; y++) {
      for (int x = 0; x < FRAME_WIDTH; x++) {
        if (y < horizon) {
          int blue = 150 + y * 80 / horizon;
          argb[y * FRAME_WIDTH + x] = 0xFF000000 | blue / 2 << 16 | blue * 3 / 4 << 8 | blue;
          continue;
        }

        int shade = 70 + (x / TILE_SIZE * 37 + y / TILE_SIZE * 53) % 30;
        argb[y * FRAME_WIDTH + x] =
            shaded(texture[y % TILE_SIZE * TILE_SIZE + x % TILE_SIZE], shade);
      }
    }

    return frameOf(argb);
  }

  private static int shaded(int argb, int percent) {
    return 0xFF000000
        | (argb >> 16 & 0xFF) * percent / 100 << 16
        | (argb >> 8 & 0xFF) * percent / 100 << 8
        | (argb & 0xFF) * percent / 100;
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
        EncodedImage encoded = encode(frame, format);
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

  public static void autoFollowsTheTransportBudget(GameTestHelper helper) {
    try {
      CapturedFrame world = worldFrame();
      byte[] png = encode(world, ImageFormat.PNG).imageBytes();

      EncodedImage insideTheBudget = ImageEncoder.encode(world, ImageFormat.AUTO, png.length);
      GameTestHelpers.assertEquals(
          helper,
          "A frame that fits the transport was not kept lossless!",
          ImageFormat.PNG,
          insideTheBudget.resolvedFormat());
      assertDecodesBack(helper, world, ImageFormat.PNG, insideTheBudget.imageBytes());

      EncodedImage outsideTheBudget = ImageEncoder.encode(world, ImageFormat.AUTO, png.length - 1);
      GameTestHelpers.assertTrue(
          helper,
          "A frame that outgrew the transport was not compressed any further!",
          outsideTheBudget.imageBytes().length < png.length);
      assertDecodesBack(
          helper, world, outsideTheBudget.resolvedFormat(), outsideTheBudget.imageBytes());

      EncodedImage beyondEveryBudget =
          ImageEncoder.encode(world, ImageFormat.AUTO, EXHAUSTED_BUDGET_BYTES);
      GameTestHelpers.assertEquals(
          helper,
          "A frame that no PNG can fit was not compressed as a JPEG!",
          ImageFormat.JPEG,
          beyondEveryBudget.resolvedFormat());
      GameTestHelpers.assertTrue(
          helper,
          "The JPEG of an oversized frame is not smaller than its PNG!",
          beyondEveryBudget.imageBytes().length < png.length);
    } catch (IOException e) {
      helper.fail("The two pass encoder failed: " + e.getMessage());
    }

    helper.succeed();
  }

  public static void autoNeverCostsMoreThanThePng(GameTestHelper helper) {
    for (CapturedFrame candidate : new CapturedFrame[] {frame(), menuFrame(), worldFrame()}) {
      try {
        EncodedImage encoded =
            ImageEncoder.encode(candidate, ImageFormat.AUTO, EXHAUSTED_BUDGET_BYTES);
        GameTestHelpers.assertTrue(
            helper,
            "Format auto leaked onto the wire!",
            encoded.resolvedFormat() != ImageFormat.AUTO && encoded.resolvedFormat().available());
        GameTestHelpers.assertTrue(
            helper,
            "The auto encoder returned more bytes than a plain PNG!",
            encoded.imageBytes().length <= encode(candidate, ImageFormat.PNG).imageBytes().length);
        assertDecodesBack(helper, candidate, encoded.resolvedFormat(), encoded.imageBytes());
      } catch (IOException e) {
        helper.fail("The two pass encoder failed: " + e.getMessage());
      }
    }

    helper.succeed();
  }

  public static void unavailableFormatsStayUnavailable(GameTestHelper helper) {
    CapturedFrame frame = frame();
    for (ImageFormat format : ImageFormat.values()) {
      if (format.available()) {
        continue;
      }

      try {
        encode(frame, format);
        helper.fail("Format " + format.wireName() + " encoded although it reports no encoder!");
      } catch (IOException expected) {
        GameTestHelpers.assertNotNull(
            helper,
            "Unavailable format " + format.wireName() + " failed without a reason!",
            expected.getMessage());
      }
    }

    helper.succeed();
  }

  public static void binaryFrameCarriesTheEncodedImage(GameTestHelper helper) {
    CapturedFrame frame = frame();
    byte[] imageBytes;
    try {
      imageBytes = encode(frame, ImageFormat.PNG).imageBytes();
    } catch (IOException e) {
      helper.fail("Encoding the binary frame payload failed: " + e.getMessage());
      return;
    }

    byte[] binaryFrame = BinaryFrameWriter.frame(FRAME_ID, REQUEST_ID, ImageFormat.PNG, imageBytes);
    int headerLength =
        (binaryFrame[BinaryFrameWriter.HEADER_PREFIX_BYTES - 2] & 0xFF) << 8
            | binaryFrame[BinaryFrameWriter.HEADER_PREFIX_BYTES - 1] & 0xFF;
    JsonObject header =
        JsonParser.parseString(
                new String(
                    binaryFrame,
                    BinaryFrameWriter.HEADER_PREFIX_BYTES,
                    headerLength,
                    StandardCharsets.UTF_8))
            .getAsJsonObject();

    GameTestHelpers.assertEquals(
        helper, "Frame id is wrong on the wire!", FRAME_ID, header.get("frameId").getAsString());
    GameTestHelpers.assertEquals(
        helper, "Request id is wrong on the wire!", REQUEST_ID, header.get("id").getAsString());
    GameTestHelpers.assertEquals(
        helper,
        "Format is wrong on the wire!",
        ImageFormat.PNG.wireName(),
        header.get("format").getAsString());
    GameTestHelpers.assertEquals(
        helper,
        "Byte count is wrong on the wire!",
        imageBytes.length,
        header.get("byteCount").getAsInt());
    GameTestHelpers.assertEquals(
        helper,
        "Binary frame length is wrong!",
        BinaryFrameWriter.HEADER_PREFIX_BYTES + headerLength + imageBytes.length,
        binaryFrame.length);

    helper.succeed();
  }
}
