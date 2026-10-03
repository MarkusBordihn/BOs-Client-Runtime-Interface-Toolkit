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

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PngTextMetadataTest {

  private static final int PNG_SIGNATURE_BYTES = 8;
  private static final Map<String, String> ENTRIES = entries();

  private static Map<String, String> entries() {
    Map<String, String> entries = new LinkedHashMap<>();
    entries.put(ScreenshotMetadata.KEY_TITLE, "Easy NPC config-ui - opensDialog - Läuft");
    entries.put(ScreenshotMetadata.KEY_SUITE, "Easy NPC config-ui");
    entries.put(ScreenshotMetadata.KEY_SEQUENCE, "42");

    return entries;
  }

  private static byte[] png() throws IOException {
    BufferedImage image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(0, 0, 0xffff0000);
    image.setRGB(2, 1, 0x8000ff00);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    ImageIO.write(image, "png", output);

    return output.toByteArray();
  }

  private static List<Chunk> chunks(byte[] png) {
    List<Chunk> chunks = new ArrayList<>();
    ByteBuffer buffer = ByteBuffer.wrap(png, PNG_SIGNATURE_BYTES, png.length - PNG_SIGNATURE_BYTES);
    while (buffer.hasRemaining()) {
      byte[] data = new byte[buffer.getInt()];
      byte[] type = new byte[4];
      buffer.get(type).get(data);
      chunks.add(
          new Chunk(new String(type, StandardCharsets.US_ASCII), type, data, buffer.getInt()));
    }

    return chunks;
  }

  private static byte[] imageData(byte[] png) throws IOException {
    ByteArrayOutputStream imageData = new ByteArrayOutputStream();
    for (Chunk chunk : chunks(png)) {
      if (chunk.name().equals("IDAT")) {
        imageData.write(chunk.data());
      }
    }

    return imageData.toByteArray();
  }

  @Test
  @DisplayName("Written text entries read back in order")
  void writtenEntriesReadBack() throws IOException {
    Assertions.assertEquals(
        ENTRIES, PngTextMetadata.read(PngTextMetadata.withText(png(), ENTRIES)));
  }

  @Test
  @DisplayName("The text chunks follow the header and every chunk keeps a valid checksum")
  void everyChunkKeepsAValidChecksum() throws IOException {
    List<Chunk> chunks = chunks(PngTextMetadata.withText(png(), ENTRIES));

    Assertions.assertEquals("IHDR", chunks.get(0).name());
    Assertions.assertEquals(
        List.of(
            PngTextMetadata.TEXT_CHUNK_TYPE,
            PngTextMetadata.TEXT_CHUNK_TYPE,
            PngTextMetadata.TEXT_CHUNK_TYPE),
        chunks.subList(1, 4).stream().map(Chunk::name).toList());
    for (Chunk chunk : chunks) {
      CRC32 checksum = new CRC32();
      checksum.update(chunk.type());
      checksum.update(chunk.data());
      Assertions.assertEquals((int) checksum.getValue(), chunk.checksum(), chunk.name());
    }
  }

  @Test
  @DisplayName("The image data and the decoded pixels stay unchanged")
  void imageDataStaysUnchanged() throws IOException {
    byte[] original = png();
    byte[] tagged = PngTextMetadata.withText(original, ENTRIES);

    Assertions.assertArrayEquals(imageData(original), imageData(tagged));
    BufferedImage expected = ImageIO.read(new ByteArrayInputStream(original));
    BufferedImage actual = ImageIO.read(new ByteArrayInputStream(tagged));
    Assertions.assertArrayEquals(
        expected.getRGB(0, 0, 3, 2, null, 0, 3), actual.getRGB(0, 0, 3, 2, null, 0, 3));
  }

  @Test
  @DisplayName("A keyword outside the PNG rules is refused")
  void invalidKeywordsAreRefused() throws IOException {
    byte[] png = png();

    for (String keyword : List.of("", " leading", "double  space", "x".repeat(80), "Läuft")) {
      Assertions.assertThrows(
          IllegalArgumentException.class,
          () -> PngTextMetadata.withText(png, Map.of(keyword, "text")),
          keyword);
    }
  }

  @Test
  @DisplayName("Bytes that are no PNG are refused")
  void nonPngBytesAreRefused() {
    byte[] jpeg = new byte[32];
    Arrays.fill(jpeg, (byte) 0xff);

    Assertions.assertThrows(
        IllegalArgumentException.class, () -> PngTextMetadata.withText(jpeg, ENTRIES));
  }

  private record Chunk(String name, byte[] type, byte[] data, int checksum) {}
}
