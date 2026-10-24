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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionShutdown;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Predicate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SessionDiscoveryTest {

  private static final long CLIENT_PROCESS_ID = 4242L;
  private static final String STARTED_AT = "2026-09-18T10:00:00Z";
  private static final Predicate<SessionFile> ALIVE = session -> true;
  private static final Predicate<SessionFile> DEAD = session -> false;

  @TempDir Path toolkitDirectory;

  private static String sessionJson(int port, long processId) {
    return "{\"schemaVersion\":1,\"apiVersion\":\"1.0\",\"toolkitVersion\":\"1.0.0\","
        + "\"minecraftVersion\":\"1.21.11\",\"loader\":\"fabric\",\"port\":"
        + port
        + ",\"secret\":\"s3cret\",\"pid\":"
        + processId
        + ",\"startedAt\":\""
        + STARTED_AT
        + "\","
        + "\"paths\":{\"game\":\"run\",\"config\":\"run/config\","
        + "\"evidence\":\"run/config/client_runtime_interface_toolkit/evidence\"}}";
  }

  private static String shutdownJson(long processId, String reason) {
    return "{\"schemaVersion\":1,\"toolkitVersion\":\"1.0.0\",\"loader\":\"fabric\",\"pid\":"
        + processId
        + ",\"reason\":\""
        + reason
        + "\",\"stoppedAt\":\"2026-09-18T10:05:00Z\"}";
  }

  private void write(String fileName, String content) throws IOException {
    Files.writeString(this.toolkitDirectory.resolve(fileName), content, StandardCharsets.UTF_8);
  }

  @Test
  @DisplayName("A session file becomes an endpoint, a header and a process id")
  void sessionFileIsParsed() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));

    SessionFile session = new SessionDiscovery(this.toolkitDirectory, ALIVE).find().orElseThrow();

    Assertions.assertEquals("fabric", session.loader());
    Assertions.assertEquals(52345, session.port());
    Assertions.assertEquals(CLIENT_PROCESS_ID, session.processId());
    Assertions.assertEquals("ws://127.0.0.1:52345/api/v1/ws", session.webSocketUri().toString());
    Assertions.assertEquals("http://127.0.0.1:52345/api/v1/status", session.statusUri().toString());
    Assertions.assertEquals("Bearer s3cret", session.authorizationHeader());
  }

  @Test
  @DisplayName("The secret never appears in the printed session")
  void secretIsNotPrinted() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));

    SessionFile session = new SessionDiscovery(this.toolkitDirectory, ALIVE).find().orElseThrow();

    Assertions.assertFalse(session.toString().contains("s3cret"));
  }

  @Test
  @DisplayName("A session of a dead process is stale")
  void deadProcessIsStale() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));

    Assertions.assertTrue(new SessionDiscovery(this.toolkitDirectory, DEAD).find().isEmpty());
  }

  @Test
  @DisplayName("A session with a matching shutdown file is stale")
  void announcedShutdownIsStale() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));
    this.write(
        SessionShutdown.FILE_NAME,
        shutdownJson(CLIENT_PROCESS_ID, SessionShutdown.REASON_CLIENT_QUIT));

    Assertions.assertTrue(new SessionDiscovery(this.toolkitDirectory, ALIVE).find().isEmpty());
  }

  @Test
  @DisplayName("A shutdown of an earlier client leaves the current session usable")
  void shutdownOfAnotherProcessIsIgnored() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));
    this.write(SessionShutdown.FILE_NAME, shutdownJson(7L, SessionShutdown.REASON_GAME_STOP));

    Assertions.assertTrue(new SessionDiscovery(this.toolkitDirectory, ALIVE).find().isPresent());
  }

  @Test
  @DisplayName("Only a requested quit counts as one the runner asked for")
  void onlyClientQuitIsRequested() throws IOException {
    this.write(
        SessionShutdown.FILE_NAME,
        shutdownJson(CLIENT_PROCESS_ID, SessionShutdown.REASON_GAME_STOP));
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    Assertions.assertFalse(discovery.shutdown().orElseThrow().requested());

    this.write(
        SessionShutdown.FILE_NAME,
        shutdownJson(CLIENT_PROCESS_ID, SessionShutdown.REASON_CLIENT_QUIT));

    Assertions.assertTrue(discovery.shutdown().orElseThrow().requested());
  }

  @Test
  @DisplayName("A half written session file is treated as missing")
  void emptySessionFileIsMissing() throws IOException {
    this.write(SessionFile.FILE_NAME, "   ");

    Assertions.assertTrue(new SessionDiscovery(this.toolkitDirectory, ALIVE).find().isEmpty());
  }

  @Test
  @DisplayName("A schema this runner does not read is refused instead of guessed")
  void unknownSchemaIsRefused() throws IOException {
    this.write(
        SessionFile.FILE_NAME,
        sessionJson(52345, CLIENT_PROCESS_ID)
            .replace("\"schemaVersion\":1", "\"schemaVersion\":2"));
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    Assertions.assertThrows(IllegalArgumentException.class, discovery::find);
  }

  @Test
  @DisplayName("Waiting without a client names the file it watched")
  void awaitTimesOutWithTheWatchedFile() {
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    SessionUnavailableException failure =
        Assertions.assertThrows(
            SessionUnavailableException.class, () -> discovery.await(Duration.ofMillis(1)));

    Assertions.assertTrue(failure.getMessage().contains(SessionFile.FILE_NAME));
  }

  @Test
  @DisplayName("Waiting stops at the first reported startup failure instead of the timeout")
  void awaitFailsFastOnStartupFailure() {
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    SessionUnavailableException failure =
        Assertions.assertTimeoutPreemptively(
            Duration.ofSeconds(5),
            () ->
                Assertions.assertThrows(
                    SessionUnavailableException.class,
                    () ->
                        discovery.await(
                            Duration.ofMinutes(5),
                            () -> Optional.of("The launch command exited with code 1."))));

    Assertions.assertTrue(failure.getMessage().contains("exited with code 1"));
    Assertions.assertTrue(failure.getMessage().contains(SessionFile.FILE_NAME));
  }

  @Test
  @DisplayName("An announced session wins over a startup failure reported at the same time")
  void announcedSessionWinsOverStartupFailure() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    SessionFile session =
        discovery.await(Duration.ofSeconds(5), () -> Optional.of("The launch log reports one."));

    Assertions.assertEquals(CLIENT_PROCESS_ID, session.processId());
  }

  @Test
  @DisplayName("Clearing removes the files of an earlier run")
  void clearRemovesBothFiles() throws IOException {
    this.write(SessionFile.FILE_NAME, sessionJson(52345, CLIENT_PROCESS_ID));
    this.write(
        SessionShutdown.FILE_NAME,
        shutdownJson(CLIENT_PROCESS_ID, SessionShutdown.REASON_GAME_STOP));
    SessionDiscovery discovery = new SessionDiscovery(this.toolkitDirectory, ALIVE);

    discovery.clear();

    Assertions.assertFalse(Files.exists(discovery.sessionFile()));
    Assertions.assertFalse(Files.exists(discovery.shutdownFile()));
    Assertions.assertEquals(Optional.empty(), discovery.shutdown());
  }

  @Test
  @DisplayName("A process started before the session was announced is the announcing client")
  void earlierProcessStartIsTheClient() {
    Instant processStart = Instant.parse(STARTED_AT).minusSeconds(40);

    Assertions.assertTrue(SessionDiscovery.startedBeforeAnnouncing(processStart, STARTED_AT));
  }

  @Test
  @DisplayName("A process started after the session was announced reuses the pid of a dead client")
  void laterProcessStartIsAnotherProcess() {
    Instant processStart = Instant.parse(STARTED_AT).plusSeconds(60);

    Assertions.assertFalse(SessionDiscovery.startedBeforeAnnouncing(processStart, STARTED_AT));
  }

  @Test
  @DisplayName("A session without a readable start time keeps its process")
  void unknownStartTimeKeepsTheProcess() {
    Instant processStart = Instant.parse(STARTED_AT).plusSeconds(60);

    Assertions.assertTrue(SessionDiscovery.startedBeforeAnnouncing(processStart, null));
    Assertions.assertTrue(SessionDiscovery.startedBeforeAnnouncing(processStart, "yesterday"));
  }

  @Test
  @DisplayName("A game directory resolves the toolkit directory below config")
  void gameDirectoryResolvesToolkitDirectory() {
    SessionDiscovery discovery = SessionDiscovery.ofGameDirectory(this.toolkitDirectory);

    Assertions.assertEquals(
        this.toolkitDirectory
            .resolve("config")
            .resolve(SessionDiscovery.TOOLKIT_DIRECTORY_NAME)
            .resolve(SessionFile.FILE_NAME),
        discovery.sessionFile());
  }
}
