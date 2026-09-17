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

import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecret;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogExcerptCollectorTest {

  @TempDir private Path gameDirectory;

  @Test
  @DisplayName("A missing log file yields an empty excerpt")
  void missingLogFileYieldsAnEmptyExcerpt() throws IOException {
    Assertions.assertEquals(
        "", new LogExcerptCollector(this.gameDirectory.resolve("absent.log")).collect(null));
    Assertions.assertEquals("", new LogExcerptCollector(null).collect(null));
  }

  @Test
  @DisplayName("The excerpt starts at the first line of the run")
  void excerptStartsAtTheFirstLineOfTheRun() throws IOException {
    Path logFile =
        this.writeLog(
            "[10:00:00] [Render thread/INFO]: before the run",
            "[10:05:00] [Render thread/INFO]: the run begins",
            "[10:06:00] [Render thread/INFO]: the run ends");

    String excerpt = new LogExcerptCollector(logFile).collect(this.today(LocalTime.of(10, 5)));

    Assertions.assertFalse(excerpt.contains("before the run"));
    Assertions.assertTrue(excerpt.contains("the run begins"));
    Assertions.assertTrue(excerpt.contains("the run ends"));
  }

  @Test
  @DisplayName("Without a start time the whole tail is kept")
  void withoutAStartTimeTheWholeTailIsKept() throws IOException {
    Path logFile = this.writeLog("[10:00:00] [Render thread/INFO]: before the run", "plain line");

    String excerpt = new LogExcerptCollector(logFile).collect(null);

    Assertions.assertTrue(excerpt.contains("before the run"));
    Assertions.assertTrue(excerpt.contains("plain line"));
  }

  @Test
  @DisplayName("A session secret in the log never reaches the excerpt")
  void sessionSecretNeverReachesTheExcerpt() throws IOException {
    String secret = SessionSecret.generate().value();
    Path logFile = this.writeLog("[10:00:00] [Netty/INFO]: opened with " + secret);

    String excerpt = new LogExcerptCollector(logFile).collect(null);

    Assertions.assertFalse(excerpt.contains(secret));
    Assertions.assertTrue(excerpt.contains(SecretRedactor.REPLACEMENT));
  }

  @Test
  @DisplayName("A log without a readable timestamp is kept as it is")
  void logWithoutATimestampIsKept() throws IOException {
    Path logFile = this.writeLog("no timestamp here", "[not a time] neither here");

    String excerpt = new LogExcerptCollector(logFile).collect(this.today(LocalTime.of(10, 5)));

    Assertions.assertTrue(excerpt.contains("no timestamp here"));
    Assertions.assertTrue(excerpt.contains("neither here"));
  }

  private Instant today(LocalTime time) {
    return time.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toInstant();
  }

  private Path writeLog(String... lines) throws IOException {
    Path logFile = this.gameDirectory.resolve("latest.log");
    Files.write(logFile, List.of(lines), StandardCharsets.UTF_8);

    return logFile;
  }
}
