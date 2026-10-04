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

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class LogExcerptCollector {

  private static final int MAXIMUM_TAIL_BYTES = 256 * 1024;
  private static final int MAXIMUM_LINES = 2000;
  private static final int TIMESTAMP_LENGTH = 10;

  private final Path logFile;

  public LogExcerptCollector(Path logFile) {
    this.logFile = logFile;
  }

  private static List<String> fromStart(List<String> lines, Instant startedAt) {
    if (startedAt == null) {
      return lines;
    }

    LocalTime start = LocalTime.ofInstant(startedAt, ZoneId.systemDefault());
    for (int i = 0; i < lines.size(); i++) {
      LocalTime lineTime = timeOf(lines.get(i));
      if (lineTime != null && !lineTime.isBefore(start)) {
        return lines.subList(i, lines.size());
      }
    }

    return lines;
  }

  private static LocalTime timeOf(String line) {
    if (line.length() < TIMESTAMP_LENGTH || line.charAt(0) != '[' || line.charAt(9) != ']') {
      return null;
    }

    try {
      return LocalTime.parse(line.substring(1, 9));
    } catch (RuntimeException parseFailure) {
      return null;
    }
  }

  public String collect(Instant startedAt) throws IOException {
    if (this.logFile == null || !Files.isReadable(this.logFile)) {
      return "";
    }

    List<String> lines = fromStart(this.tail(), startedAt);
    if (lines.size() > MAXIMUM_LINES) {
      lines = lines.subList(lines.size() - MAXIMUM_LINES, lines.size());
    }

    return SecretRedactor.redact(String.join(System.lineSeparator(), lines));
  }

  private List<String> tail() throws IOException {
    byte[] buffer;
    try (RandomAccessFile file = new RandomAccessFile(this.logFile.toFile(), "r")) {
      long length = file.length();
      long offset = Math.max(0L, length - MAXIMUM_TAIL_BYTES);
      buffer = new byte[(int) (length - offset)];
      file.seek(offset);
      file.readFully(buffer);
    }

    String text = new String(buffer, StandardCharsets.UTF_8);
    List<String> lines = new ArrayList<>(text.lines().toList());
    if (!lines.isEmpty() && buffer.length == MAXIMUM_TAIL_BYTES) {
      lines.remove(0);
    }

    return lines;
  }
}
