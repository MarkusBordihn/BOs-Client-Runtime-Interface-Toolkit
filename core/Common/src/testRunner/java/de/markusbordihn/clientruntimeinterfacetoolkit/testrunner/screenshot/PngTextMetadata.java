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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.CRC32;

public final class PngTextMetadata {

  public static final String TEXT_CHUNK_TYPE = "iTXt";

  private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};
  private static final String HEADER_CHUNK_TYPE = "IHDR";
  private static final int LENGTH_FIELD_BYTES = 4;
  private static final int TYPE_FIELD_BYTES = 4;
  private static final int CHUNK_OVERHEAD_BYTES = 12;
  private static final int MAXIMUM_PNG_KEYWORD_LENGTH = 79;
  private static final int TEXT_CHUNK_SEPARATOR_AND_FLAG_BYTES = 5;
  private static final byte UNCOMPRESSED = 0;

  private PngTextMetadata() {}

  public static byte[] withText(byte[] png, Map<String, String> entries) {
    requirePng(png);
    if (!HEADER_CHUNK_TYPE.equals(chunkType(png, SIGNATURE.length))) {
      throw new IllegalArgumentException("A PNG has to start with its IHDR chunk.");
    }

    int headerEnd = SIGNATURE.length + CHUNK_OVERHEAD_BYTES + chunkLength(png, SIGNATURE.length);
    ByteArrayOutputStream output = new ByteArrayOutputStream(png.length + 64 * entries.size());
    output.write(png, 0, headerEnd);
    entries.forEach(
        (keyword, text) -> output.writeBytes(chunk(TEXT_CHUNK_TYPE, textChunkData(keyword, text))));
    output.write(png, headerEnd, png.length - headerEnd);

    return output.toByteArray();
  }

  public static Map<String, String> read(byte[] png) {
    requirePng(png);
    Map<String, String> entries = new LinkedHashMap<>();
    int offset = SIGNATURE.length;
    while (offset + CHUNK_OVERHEAD_BYTES <= png.length) {
      int length = chunkLength(png, offset);
      if (length < 0 || length > png.length - offset - CHUNK_OVERHEAD_BYTES) {
        throw new IllegalArgumentException("The PNG chunk at byte " + offset + " is cut off.");
      }

      if (TEXT_CHUNK_TYPE.equals(chunkType(png, offset))) {
        readText(png, offset + LENGTH_FIELD_BYTES + TYPE_FIELD_BYTES, length, entries);
      }
      offset += CHUNK_OVERHEAD_BYTES + length;
    }

    return entries;
  }

  private static void requirePng(byte[] png) {
    if (png.length < SIGNATURE.length + CHUNK_OVERHEAD_BYTES
        || !Arrays.equals(png, 0, SIGNATURE.length, SIGNATURE, 0, SIGNATURE.length)) {
      throw new IllegalArgumentException("The image bytes are no PNG.");
    }
  }

  private static int chunkLength(byte[] png, int offset) {
    return ByteBuffer.wrap(png, offset, LENGTH_FIELD_BYTES).getInt();
  }

  private static String chunkType(byte[] png, int offset) {
    return new String(
        png, offset + LENGTH_FIELD_BYTES, TYPE_FIELD_BYTES, StandardCharsets.US_ASCII);
  }

  private static boolean isPngKeyword(String keyword) {
    return !keyword.isEmpty()
        && keyword.length() <= MAXIMUM_PNG_KEYWORD_LENGTH
        && keyword.equals(keyword.strip())
        && !keyword.contains("  ")
        && keyword.chars().allMatch(character -> character >= ' ' && character <= '~');
  }

  private static byte[] textChunkData(String keyword, String text) {
    if (!isPngKeyword(keyword)) {
      throw new IllegalArgumentException("The PNG text keyword " + keyword + " is not valid.");
    }

    byte[] keywordBytes = keyword.getBytes(StandardCharsets.ISO_8859_1);
    byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
    return ByteBuffer.allocate(
            keywordBytes.length + TEXT_CHUNK_SEPARATOR_AND_FLAG_BYTES + textBytes.length)
        .put(keywordBytes)
        .put((byte) 0)
        .put(UNCOMPRESSED)
        .put(UNCOMPRESSED)
        .put((byte) 0)
        .put((byte) 0)
        .put(textBytes)
        .array();
  }

  private static byte[] chunk(String type, byte[] data) {
    byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
    CRC32 checksum = new CRC32();
    checksum.update(typeBytes);
    checksum.update(data);

    return ByteBuffer.allocate(CHUNK_OVERHEAD_BYTES + data.length)
        .putInt(data.length)
        .put(typeBytes)
        .put(data)
        .putInt((int) checksum.getValue())
        .array();
  }

  private static void readText(byte[] png, int start, int length, Map<String, String> entries) {
    int end = start + length;
    int keywordEnd = indexOfZero(png, start, end);
    if (keywordEnd < 0 || keywordEnd + 2 >= end || png[keywordEnd + 1] != UNCOMPRESSED) {
      return;
    }

    int languageEnd = indexOfZero(png, keywordEnd + 3, end);
    if (languageEnd < 0) {
      return;
    }

    int translatedKeywordEnd = indexOfZero(png, languageEnd + 1, end);
    if (translatedKeywordEnd < 0) {
      return;
    }

    entries.put(
        new String(png, start, keywordEnd - start, StandardCharsets.ISO_8859_1),
        new String(
            png, translatedKeywordEnd + 1, end - translatedKeywordEnd - 1, StandardCharsets.UTF_8));
  }

  private static int indexOfZero(byte[] png, int from, int end) {
    for (int i = from; i < end; i++) {
      if (png[i] == 0) {
        return i;
      }
    }

    return -1;
  }
}
