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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CrashReportWatchTest {

  @TempDir Path gameDirectory;

  private Path writeReport(String name, String content) throws IOException {
    Path report = this.gameDirectory.resolve("crash-reports").resolve(name);
    Files.createDirectories(report.getParent());
    Files.writeString(report, content);

    return report;
  }

  @Test
  @DisplayName("No crash report folder reports nothing")
  void missingFolderIsNoFailure() {
    Assertions.assertEquals(Optional.empty(), new CrashReportWatch(this.gameDirectory).failure());
  }

  @Test
  @DisplayName("Reports that existed before the watch started are ignored")
  void olderReportsAreIgnored() throws IOException {
    this.writeReport("crash-2026-10-01_10.00.00-fml.txt", "Description: Mod loading error");

    Assertions.assertEquals(Optional.empty(), new CrashReportWatch(this.gameDirectory).failure());
  }

  @Test
  @DisplayName("A new mod loading report is reported with its reason lines")
  void newReportIsReportedWithReason() throws IOException {
    CrashReportWatch watch = new CrashReportWatch(this.gameDirectory);
    Path report =
        this.writeReport(
            "crash-2026-10-04_10.41.12-fml.txt",
            """
            ---- Minecraft Crash Report ----
            Description: Mod loading error has occurred

            -- MOD sophisticatedcore --
            Details:
            \tMod File: /mods/sophisticatedcore.jar
            \tFailure message: Mod sophisticatedcore requires forge 47.3.0 or above
            \t\tCurrently, forge is 47.2.0
            """);

    String failure = watch.failure().orElseThrow();

    Assertions.assertEquals(
        "The client wrote the crash report "
            + report
            + ".\n  Description: Mod loading error has occurred"
            + "\n  Failure message: Mod sophisticatedcore requires forge 47.3.0 or above",
        failure);
  }
}
