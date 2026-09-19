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
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongPredicate;

public final class SessionDiscovery {

  public static final String TOOLKIT_DIRECTORY_NAME = "client_runtime_interface_toolkit";
  public static final String SESSION_FILE_PROPERTY = "clientruntime.sessionFile";

  private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

  private final Path toolkitDirectory;
  private final LongPredicate processAlive;

  public SessionDiscovery(Path toolkitDirectory) {
    this(toolkitDirectory, SessionDiscovery::isProcessAlive);
  }

  public SessionDiscovery(Path toolkitDirectory, LongPredicate processAlive) {
    this.toolkitDirectory =
        Objects.requireNonNull(toolkitDirectory, "toolkitDirectory").toAbsolutePath().normalize();
    this.processAlive = Objects.requireNonNull(processAlive, "processAlive");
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

  private static boolean isProcessAlive(long processId) {
    return ProcessHandle.of(processId).filter(ProcessHandle::isAlive).isPresent();
  }

  public Path toolkitDirectory() {
    return this.toolkitDirectory;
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
    if (!this.processAlive.test(session.processId())) {
      return true;
    }

    return this.shutdown()
        .filter(shutdown -> shutdown.processId() == session.processId())
        .isPresent();
  }

  public SessionFile await(Duration timeout) {
    long deadline = System.nanoTime() + timeout.toNanos();
    do {
      Optional<SessionFile> session = this.find();
      if (session.isPresent()) {
        return session.orElseThrow();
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
