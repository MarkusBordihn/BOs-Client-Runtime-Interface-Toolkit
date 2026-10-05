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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.session;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class LaunchLog {

  static final int TAIL_LINE_COUNT = 20;

  private static final int TAIL_BYTE_COUNT = 16 * 1024;
  private static final int MAX_FATAL_LINE_COUNT = 10;

  // Forge FML and Fabric Loader keep the client alive behind their loading error screen or dialog.
  private static final List<String> FATAL_MARKERS =
      List.of(
          "Missing or unsupported mandatory dependencies",
          "Unsupported installed optional dependencies",
          "Failed to complete lifecycle event",
          "Incompatible mods found!",
          "A critical error occurred",
          "Crash report saved to");

  private final Path file;
  private final List<String> fatalLines = new ArrayList<>();

  private long scannedBytes;
  private boolean insideFatalRecord;

  LaunchLog(Path file) {
    this.file = file;
  }

  private static boolean containsFatalMarker(String line) {
    return FATAL_MARKERS.stream().anyMatch(line::contains);
  }

  private static boolean continuesLogRecord(String line) {
    return !line.isEmpty() && Character.isWhitespace(line.charAt(0));
  }

  private static boolean isStackFrame(String line) {
    return line.strip().startsWith("at ");
  }

  private static byte[] readToEnd(RandomAccessFile reader, long start) throws IOException {
    byte[] content = new byte[Math.toIntExact(reader.length() - start)];
    reader.seek(start);
    reader.readFully(content);

    return content;
  }

  private static int lastLineBreak(byte[] content) {
    for (int i = content.length - 1; i >= 0; i--) {
      if (content[i] == '\n') {
        return i;
      }
    }

    return -1;
  }

  Path file() {
    return this.file;
  }

  List<String> fatalLines() {
    return List.copyOf(this.fatalLines);
  }

  void scan() {
    for (String line : this.readNewCompleteLines()) {
      this.insideFatalRecord =
          containsFatalMarker(line) || (this.insideFatalRecord && continuesLogRecord(line));
      if (this.insideFatalRecord
          && !isStackFrame(line)
          && this.fatalLines.size() < MAX_FATAL_LINE_COUNT) {
        this.fatalLines.add(line.strip());
      }
    }
  }

  List<String> tail() {
    if (!Files.isRegularFile(this.file)) {
      return List.of();
    }

    try (RandomAccessFile reader = new RandomAccessFile(this.file.toFile(), "r")) {
      long start = Math.max(0, reader.length() - TAIL_BYTE_COUNT);
      List<String> lines =
          new String(readToEnd(reader, start), StandardCharsets.UTF_8).lines().toList();
      if (start > 0 && !lines.isEmpty()) {
        lines = lines.subList(1, lines.size());
      }

      return lines.subList(Math.max(0, lines.size() - TAIL_LINE_COUNT), lines.size());
    } catch (IOException e) {
      return List.of();
    }
  }

  private List<String> readNewCompleteLines() {
    if (!Files.isRegularFile(this.file)) {
      return List.of();
    }

    try (RandomAccessFile reader = new RandomAccessFile(this.file.toFile(), "r")) {
      if (reader.length() < this.scannedBytes) {
        this.scannedBytes = 0;
      }

      byte[] content = readToEnd(reader, this.scannedBytes);
      int lastLineBreak = lastLineBreak(content);
      if (lastLineBreak < 0) {
        return List.of();
      }

      this.scannedBytes += lastLineBreak + 1;
      return new String(content, 0, lastLineBreak, StandardCharsets.UTF_8).lines().toList();
    } catch (IOException e) {
      return List.of();
    }
  }
}
