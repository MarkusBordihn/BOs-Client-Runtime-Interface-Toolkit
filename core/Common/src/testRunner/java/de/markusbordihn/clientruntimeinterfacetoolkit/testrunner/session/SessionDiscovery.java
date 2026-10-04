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
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class SessionDiscovery {

  public static final String TOOLKIT_DIRECTORY_NAME = "client_runtime_interface_toolkit";
  public static final String SESSION_FILE_PROPERTY = "clientruntime.sessionFile";

  private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

  // Linux derives a process start from the boot time, which it only knows in whole seconds.
  private static final Duration PROCESS_START_TOLERANCE = Duration.ofSeconds(5);

  private final Path toolkitDirectory;
  private final Predicate<SessionFile> announcingProcessAlive;

  public SessionDiscovery(Path toolkitDirectory) {
    this(toolkitDirectory, SessionDiscovery::isAnnouncingProcessAlive);
  }

  public SessionDiscovery(Path toolkitDirectory, Predicate<SessionFile> announcingProcessAlive) {
    this.toolkitDirectory =
        Objects.requireNonNull(toolkitDirectory, "toolkitDirectory").toAbsolutePath().normalize();
    this.announcingProcessAlive =
        Objects.requireNonNull(announcingProcessAlive, "announcingProcessAlive");
  }

  public static SessionDiscovery ofGameDirectory(Path gameDirectory) {
    return new SessionDiscovery(gameDirectory.resolve("config").resolve(TOOLKIT_DIRECTORY_NAME));
  }

  public static Optional<SessionDiscovery> fromSystemProperty() {
    String configuredPath = System.getProperty(SESSION_FILE_PROPERTY, "").trim();
    if (configuredPath.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(new SessionDiscovery(Path.of(configuredPath).toAbsolutePath().getParent()));
  }

  private static boolean isAnnouncingProcessAlive(SessionFile session) {
    return ProcessHandle.of(session.processId())
        .filter(ProcessHandle::isAlive)
        .filter(
            handle ->
                handle
                    .info()
                    .startInstant()
                    .map(processStart -> startedBeforeAnnouncing(processStart, session.startedAt()))
                    .orElse(true))
        .isPresent();
  }

  // A client that died without removing session.json leaves its pid free for any later process;
  // the client itself started before it announced the session.
  static boolean startedBeforeAnnouncing(Instant processStart, String startedAt) {
    if (startedAt == null) {
      return true;
    }

    try {
      return !processStart.isAfter(Instant.parse(startedAt).plus(PROCESS_START_TOLERANCE));
    } catch (DateTimeParseException e) {
      return true;
    }
  }

  public Path toolkitDirectory() {
    return this.toolkitDirectory;
  }

  public Path configDirectory() {
    return this.toolkitDirectory.getParent();
  }

  public Path gameDirectory() {
    return this.configDirectory().getParent();
  }

  public Path sessionFile() {
    return this.toolkitDirectory.resolve(SessionFile.FILE_NAME);
  }

  public Path shutdownFile() {
    return this.toolkitDirectory.resolve(SessionShutdown.FILE_NAME);
  }

  public Optional<SessionFile> find() {
    return this.read(this.sessionFile())
        .map(SessionFile::parse)
        .filter(session -> !this.isStale(session));
  }

  public Optional<SessionShutdown> shutdown() {
    return this.read(this.shutdownFile()).map(SessionShutdown::parse);
  }

  public boolean isStale(SessionFile session) {
    if (!this.announcingProcessAlive.test(session)) {
      return true;
    }

    return this.shutdown()
        .filter(shutdown -> shutdown.processId() == session.processId())
        .isPresent();
  }

  public SessionFile await(Duration timeout) {
    return this.await(timeout, Optional::empty);
  }

  public SessionFile await(Duration timeout, Supplier<Optional<String>> startupFailure) {
    long deadline = System.nanoTime() + timeout.toNanos();
    do {
      Optional<SessionFile> session = this.find();
      if (session.isPresent()) {
        return session.orElseThrow();
      }

      Optional<String> failure = startupFailure.get();
      if (failure.isPresent()) {
        throw new SessionUnavailableException(
            "The client failed before it announced itself in "
                + this.sessionFile()
                + ". "
                + failure.orElseThrow());
      }

      this.sleep();
    } while (System.nanoTime() < deadline);

    throw new SessionUnavailableException(
        "No client announced itself in "
            + this.sessionFile()
            + " within "
            + timeout.toMillis()
            + " ms.");
  }

  public void clear() {
    this.delete(this.sessionFile());
    this.delete(this.shutdownFile());
  }

  private void sleep() {
    try {
      Thread.sleep(POLL_INTERVAL.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SessionUnavailableException("Interrupted while waiting for a client.", e);
    }
  }

  private Optional<String> read(Path file) {
    if (!Files.isRegularFile(file)) {
      return Optional.empty();
    }

    try {
      String content = Files.readString(file, StandardCharsets.UTF_8);
      return content.isBlank() ? Optional.empty() : Optional.of(content);
    } catch (IOException e) {
      return Optional.empty();
    }
  }

  private void delete(Path file) {
    try {
      Files.deleteIfExists(file);
    } catch (IOException e) {
      throw new SessionUnavailableException("Unable to delete " + file + ".", e);
    }
  }
}
