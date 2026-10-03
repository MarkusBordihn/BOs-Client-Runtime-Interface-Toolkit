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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

class EvidenceFileReaderTest {

  private static final int MAX_BYTES = 64;
  private static final String RUN_DIRECTORY = "2026-09-18-run-1";
  private static final String RUN_FILE = RUN_DIRECTORY + "/run.json";
  private static final String CONTENT = "{\"runId\":\"run-1\"}";

  @TempDir private Path evidenceDirectory;
  @TempDir private Path outsideDirectory;

  private static ApiErrorCode refusalCodeOf(Executable read) {
    return Assertions.assertThrows(EvidenceReadException.class, read).error().code();
  }

  private EvidenceFileReader reader() throws IOException {
    Files.createDirectories(this.evidenceDirectory.resolve(RUN_DIRECTORY));
    Files.writeString(this.evidenceDirectory.resolve(RUN_FILE), CONTENT);

    return new EvidenceFileReader(this.evidenceDirectory, MAX_BYTES);
  }

  @Test
  @DisplayName("Reads a file of a run below the evidence directory")
  void readsAFileOfARun() throws IOException {
    Assertions.assertArrayEquals(
        CONTENT.getBytes(StandardCharsets.UTF_8), this.reader().read(RUN_FILE));
  }

  @Test
  @DisplayName("Refuses a path leaving the evidence directory")
  void refusesAPathLeavingTheDirectory() throws IOException {
    EvidenceFileReader reader = this.reader();
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        refusalCodeOf(() -> reader.read("../../client_runtime_interface_toolkit.properties")));
  }

  @Test
  @DisplayName("Refuses an absolute path")
  void refusesAnAbsolutePath() throws IOException {
    EvidenceFileReader reader = this.reader();
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        refusalCodeOf(() -> reader.read(this.evidenceDirectory.getRoot().toString())));
  }

  @Test
  @DisplayName("Refuses a symbolic link pointing out of the evidence directory")
  void refusesASymbolicLinkLeavingTheDirectory() throws IOException {
    EvidenceFileReader reader = this.reader();
    Path outsideFile = Files.writeString(this.outsideDirectory.resolve("secret.txt"), CONTENT);
    Path link = this.evidenceDirectory.resolve(RUN_DIRECTORY).resolve("link.txt");
    try {
      Files.createSymbolicLink(link, outsideFile);
    } catch (IOException | UnsupportedOperationException e) {
      Assumptions.abort("This file system refuses symbolic links: " + e.getMessage());
    }

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(() -> reader.read(RUN_DIRECTORY + "/link.txt")));
  }

  @Test
  @DisplayName("Refuses a file that no run wrote")
  void refusesAMissingFile() throws IOException {
    EvidenceFileReader reader = this.reader();
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        refusalCodeOf(() -> reader.read(RUN_DIRECTORY + "/missing.png")));
  }

  @Test
  @DisplayName("Refuses the directory of a run itself")
  void refusesADirectory() throws IOException {
    EvidenceFileReader reader = this.reader();
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS, refusalCodeOf(() -> reader.read(RUN_DIRECTORY)));
  }

  @Test
  @DisplayName("Refuses a file beyond the configured frame size")
  void refusesAFileBeyondTheFrameSize() throws IOException {
    EvidenceFileReader reader = this.reader();
    Files.write(
        this.evidenceDirectory.resolve(RUN_DIRECTORY).resolve("screenshot.png"),
        new byte[MAX_BYTES + 1]);

    Assertions.assertEquals(
        ApiErrorCode.PAYLOAD_TOO_LARGE,
        refusalCodeOf(() -> reader.read(RUN_DIRECTORY + "/screenshot.png")));
  }

  @Test
  @DisplayName("Names the content type of every file a run writes")
  void namesTheContentTypeOfEveryEvidenceFile() {
    Assertions.assertEquals(
        "application/json; charset=utf-8", EvidenceFileReader.contentTypeOf("run.json"));
    Assertions.assertEquals(
        "application/x-ndjson; charset=utf-8", EvidenceFileReader.contentTypeOf("actions.ndjson"));
    Assertions.assertEquals(
        "text/plain; charset=utf-8", EvidenceFileReader.contentTypeOf("client-log-excerpt.txt"));
    Assertions.assertEquals("image/png", EvidenceFileReader.contentTypeOf("run-01-start.png"));
    Assertions.assertEquals(
        EvidenceFileReader.DEFAULT_CONTENT_TYPE, EvidenceFileReader.contentTypeOf("evidence"));
  }
}
