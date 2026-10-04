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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class ClientProcess implements AutoCloseable {

  private static final boolean RUNS_ON_WINDOWS =
      System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows");

  private final Process process;
  private final LaunchLog launchLog;

  private volatile ProcessHandle game;

  private ClientProcess(Process process, LaunchLog launchLog) {
    this.process = process;
    this.launchLog = launchLog;
  }

  public static void stop(long processId, Duration timeout) {
    ProcessHandle.of(processId).ifPresent(handle -> requestAndForceStop(handle, timeout));
  }

  private static void stop(ProcessHandle handle, Duration timeout) {
    if (awaitExit(handle, timeout)) {
      return;
    }

    requestAndForceStop(handle, timeout);
  }

  private static void requestAndForceStop(ProcessHandle handle, Duration timeout) {
    requestStop(handle);
    if (awaitExit(handle, timeout)) {
      return;
    }

    handle.descendants().forEach(ProcessHandle::destroyForcibly);
    handle.destroyForcibly();
    awaitExit(handle, timeout);
  }

  // Windows: ProcessHandle.destroy is TerminateProcess, taskkill without /F closes the window.
  private static void requestStop(ProcessHandle handle) {
    if (!RUNS_ON_WINDOWS) {
      handle.destroy();
      return;
    }

    try {
      new ProcessBuilder("taskkill", "/PID", Long.toString(handle.pid()))
          .redirectErrorStream(true)
          .redirectOutput(ProcessBuilder.Redirect.DISCARD)
          .start()
          .waitFor();
    } catch (IOException e) {
      handle.destroy();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SessionUnavailableException("Interrupted while stopping the client.", e);
    }
  }

  private static boolean awaitExit(ProcessHandle handle, Duration timeout) {
    try {
      handle.onExit().get(timeout.toMillis(), TimeUnit.MILLISECONDS);
      return true;
    } catch (TimeoutException e) {
      return false;
    } catch (ExecutionException e) {
      return !handle.isAlive();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SessionUnavailableException("Interrupted while waiting for the client to stop.", e);
    }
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
      return new ClientProcess(builder.start(), logFile == null ? null : new LaunchLog(logFile));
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

  // Gradle runClient hands the game to a daemon, so the launcher is not the game process.
  public void trackGame(long gameProcessId) {
    this.game = ProcessHandle.of(gameProcessId).orElse(null);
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

  public Optional<String> startupFailure() {
    boolean exited = !this.process.isAlive();
    if (this.launchLog != null) {
      this.launchLog.scan();
    }
    List<String> fatalLines = this.launchLog == null ? List.of() : this.launchLog.fatalLines();
    if (!exited && fatalLines.isEmpty()) {
      return Optional.empty();
    }

    StringBuilder failure = new StringBuilder();
    if (exited) {
      failure.append("The launch command exited with code ").append(this.exitCode()).append('.');
    } else {
      failure.append("The launch log reports a failed start while the launch command still runs.");
    }
    fatalLines.forEach(line -> failure.append("\n  ").append(line));
    if (this.launchLog == null) {
      return Optional.of(failure.toString());
    }

    failure
        .append("\nLast ")
        .append(LaunchLog.TAIL_LINE_COUNT)
        .append(" lines of ")
        .append(this.launchLog.file())
        .append(':');
    this.launchLog.tail().forEach(line -> failure.append("\n  | ").append(line));

    return Optional.of(failure.toString());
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
    ProcessHandle trackedGame = this.game;
    if (trackedGame != null && trackedGame.pid() != this.process.pid()) {
      stop(trackedGame, timeout);
    }

    stop(this.process.toHandle(), timeout);
  }

  @Override
  public void close() {
    this.stop(Duration.ofSeconds(10));
  }
}
