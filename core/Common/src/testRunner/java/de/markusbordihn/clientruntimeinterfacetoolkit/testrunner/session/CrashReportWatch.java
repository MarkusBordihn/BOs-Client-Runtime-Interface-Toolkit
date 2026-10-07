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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class CrashReportWatch {

  private static final int MAX_REASON_LINE_COUNT = 10;
  private static final List<String> REASON_PREFIXES =
      List.of("Description:", "Failure message:", "Exception message:");

  private final Path directory;
  private final Set<String> knownReports;

  public CrashReportWatch(Path gameDirectory) {
    this.directory = gameDirectory.resolve("crash-reports");
    this.knownReports = this.listReports();
  }

  private static List<String> reasonLines(Path report) {
    try (Stream<String> lines = Files.lines(report, StandardCharsets.UTF_8)) {
      return lines
          .map(String::strip)
          .filter(line -> REASON_PREFIXES.stream().anyMatch(line::startsWith))
          .limit(MAX_REASON_LINE_COUNT)
          .toList();
    } catch (IOException | RuntimeException e) {
      return List.of();
    }
  }

  public Optional<String> failure() {
    return this.listReports().stream()
        .filter(name -> !this.knownReports.contains(name))
        .sorted()
        .findFirst()
        .map(this.directory::resolve)
        .map(
            report -> {
              StringBuilder failure =
                  new StringBuilder("The client wrote the crash report ")
                      .append(report)
                      .append('.');
              reasonLines(report).forEach(line -> failure.append("\n  ").append(line));

              return failure.toString();
            });
  }

  private Set<String> listReports() {
    if (!Files.isDirectory(this.directory)) {
      return Set.of();
    }

    try (Stream<Path> reports = Files.list(this.directory)) {
      return reports.map(report -> report.getFileName().toString()).collect(Collectors.toSet());
    } catch (IOException e) {
      return Set.of();
    }
  }
}
