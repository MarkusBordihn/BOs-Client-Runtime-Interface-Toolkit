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

package de.markusbordihn.clientruntimeinterfacetoolkit.clienttest;

import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientBuilder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.RegisterExtension;

class PerformanceBenchmarkClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT =
      GameClientExtension.attachIfAvailable(GameClientBuilder::withoutRunEvidence);

  private static final String BENCHMARK_FILE_PROPERTY = "clientruntime.benchmarkFile";
  private static final String BENCHMARK_SECONDS_PROPERTY = "clientruntime.benchmarkSeconds";
  private static final long DEFAULT_MEASUREMENT_SECONDS = 60L;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration CHUNK_MESHING_WARM_UP = Duration.ofSeconds(15);
  private static final long BYTES_PER_MEGABYTE = 1024L * 1024L;
  private static final long BYTES_PER_KILOBYTE = 1024L;

  private static ResidentMemory residentMemory(ProcessHandle client) throws IOException {
    Path linuxStatus = Path.of("/proc", Long.toString(client.pid()), "status");
    if (Files.isReadable(linuxStatus)) {
      return linuxResidentMemory(Files.readAllLines(linuxStatus, StandardCharsets.UTF_8));
    }

    if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
      return windowsResidentMemory(client.pid());
    }

    return ResidentMemory.UNKNOWN;
  }

  private static ResidentMemory linuxResidentMemory(List<String> statusLines) {
    long currentBytes = -1L;
    long peakBytes = -1L;
    for (String statusLine : statusLines) {
      String[] fields = statusLine.trim().split("\s+");
      if (fields[0].equals("VmRSS:")) {
        currentBytes = Long.parseLong(fields[1]) * BYTES_PER_KILOBYTE;
      } else if (fields[0].equals("VmHWM:")) {
        peakBytes = Long.parseLong(fields[1]) * BYTES_PER_KILOBYTE;
      }
    }
    return new ResidentMemory(currentBytes, peakBytes);
  }

  private static ResidentMemory windowsResidentMemory(long processId) throws IOException {
    Process powerShell =
        new ProcessBuilder(
                "powershell",
                "-NoProfile",
                "-NonInteractive",
                "-Command",
                "$client = Get-Process -Id "
                    + processId
                    + "; \"$($client.WorkingSet64) $($client.PeakWorkingSet64)\"")
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start();
    try (InputStream output = powerShell.getInputStream()) {
      String[] fields = new String(output.readAllBytes(), StandardCharsets.UTF_8).trim().split(" ");
      if (fields.length != 2) {
        return ResidentMemory.UNKNOWN;
      }

      return new ResidentMemory(Long.parseLong(fields[0]), Long.parseLong(fields[1]));
    }
  }

  private static Duration cpuTime(ProcessHandle client) {
    Optional<Duration> cpuTime = client.info().totalCpuDuration();
    Assumptions.assumeTrue(
        cpuTime.isPresent(), "This platform does not report the CPU time of another process.");

    return cpuTime.orElseThrow();
  }

  private static double seconds(Duration duration) {
    return duration.toNanos() / 1_000_000_000.0d;
  }

  private static void sleep(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while measuring the client.", e);
    }
  }

  private static void report(String benchmark) throws IOException {
    System.out.println(benchmark);
    String benchmarkFile = System.getProperty(BENCHMARK_FILE_PROPERTY, "");
    if (benchmarkFile.isBlank()) {
      return;
    }

    Path target = Path.of(benchmarkFile);
    Files.createDirectories(target.getParent());
    Files.writeString(target, benchmark, StandardCharsets.UTF_8);
  }

  @Test
  @Timeout(value = 10, unit = TimeUnit.MINUTES)
  @DisplayName("The client reports its CPU time and memory while idling in the benchmark world")
  void reportsCpuTimeAndMemoryInTheBenchmarkWorld() throws IOException {
    Assumptions.assumeTrue(
        ClientScenarios.BENCHMARK.equals(ClientScenarios.requested()),
        "The benchmark client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.BENCHMARK.id());

    ProcessHandle client =
        ProcessHandle.of(CLIENT.session().processId())
            .orElseThrow(() -> new IllegalStateException("The client process is gone."));
    CLIENT.await(
        SCENARIO_TIMEOUT,
        Until.worldLoaded(true),
        Until.playerAvailable(true),
        Until.resourcesLoaded());
    Instant worldLoadedAt = Instant.now();
    Duration startToWorld =
        Duration.between(client.info().startInstant().orElse(worldLoadedAt), worldLoadedAt);

    sleep(CHUNK_MESHING_WARM_UP);
    Duration measurement =
        Duration.ofSeconds(Long.getLong(BENCHMARK_SECONDS_PROPERTY, DEFAULT_MEASUREMENT_SECONDS));
    Duration cpuTimeBefore = cpuTime(client);
    long measurementStartNanos = System.nanoTime();
    sleep(measurement);
    Duration cpuTimeDuringMeasurement = cpuTime(client).minus(cpuTimeBefore);
    Duration measured = Duration.ofNanos(System.nanoTime() - measurementStartNanos);
    ResidentMemory residentMemory = residentMemory(client);

    report(
        String.format(
            Locale.ROOT,
            "{\"loader\":\"%s\",\"measuredSeconds\":%.1f,\"cpuSeconds\":%.2f,"
                + "\"averageCores\":%.3f,\"residentMegabytes\":%s,\"peakResidentMegabytes\":%s,"
                + "\"secondsToWorld\":%.1f,\"availableProcessors\":%d}%n",
            CLIENT.loader(),
            seconds(measured),
            seconds(cpuTimeDuringMeasurement),
            seconds(cpuTimeDuringMeasurement) / seconds(measured),
            residentMemory.currentMegabytes(),
            residentMemory.peakMegabytes(),
            seconds(startToWorld),
            Runtime.getRuntime().availableProcessors()));
  }

  private record ResidentMemory(long currentBytes, long peakBytes) {

    private static final ResidentMemory UNKNOWN = new ResidentMemory(-1L, -1L);

    private static String megabytes(long bytes) {
      return bytes < 0 ? "null" : Long.toString(bytes / BYTES_PER_MEGABYTE);
    }

    private String currentMegabytes() {
      return megabytes(this.currentBytes);
    }

    private String peakMegabytes() {
      return megabytes(this.peakBytes);
    }
  }
}
