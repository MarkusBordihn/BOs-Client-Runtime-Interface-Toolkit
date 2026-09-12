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
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class BinaryFrameWriter {

  public static final byte[] MAGIC = {'K', 'A', 'W', 'O', 'R', 'R', 'U'};
  public static final int LAYOUT_VERSION = 1;
  public static final int LAYOUT_VERSION_BYTES = 1;
  public static final int HEADER_LENGTH_BYTES = 2;
  public static final int HEADER_PREFIX_BYTES =
      MAGIC.length + LAYOUT_VERSION_BYTES + HEADER_LENGTH_BYTES;
  public static final int MAXIMUM_HEADER_BYTES = 0xFFFF;

  private BinaryFrameWriter() {}

  public static byte[] frame(
      String frameId, String requestId, ImageFormat format, byte[] imageBytes) {
    JsonObject header = new JsonObject();
    header.addProperty("frameId", frameId);
    header.addProperty("id", requestId);
    header.addProperty("format", format.wireName());
    header.addProperty("byteCount", imageBytes.length);

    byte[] headerBytes = header.toString().getBytes(StandardCharsets.UTF_8);
    if (headerBytes.length > MAXIMUM_HEADER_BYTES) {
      throw new IllegalArgumentException("Header exceeds " + MAXIMUM_HEADER_BYTES + " bytes.");
    }

    return ByteBuffer.allocate(HEADER_PREFIX_BYTES + headerBytes.length + imageBytes.length)
        .put(MAGIC)
        .put((byte) LAYOUT_VERSION)
        .putShort((short) headerBytes.length)
        .put(headerBytes)
        .put(imageBytes)
        .array();
  }
}
