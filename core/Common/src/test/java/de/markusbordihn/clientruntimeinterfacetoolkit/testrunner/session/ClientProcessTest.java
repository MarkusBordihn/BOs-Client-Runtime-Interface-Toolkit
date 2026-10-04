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
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientProcessTest {

  private static final String JAVA_EXECUTABLE =
      Path.of(System.getProperty("java.home"), "bin", "java").toString();
  private static final String LOADING_ERROR_LINE =
      "Failed to create mod instance. ModID: broken_mod, class com.example.BrokenMod";
  private static final String CRASH_LINE =
      "#@!@# Game crashed! Crash report saved to: #@!@# crash-reports/crash-client.txt";

  @TempDir Path directory;

  private ClientProcess startClient(String mainBody) throws IOException {
    Path client = this.directory.resolve("Client.java");
    Files.writeString(
        client,
        "class Client { public static void main(String[] arguments) throws Exception { "
            + mainBody
            + " } }",
        StandardCharsets.UTF_8);

    return ClientProcess.start(
        List.of(JAVA_EXECUTABLE, client.toString()),
        this.directory,
        Map.of(),
        this.directory.resolve("launch.log"));
  }

  private SessionUnavailableException awaitStartupFailure(ClientProcess process) {
    SessionDiscovery discovery = new SessionDiscovery(this.directory.resolve("toolkit"));

    return Assertions.assertTimeoutPreemptively(
        Duration.ofSeconds(60),
        () ->
            Assertions.assertThrows(
                SessionUnavailableException.class,
                () -> discovery.await(Duration.ofMinutes(5), process::startupFailure)));
  }

  @Test
  @DisplayName("A launch command that exits before announcing fails the wait with its exit code")
  void exitedLaunchCommandFailsTheWaitEarly() throws IOException {
    ClientProcess process =
        this.startClient("System.out.println(\"" + LOADING_ERROR_LINE + "\"); System.exit(3);");

    try {
      String message = this.awaitStartupFailure(process).getMessage();

      Assertions.assertTrue(message.contains("exited with code 3"), message);
      Assertions.assertTrue(message.contains(LOADING_ERROR_LINE), message);
      Assertions.assertTrue(message.contains(this.directory.resolve("launch.log").toString()));
    } finally {
      process.stop(Duration.ofSeconds(1));
    }
  }

  @Test
  @DisplayName("A client that crashed but keeps running fails the wait with the crash line")
  void crashedClientThatKeepsRunningFailsTheWaitEarly() throws IOException {
    ClientProcess process =
        this.startClient("System.out.println(\"" + CRASH_LINE + "\"); Thread.sleep(120_000);");

    try {
      String message = this.awaitStartupFailure(process).getMessage();

      Assertions.assertTrue(process.isAlive());
      Assertions.assertTrue(message.contains("still runs"), message);
      Assertions.assertTrue(message.contains(CRASH_LINE), message);
    } finally {
      process.stop(Duration.ofSeconds(1));
    }
  }
}
