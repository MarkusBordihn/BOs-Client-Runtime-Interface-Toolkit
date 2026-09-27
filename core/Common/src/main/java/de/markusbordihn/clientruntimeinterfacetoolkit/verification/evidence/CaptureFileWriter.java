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

import de.markusbordihn.clientruntimeinterfacetoolkit.Constants;
import de.markusbordihn.clientruntimeinterfacetoolkit.capture.CaptureFileSink;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class CaptureFileWriter implements CaptureFileSink {

  public static final int KEEP_FILES = 200;

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private final EvidenceWriter evidenceWriter;
  private final String urlPrefix;
  private final AtomicLong sequence = new AtomicLong();

  public CaptureFileWriter(EvidenceWriter evidenceWriter, String urlPrefix) {
    this.evidenceWriter = Objects.requireNonNull(evidenceWriter, "evidenceWriter");
    this.urlPrefix = Objects.requireNonNull(urlPrefix, "urlPrefix");
  }

  @Override
  public CaptureFile write(String extension, byte[] image) throws IOException {
    Path directory = this.evidenceWriter.capturesDirectory();
    Files.createDirectories(directory);

    String fileName =
        EvidenceFileName.capture(Instant.now(), this.sequence.incrementAndGet(), extension);
    Files.write(directory.resolve(fileName), image);
    this.trim(directory);

    return new CaptureFile(
        this.evidenceWriter.reportedPath(directory.resolve(fileName)),
        this.urlPrefix + EvidenceWriter.CAPTURES_DIRECTORY_NAME + "/" + fileName);
  }

  private void trim(Path directory) {
    List<Path> captures;
    try (Stream<Path> entries = Files.list(directory)) {
      captures =
          entries
              .filter(Files::isRegularFile)
              .sorted(Comparator.comparing(file -> file.getFileName().toString()))
              .toList();
    } catch (IOException listFailure) {
      log.warn("Could not list the capture directory {}.", directory, listFailure);
      return;
    }

    for (int i = 0; i < captures.size() - KEEP_FILES; i++) {
      try {
        Files.delete(captures.get(i));
      } catch (IOException removeFailure) {
        log.warn("Could not remove the capture {}.", captures.get(i), removeFailure);
      }
    }
  }
}
