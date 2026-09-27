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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImageEncoderBenchmark {

  private static final int WARMUP_ROUNDS = 3;
  private static final int MEASURED_ROUNDS = 10;
  private static final String RUN_ARTIFACTS_DIRECTORY = ".client_runtime_interface_toolkit";

  private static EncodedImage encode(CapturedFrame frame, ImageFormat format) throws IOException {
    return ImageEncoder.encode(frame, format, ScreenshotService.BASE64_IMAGE_BUDGET_BYTES);
  }

  private static long encodeNanos(CapturedFrame frame, ImageFormat format) throws IOException {
    for (int round = 0; round < WARMUP_ROUNDS; round++) {
      encode(frame, format);
    }

    long startedAtNanos = System.nanoTime();
    for (int round = 0; round < MEASURED_ROUNDS; round++) {
      encode(frame, format);
    }

    return (System.nanoTime() - startedAtNanos) / MEASURED_ROUNDS;
  }

  private static void assertDecodesBack(CapturedFrame frame, ImageFormat format, byte[] imageBytes)
      throws IOException {
    BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(imageBytes));
    Assertions.assertNotNull(decoded, format.wireName());
    Assertions.assertEquals(frame.width(), decoded.getWidth(), format.wireName());
    Assertions.assertEquals(frame.height(), decoded.getHeight(), format.wireName());
    if (!format.lossless()) {
      return;
    }

    for (int y = 0; y < frame.height(); y++) {
      for (int x = 0; x < frame.width(); x++) {
        Assertions.assertEquals(
            frame.argb()[y * frame.width() + x],
            decoded.getRGB(x, y),
            format.wireName() + " pixel " + x + "," + y);
      }
    }
  }

  private static void measure(String label, CapturedFrame frame) throws IOException {
    long referenceBytes = 0L;
    for (ImageFormat format : ImageFormat.values()) {
      if (!format.available()) {
        System.out.printf("%-20s %-6s %-6s no encoder%n", label, format.wireName(), "-");
        continue;
      }

      EncodedImage encoded = encode(frame, format);
      assertDecodesBack(frame, encoded.resolvedFormat(), encoded.imageBytes());
      if (referenceBytes == 0L) {
        referenceBytes = encoded.imageBytes().length;
      }

      System.out.printf(
          "%-20s %-6s %-6s %9d bytes %7.1f%% %7.2f ms%n",
          label,
          format.wireName(),
          encoded.resolvedFormat().wireName(),
          encoded.imageBytes().length,
          100.0 * encoded.imageBytes().length / referenceBytes,
          encodeNanos(frame, format) / (double) TimeUnit.MILLISECONDS.toNanos(1L));
    }
  }

  private static CapturedFrame readFrame(Path frameFile) throws IOException {
    BufferedImage image = ImageIO.read(frameFile.toFile());
    Assertions.assertNotNull(image, frameFile.toString());

    int width = image.getWidth();
    int height = image.getHeight();
    int[] argb = new int[width * height];
    image.getRGB(0, 0, width, height, argb, 0, width);
    return CaptureFixtures.frame(width, height, argb);
  }

  @Test
  @DisplayName("Every available format decodes back and its size and encode time are printed")
  void measureEveryAvailableFormat() throws IOException {
    System.out.printf(
        "%-20s %-6s %-6s %15s %8s %10s%n",
        "frame", "requested", "encoded", "size", "vs png", "encode");
    measure("menu 960x540", CaptureFixtures.frame(960, 540, CaptureFixtures.menuScreen(960, 540)));
    measure(
        "menu 1920x1080",
        CaptureFixtures.frame(1920, 1080, CaptureFixtures.menuScreen(1920, 1080)));
    measure("world 960x540", CaptureFixtures.frame(960, 540, CaptureFixtures.worldScene(960, 540)));
    measure(
        "world 1920x1080",
        CaptureFixtures.frame(1920, 1080, CaptureFixtures.worldScene(1920, 1080)));
    measure("gradient 1920x1080", CaptureFixtures.frame(1920, 1080));
  }

  @Test
  @DisplayName("The frames the client tests captured are measured when they are present")
  void measureTheCapturedClientFrames() throws IOException {
    Path artifactsRoot =
        Path.of(System.getProperty("user.dir")).getParent().resolve(RUN_ARTIFACTS_DIRECTORY);
    List<Path> directories = List.of();
    if (Files.isDirectory(artifactsRoot)) {
      try (Stream<Path> runs = Files.list(artifactsRoot)) {
        directories =
            runs.map(run -> run.resolve("screenshots")).filter(Files::isDirectory).toList();
      }
    }

    if (directories.isEmpty()) {
      System.out.println(artifactsRoot + " holds no screenshots, run clientScenarioTest first");
      return;
    }

    System.out.printf(
        "%-20s %-6s %-6s %15s %8s %10s%n",
        "frame", "requested", "encoded", "size", "vs png", "encode");
    for (Path directory : directories) {
      String run = directory.getParent().getFileName().toString();
      try (Stream<Path> frames = Files.list(directory)) {
        for (Path frameFile : frames.filter(file -> file.toString().endsWith(".png")).toList()) {
          CapturedFrame frame = readFrame(frameFile);
          measure(
              run
                  + " "
                  + frameFile.getFileName().toString().replace(".png", "")
                  + " "
                  + frame.width()
                  + "x"
                  + frame.height(),
              frame);
        }
      }
    }
  }
}
