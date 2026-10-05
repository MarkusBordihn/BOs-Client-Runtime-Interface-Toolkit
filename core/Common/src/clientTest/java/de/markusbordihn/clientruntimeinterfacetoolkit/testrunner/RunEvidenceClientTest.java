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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RunCheckpointResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.screenshot.ScreenshotFiles;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class RunEvidenceClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String EVIDENCE_NOTICE_PREFIX = "Evidence bundle: ";
  private static final String SCREEN_NOTICE_PREFIX = ", open screen ";

  private static void deleteDirectory(Path directory) throws IOException {
    try (Stream<Path> paths = Files.walk(directory)) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  @Test
  @DisplayName("The extension records every test as an evidence run of its own")
  void everyTestRunsInsideAnEvidenceRun() {
    RunCheckpointResult checkpoint =
        CLIENT.api().run().checkpoint(Parameters.of("name", "inside the test"));

    Assertions.assertFalse(checkpoint.runId().isBlank(), checkpoint.toString());
  }

  @Test
  @DisplayName("A failed test copies its evidence bundle next to the screenshots")
  void failedTestCopiesItsEvidenceBundle() throws IOException {
    Optional<String> notice =
        CLIENT.runEvidence().end(Optional.of(new AssertionError("Deliberate failure")));

    String evidenceNotice = notice.orElseThrow();
    Assertions.assertTrue(evidenceNotice.startsWith(EVIDENCE_NOTICE_PREFIX), evidenceNotice);
    Path copy =
        Path.of(
            evidenceNotice.substring(
                EVIDENCE_NOTICE_PREFIX.length(), evidenceNotice.indexOf(SCREEN_NOTICE_PREFIX)));
    try {
      Assertions.assertEquals(
          new ScreenshotFiles(ScreenshotFiles.defaultDirectory())
              .evidenceFolderOf(CLIENT.currentTest()),
          copy);
      Assertions.assertTrue(
          Files.isRegularFile(copy.resolve(EvidenceWriter.FILE_RUN)), copy.toString());
    } finally {
      deleteDirectory(copy);
    }
  }
}
