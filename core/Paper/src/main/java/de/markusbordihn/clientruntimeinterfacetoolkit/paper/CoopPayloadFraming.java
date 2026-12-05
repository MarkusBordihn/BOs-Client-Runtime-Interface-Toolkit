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

package de.markusbordihn.clientruntimeinterfacetoolkit.paper;

import de.markusbordihn.clientruntimeinterfacetoolkit.coop.CoopProtocol;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;

// Every loader frames like FriendlyByteBuf.writeByteArray: a VarInt length, then the payload.
public final class CoopPayloadFraming {

  private static final int VAR_INT_MAXIMUM_BYTES = 5;
  private static final int SEGMENT_BITS = 0x7F;
  private static final int CONTINUE_BIT = 0x80;

  private CoopPayloadFraming() {}

  public static byte[] frame(byte[] payload) {
    ByteArrayOutputStream framed =
        new ByteArrayOutputStream(payload.length + VAR_INT_MAXIMUM_BYTES);
    int remaining = payload.length;
    while ((remaining & ~SEGMENT_BITS) != 0) {
      framed.write((remaining & SEGMENT_BITS) | CONTINUE_BIT);
      remaining >>>= 7;
    }
    framed.write(remaining);
    framed.writeBytes(payload);
    return framed.toByteArray();
  }

  public static byte[] unframe(byte[] message) {
    int length = 0;
    int position = 0;
    while (true) {
      if (position >= message.length || position >= VAR_INT_MAXIMUM_BYTES) {
        throw new IllegalArgumentException("The payload length is cut off.");
      }
      int current = message[position];
      length |= (current & SEGMENT_BITS) << (7 * position);
      position++;
      if ((current & CONTINUE_BIT) == 0) {
        break;
      }
    }

    if (length <= 0 || length > CoopProtocol.MAX_PAYLOAD_BYTES) {
      throw new IllegalArgumentException(
          "A payload of " + length + " bytes is outside 1 to " + CoopProtocol.MAX_PAYLOAD_BYTES);
    }
    int carriedBytes = message.length - position;
    if (length != carriedBytes) {
      throw new IllegalArgumentException(
          "The payload announces " + length + " bytes and carries " + carriedBytes);
    }

    return Arrays.copyOfRange(message, position, message.length);
  }
}
