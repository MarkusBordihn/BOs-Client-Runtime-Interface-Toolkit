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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CapturedFrame;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.EncodedImage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.ImageFormat;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

public final class ImageEncoder {

  public static final float JPEG_QUALITY = 0.85f;

  private static final float PNG_MAXIMUM_COMPRESSION = 0.0f;
  private static final int MAXIMUM_COMPRESSION_BUDGET_OVERSHOOT = 2;

  private ImageEncoder() {}

  public static void loadWriters() {
    for (String formatName : List.of("png", "jpeg")) {
      ImageIO.getImageWritersByFormatName(formatName).forEachRemaining(ImageWriter::dispose);
    }
  }

  public static EncodedImage encode(
      CapturedFrame frame, ImageFormat format, int transportBudgetBytes) throws IOException {
    return switch (format) {
      case PNG -> new EncodedImage(ImageFormat.PNG, encodePng(frame));
      case JPEG -> new EncodedImage(ImageFormat.JPEG, encodeJpeg(frame));
      case AUTO -> encodeAuto(frame, transportBudgetBytes);
      case WEBP -> throw new IOException("No WebP encoder is available.");
    };
  }

  private static EncodedImage encodeAuto(CapturedFrame frame, int transportBudgetBytes)
      throws IOException {
    byte[] png = encodePng(frame);
    if (png.length <= transportBudgetBytes) {
      return new EncodedImage(ImageFormat.PNG, png);
    }

    if (canReachBudgetWithMaximumCompression(png.length, transportBudgetBytes)) {
      byte[] compactPng = encodeCompactPng(frame);
      if (compactPng.length < png.length) {
        png = compactPng;
      }

      if (png.length <= transportBudgetBytes) {
        return new EncodedImage(ImageFormat.PNG, png);
      }
    }

    byte[] jpeg = encodeJpeg(frame);
    if (jpeg.length >= png.length) {
      return new EncodedImage(ImageFormat.PNG, png);
    }

    return new EncodedImage(ImageFormat.JPEG, jpeg);
  }

  private static byte[] encodePng(CapturedFrame frame) throws IOException {
    ByteArrayOutputStream encoded = new ByteArrayOutputStream();
    if (!ImageIO.write(bufferedImage(frame, BufferedImage.TYPE_INT_ARGB), "png", encoded)) {
      throw new IOException("No PNG writer is available.");
    }

    return encoded.toByteArray();
  }

  private static byte[] encodeCompactPng(CapturedFrame frame) throws IOException {
    return write(bufferedImage(frame, BufferedImage.TYPE_INT_ARGB), "png", PNG_MAXIMUM_COMPRESSION);
  }

  private static byte[] encodeJpeg(CapturedFrame frame) throws IOException {
    return write(bufferedImage(frame, BufferedImage.TYPE_INT_RGB), "jpeg", JPEG_QUALITY);
  }

  private static boolean canReachBudgetWithMaximumCompression(
      int pngBytes, int transportBudgetBytes) {
    return pngBytes <= (long) transportBudgetBytes * MAXIMUM_COMPRESSION_BUDGET_OVERSHOOT;
  }

  private static byte[] write(BufferedImage image, String formatName, float compressionQuality)
      throws IOException {
    Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
    if (!writers.hasNext()) {
      throw new IOException("No " + formatName.toUpperCase(Locale.ROOT) + " writer is available.");
    }

    ImageWriter writer = writers.next();
    ImageWriteParam parameters = writer.getDefaultWriteParam();
    parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
    String[] compressionTypes = parameters.getCompressionTypes();
    if (compressionTypes != null && parameters.getCompressionType() == null) {
      parameters.setCompressionType(compressionTypes[0]);
    }

    parameters.setCompressionQuality(compressionQuality);

    ByteArrayOutputStream encoded = new ByteArrayOutputStream();
    try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(encoded)) {
      writer.setOutput(stream);
      writer.write(null, new IIOImage(image, null, null), parameters);
    } finally {
      writer.dispose();
    }

    return encoded.toByteArray();
  }

  private static BufferedImage bufferedImage(CapturedFrame frame, int imageType) {
    BufferedImage image = new BufferedImage(frame.width(), frame.height(), imageType);
    image.setRGB(0, 0, frame.width(), frame.height(), frame.argb(), 0, frame.width());
    return image;
  }
}
