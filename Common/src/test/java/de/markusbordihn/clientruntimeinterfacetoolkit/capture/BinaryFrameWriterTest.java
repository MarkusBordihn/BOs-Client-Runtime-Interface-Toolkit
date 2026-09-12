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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BinaryFrameWriterTest {

  private static final byte[] IMAGE_BYTES = {1, 2, 3, 4, 5};

  private final byte[] frame = BinaryFrameWriter.frame("f1", "r1", ImageFormat.PNG, IMAGE_BYTES);

  private int headerLength() {
    return ByteBuffer.wrap(this.frame).getShort(BinaryFrameWriter.MAGIC.length + 1) & 0xFFFF;
  }

  private JsonObject header() {
    return JsonParser.parseString(
            new String(
                this.frame,
                BinaryFrameWriter.HEADER_PREFIX_BYTES,
                this.headerLength(),
                StandardCharsets.UTF_8))
        .getAsJsonObject();
  }

  @Test
  @DisplayName("A frame opens with the magic and the layout version")
  void frameOpensWithMagicAndVersion() {
    Assertions.assertArrayEquals(
        BinaryFrameWriter.MAGIC, Arrays.copyOf(this.frame, BinaryFrameWriter.MAGIC.length));
    Assertions.assertEquals(
        BinaryFrameWriter.LAYOUT_VERSION, this.frame[BinaryFrameWriter.MAGIC.length]);
  }

  @Test
  @DisplayName("The header describes the frame, the request and the image")
  void headerDescribesFrameRequestAndImage() {
    JsonObject header = this.header();

    Assertions.assertEquals("f1", header.get("frameId").getAsString());
    Assertions.assertEquals("r1", header.get("id").getAsString());
    Assertions.assertEquals(ImageFormat.PNG.wireName(), header.get("format").getAsString());
    Assertions.assertEquals(IMAGE_BYTES.length, header.get("byteCount").getAsInt());
  }

  @Test
  @DisplayName("The image bytes follow the header unchanged")
  void imageBytesFollowTheHeader() {
    int imageOffset = BinaryFrameWriter.HEADER_PREFIX_BYTES + this.headerLength();

    Assertions.assertEquals(imageOffset + IMAGE_BYTES.length, this.frame.length);
    Assertions.assertArrayEquals(
        IMAGE_BYTES, Arrays.copyOfRange(this.frame, imageOffset, this.frame.length));
  }

  @Test
  @DisplayName("A header beyond the length prefix is refused instead of being truncated")
  void oversizedHeaderIsRefused() {
    String frameId = "f".repeat(0xFFFF);

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> BinaryFrameWriter.frame(frameId, "r1", ImageFormat.PNG, IMAGE_BYTES));
  }
}
