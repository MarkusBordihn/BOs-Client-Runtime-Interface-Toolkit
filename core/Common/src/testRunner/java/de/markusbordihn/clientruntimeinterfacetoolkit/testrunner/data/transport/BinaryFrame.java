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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public record BinaryFrame(
    String frameId, String requestId, String format, long byteCount, byte[] imageBytes) {

  public static final byte[] MAGIC = {'K', 'A', 'W', 'O', 'R', 'R', 'U'};
  public static final int LAYOUT_VERSION = 1;
  public static final int LAYOUT_VERSION_BYTES = 1;
  public static final int HEADER_LENGTH_BYTES = 2;
  public static final int HEADER_PREFIX_BYTES =
      MAGIC.length + LAYOUT_VERSION_BYTES + HEADER_LENGTH_BYTES;

  private static final String HEADER_FRAME_ID = "frameId";
  private static final String HEADER_REQUEST_ID = "id";
  private static final String HEADER_FORMAT = "format";
  private static final String HEADER_BYTE_COUNT = "byteCount";

  public static boolean looksLikeFrame(byte[] frame) {
    if (frame.length < HEADER_PREFIX_BYTES) {
      return false;
    }

    return Arrays.equals(frame, 0, MAGIC.length, MAGIC, 0, MAGIC.length);
  }

  public static BinaryFrame parse(byte[] frame) {
    if (!looksLikeFrame(frame)) {
      throw new IllegalArgumentException(
          "A binary frame of " + frame.length + " bytes does not carry the toolkit layout.");
    }

    int version = frame[MAGIC.length] & 0xFF;
    if (version != LAYOUT_VERSION) {
      throw new IllegalArgumentException(
          "The binary frame uses layout version "
              + version
              + ", this runner reads version "
              + LAYOUT_VERSION
              + ".");
    }

    int headerLength =
        ((frame[MAGIC.length + LAYOUT_VERSION_BYTES] & 0xFF) << 8)
            | (frame[MAGIC.length + LAYOUT_VERSION_BYTES + 1] & 0xFF);
    int imageOffset = HEADER_PREFIX_BYTES + headerLength;
    if (frame.length < imageOffset) {
      throw new IllegalArgumentException(
          "The binary frame announces a "
              + headerLength
              + " byte header but carries only "
              + frame.length
              + " bytes.");
    }

    JsonValue header =
        JsonValue.parse(
            new String(frame, HEADER_PREFIX_BYTES, headerLength, StandardCharsets.UTF_8));

    return new BinaryFrame(
        header.string(HEADER_FRAME_ID),
        header.string(HEADER_REQUEST_ID),
        header.string(HEADER_FORMAT),
        header.integer(HEADER_BYTE_COUNT),
        Arrays.copyOfRange(frame, imageOffset, frame.length));
  }

  @Override
  public String toString() {
    return "BinaryFrame[frameId="
        + this.frameId
        + ", requestId="
        + this.requestId
        + ", format="
        + this.format
        + ", byteCount="
        + this.byteCount
        + ", received="
        + this.imageBytes.length
        + "]";
  }
}
