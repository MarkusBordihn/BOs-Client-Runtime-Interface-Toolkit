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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameLogTest {

  private static void append(Path file, String text) throws IOException {
    Files.writeString(
        file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
  }

  @Test
  @DisplayName("Returns the complete lines written after the mark")
  void linesSinceMark(@TempDir Path directory) throws IOException {
    Path file = directory.resolve("latest.log");
    append(file, "[12:00:00] [Render thread/INFO]: Loading\n");
    GameLog gameLog = new GameLog(file);
    GameLog.Mark mark = gameLog.mark();

    append(file, "[12:00:01] [Render thread/INFO]: Stacked 12 items\r\n[12:00:02] [Render");

    Assertions.assertEquals(
        List.of("[12:00:01] [Render thread/INFO]: Stacked 12 items"), gameLog.linesSince(mark));
  }

  @Test
  @DisplayName("Reads a log shorter than the mark from its start")
  void restartedLogFromStart(@TempDir Path directory) throws IOException {
    Path file = directory.resolve("latest.log");
    append(file, "[12:00:00] [Render thread/INFO]: First client\n".repeat(3));
    GameLog gameLog = new GameLog(file);
    GameLog.Mark mark = gameLog.mark();

    Files.writeString(file, "[13:00:00] [Render thread/INFO]: Second client\n");

    Assertions.assertEquals(
        List.of("[13:00:00] [Render thread/INFO]: Second client"), gameLog.linesSince(mark));
  }

  @Test
  @DisplayName("Treats a missing log as empty")
  void missingLogIsEmpty(@TempDir Path directory) {
    GameLog gameLog = new GameLog(directory.resolve("logs").resolve("latest.log"));

    Assertions.assertEquals(new GameLog.Mark(0), gameLog.mark());
    Assertions.assertEquals(List.of(), gameLog.linesSince(gameLog.mark()));
  }
}
