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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public final class ClientProcess implements AutoCloseable {

  private final Process process;

  private ClientProcess(Process process) {
    this.process = process;
  }

  public static ClientProcess start(
      List<String> command, Path workingDirectory, Map<String, String> environment, Path logFile) {
    ProcessBuilder builder = new ProcessBuilder(command).directory(workingDirectory.toFile());
    builder.environment().putAll(environment);
    builder.redirectErrorStream(true);
    if (logFile == null) {
      builder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
    } else {
      builder.redirectOutput(createLogFile(logFile));
    }

    try {
      return new ClientProcess(builder.start());
    } catch (IOException e) {
      throw new SessionUnavailableException(
          "Unable to start " + String.join(" ", command) + " in " + workingDirectory + ".", e);
    }
  }

  private static File createLogFile(Path logFile) {
    try {
      Files.createDirectories(logFile.toAbsolutePath().getParent());
    } catch (IOException e) {
      throw new SessionUnavailableException("Unable to create " + logFile + ".", e);
    }

    return logFile.toFile();
  }

  public long processId() {
    return this.process.pid();
  }

  public boolean isAlive() {
    return this.process.isAlive();
  }

  public int exitCode() {
    return this.process.exitValue();
  }

  public boolean awaitExit(Duration timeout) {
    try {
      return this.process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SessionUnavailableException("Interrupted while waiting for the client to stop.", e);
    }
  }

  public void stop(Duration timeout) {
    if (this.awaitExit(timeout)) {
      return;
    }

    this.process.destroy();
    if (this.awaitExit(timeout)) {
      return;
    }

    this.process.destroyForcibly();
    this.awaitExit(timeout);
  }

  @Override
  public void close() {
    this.stop(Duration.ofSeconds(10));
  }
}
