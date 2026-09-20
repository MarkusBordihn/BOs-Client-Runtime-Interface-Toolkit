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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CaptureFileWriterTest {

  private static final String URL_PREFIX = "/api/v1/evidence/";
  private static final int KEEP_RUNS = 3;

  @TempDir private Path gameDirectory;

  private Path evidenceDirectory;
  private EvidenceWriter evidenceWriter;
  private CaptureFileWriter captureFileWriter;

  private static List<String> fileNames(Path directory) throws IOException {
    try (Stream<Path> entries = Files.list(directory)) {
      List<String> names =
          new ArrayList<>(entries.map(entry -> entry.getFileName().toString()).toList());
      names.sort(String::compareTo);

      return names;
    }
  }

  @BeforeEach
  void createWriter() throws IOException {
    this.evidenceDirectory =
        Files.createDirectories(
            this.gameDirectory
                .resolve("config")
                .resolve("client_runtime_interface_toolkit")
                .resolve(EvidenceWriter.DIRECTORY_NAME));
    this.evidenceWriter =
        new EvidenceWriter(this.evidenceDirectory, this.gameDirectory, null, KEEP_RUNS);
    this.captureFileWriter = new CaptureFileWriter(this.evidenceWriter, URL_PREFIX);
  }

  @AfterEach
  void stopWriter() {
    this.evidenceWriter.stop();
  }

  @Test
  @DisplayName("A capture is stored below the evidence directory and answers with path and url")
  void captureIsStoredBelowTheEvidenceDirectory() throws IOException {
    byte[] image = {1, 2, 3};

    CaptureFile file = this.captureFileWriter.write("png", image);

    List<String> captures = fileNames(this.evidenceWriter.capturesDirectory());
    Assertions.assertEquals(1, captures.size());
    Assertions.assertArrayEquals(
        image,
        Files.readAllBytes(this.evidenceWriter.capturesDirectory().resolve(captures.get(0))));
    Assertions.assertEquals(
        "config/client_runtime_interface_toolkit/evidence/captures/" + captures.get(0),
        file.gameDirectoryPath());
    Assertions.assertEquals(
        URL_PREFIX + EvidenceWriter.CAPTURES_DIRECTORY_NAME + "/" + captures.get(0), file.url());
  }

  @Test
  @DisplayName("The extension of the request decides the file name")
  void extensionOfTheRequestDecidesTheFileName() throws IOException {
    CaptureFile file = this.captureFileWriter.write("jpeg", new byte[] {1});

    Assertions.assertTrue(file.gameDirectoryPath().endsWith(".jpeg"), file.gameDirectoryPath());
  }

  @Test
  @DisplayName("Captures of the same second keep their order in the file name")
  void capturesOfTheSameSecondKeepTheirOrder() throws IOException {
    List<String> written = new ArrayList<>();
    for (int capture = 0; capture < 3; capture++) {
      written.add(this.captureFileWriter.write("png", new byte[] {(byte) capture}).url());
    }

    Assertions.assertEquals(written, written.stream().sorted().toList());
  }

  @Test
  @DisplayName("Only the newest captures are kept")
  void onlyTheNewestCapturesAreKept() throws IOException {
    for (int capture = 0; capture < CaptureFileWriter.KEEP_FILES + 5; capture++) {
      this.captureFileWriter.write("png", new byte[] {1});
    }

    Assertions.assertEquals(
        CaptureFileWriter.KEEP_FILES, fileNames(this.evidenceWriter.capturesDirectory()).size());
  }

  @Test
  @DisplayName("A capture outside the game directory is reported by its file name alone")
  void captureOutsideTheGameDirectoryIsReportedByItsFileName() throws IOException {
    EvidenceWriter withoutGameDirectory =
        new EvidenceWriter(this.evidenceDirectory, null, null, KEEP_RUNS);
    try {
      CaptureFile file =
          new CaptureFileWriter(withoutGameDirectory, URL_PREFIX).write("png", new byte[] {1});

      Assertions.assertFalse(file.gameDirectoryPath().contains("/"), file.gameDirectoryPath());
      Assertions.assertTrue(file.url().startsWith(URL_PREFIX), file.url());
    } finally {
      withoutGameDirectory.stop();
    }
  }
}
