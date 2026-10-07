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
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LaunchLogTest {

  private static final String FORGE_CONSTRUCT_FAILURE =
      "[02:22:36] [Render thread/FATAL] [ne.mi.fm.ModLoader/LOADING]: "
          + "Failed to complete lifecycle event CONSTRUCT, 1 errors found";
  private static final String VANILLA_CRASH =
      "#@!@# Game crashed! Crash report saved to: #@!@# crash-reports/crash-client.txt";

  @TempDir Path directory;

  private Path append(String content) throws IOException {
    Path file = this.directory.resolve("launch.log");
    Files.writeString(
        file,
        content,
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.APPEND);

    return file;
  }

  @Test
  @DisplayName("A missing launch log reports nothing")
  void missingLogIsEmpty() {
    LaunchLog launchLog = new LaunchLog(this.directory.resolve("launch.log"));

    launchLog.scan();

    Assertions.assertEquals(List.of(), launchLog.fatalLines());
    Assertions.assertEquals(List.of(), launchLog.tail());
  }

  @Test
  @DisplayName("Fatal loader and crash lines are collected across several scans")
  void fatalLinesAreCollectedIncrementally() throws IOException {
    LaunchLog launchLog = new LaunchLog(this.append("> Task :Forge:runClientTest\n"));
    launchLog.scan();

    this.append(FORGE_CONSTRUCT_FAILURE + "\n[02:22:37] [Render thread/INFO]: Stopping\n");
    launchLog.scan();
    this.append(VANILLA_CRASH + "\n");
    launchLog.scan();

    Assertions.assertEquals(
        List.of(FORGE_CONSTRUCT_FAILURE, VANILLA_CRASH), launchLog.fatalLines());
  }

  @Test
  @DisplayName("A missing dependency keeps its indented detail lines and drops stack frames")
  void dependencyFailureKeepsItsDetails() throws IOException {
    String dependencyFailure =
        "[10:41:02] [main/ERROR] [ne.mi.fm.lo.ModSorter/LOADING]: "
            + "Missing or unsupported mandatory dependencies:";
    String dependencyDetail =
        "Mod ID: 'forge', Requested by: 'sophisticatedcore', Expected range: '[47.3.0,)',"
            + " Actual version: '47.2.0'";
    LaunchLog launchLog =
        new LaunchLog(
            this.append(
                dependencyFailure
                    + "\n\t"
                    + dependencyDetail
                    + "\n\tat net.minecraftforge.fml.loading.ModSorter.sort(ModSorter.java:80)"
                    + "\n[10:41:02] [main/INFO]: Loading 3 mods\n\tunrelated indented line\n"));

    launchLog.scan();

    Assertions.assertEquals(List.of(dependencyFailure, dependencyDetail), launchLog.fatalLines());
  }

  @Test
  @DisplayName("A line still being written is matched once it is complete, and only once")
  void unfinishedLineIsScannedOnceComplete() throws IOException {
    LaunchLog launchLog = new LaunchLog(this.append("#@!@# Game cra"));
    launchLog.scan();

    Assertions.assertEquals(List.of(), launchLog.fatalLines());

    this.append("shed! Crash report saved to: #@!@# crash-reports/crash-client.txt\n");
    launchLog.scan();
    launchLog.scan();

    Assertions.assertEquals(List.of(VANILLA_CRASH), launchLog.fatalLines());
  }

  @Test
  @DisplayName("The tail keeps only the last lines of a long launch log")
  void tailKeepsTheLastLines() throws IOException {
    String content =
        IntStream.rangeClosed(1, 5000)
            .mapToObj(lineNumber -> "line " + lineNumber)
            .collect(Collectors.joining("\n", "", "\n"));
    LaunchLog launchLog = new LaunchLog(this.append(content));

    List<String> tail = launchLog.tail();

    Assertions.assertEquals(LaunchLog.TAIL_LINE_COUNT, tail.size());
    Assertions.assertEquals("line 4981", tail.get(0));
    Assertions.assertEquals("line 5000", tail.get(tail.size() - 1));
  }
}
