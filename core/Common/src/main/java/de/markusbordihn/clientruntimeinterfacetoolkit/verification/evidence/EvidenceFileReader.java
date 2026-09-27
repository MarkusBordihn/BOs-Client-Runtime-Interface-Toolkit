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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class EvidenceFileReader {

  public static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

  private static final Map<String, String> CONTENT_TYPES =
      Map.of(
          "json", "application/json; charset=utf-8",
          "ndjson", "application/x-ndjson; charset=utf-8",
          "txt", "text/plain; charset=utf-8",
          "log", "text/plain; charset=utf-8",
          "md", "text/markdown; charset=utf-8",
          "png", "image/png",
          "jpg", "image/jpeg",
          "jpeg", "image/jpeg");

  private final Path evidenceDirectory;
  private final int maximumBytes;

  public EvidenceFileReader(Path evidenceDirectory, int maximumBytes) {
    this.evidenceDirectory =
        Objects.requireNonNull(evidenceDirectory, "evidenceDirectory").toAbsolutePath().normalize();
    this.maximumBytes = maximumBytes;
  }

  public static String contentTypeOf(String fileName) {
    int extensionStart = fileName.lastIndexOf('.');
    if (extensionStart < 0) {
      return DEFAULT_CONTENT_TYPE;
    }

    return CONTENT_TYPES.getOrDefault(
        fileName.substring(extensionStart + 1).toLowerCase(Locale.ROOT), DEFAULT_CONTENT_TYPE);
  }

  public byte[] read(String relativePath) throws IOException {
    Path file = this.resolveWithinEvidenceDirectory(relativePath);
    if (!Files.isRegularFile(file)) {
      throw new EvidenceReadException(
          ApiError.invalidParams("No file " + relativePath + " below the evidence directory."));
    }
    if (!file.toRealPath().startsWith(this.evidenceDirectory.toRealPath())) {
      throw new EvidenceReadException(
          ApiError.invalidParams("Path " + relativePath + " leaves the evidence directory."));
    }

    long size = Files.size(file);
    if (size > this.maximumBytes) {
      throw new EvidenceReadException(
          ApiError.payloadTooLarge(
              "File "
                  + relativePath
                  + " is "
                  + size
                  + " bytes and exceeds the limit of "
                  + this.maximumBytes
                  + " bytes."));
    }

    return Files.readAllBytes(file);
  }

  private Path resolveWithinEvidenceDirectory(String relativePath) {
    if (relativePath.isBlank()) {
      throw new EvidenceReadException(
          ApiError.invalidParams("A file below the evidence directory is required."));
    }

    Path file;
    try {
      file = this.evidenceDirectory.resolve(relativePath).normalize();
    } catch (InvalidPathException e) {
      throw new EvidenceReadException(
          ApiError.invalidParams("Path " + relativePath + " is not a file name."));
    }

    if (!file.startsWith(this.evidenceDirectory)) {
      throw new EvidenceReadException(
          ApiError.invalidParams("Path " + relativePath + " leaves the evidence directory."));
    }

    return file;
  }
}
