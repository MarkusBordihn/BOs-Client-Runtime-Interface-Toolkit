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

import de.markusbordihn.clientruntimeinterfacetoolkit.diagnostics.DiagnosticsCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.StatusCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.ScreenStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.DiagnosticsGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.DiagnosticsSnapshot;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class DiagnosticsClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final List<String> SECTIONS =
      List.of("uptimeMillis", "snapshot", "requests", "executor", "actions", "events", "sessions");
  private static final int PROBE_REQUEST_COUNT = 5;
  private static final Duration PUBLICATION_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration PUBLICATION_POLL_INTERVAL = Duration.ofMillis(100);

  private static void assertEveryValueIsANumber(JsonValue value, String path) {
    if (value.isObject()) {
      for (String name : value.names()) {
        assertEveryValueIsANumber(value.get(name), path + "." + name);
      }

      return;
    }

    Assertions.assertTrue(value.isNumber(), path + " is not a number: " + value);
  }

  private static DiagnosticsSnapshot snapshotAfterPublication() throws InterruptedException {
    long deadline = System.nanoTime() + PUBLICATION_TIMEOUT.toNanos();
    DiagnosticsSnapshot snapshot = CLIENT.diagnostics().get().snapshot();
    while (snapshot.sequence() == 0L && System.nanoTime() < deadline) {
      Thread.sleep(PUBLICATION_POLL_INTERVAL.toMillis());
      snapshot = CLIENT.diagnostics().get().snapshot();
    }

    return snapshot;
  }

  @Test
  @DisplayName("Diagnostics answer every documented section of a running client")
  void diagnosticsAnswerEveryDocumentedSection() {
    DiagnosticsGetResult diagnostics = CLIENT.diagnostics().get();

    Assertions.assertEquals(SECTIONS, CLIENT.run(DiagnosticsCommandHandler.COMMAND).names());
    Assertions.assertTrue(diagnostics.uptimeMillis() > 0L);
    Assertions.assertTrue(
        diagnostics.sessions().active() > 0, "The asking session is not counted as active.");
  }

  @Test
  @DisplayName("Diagnostics never carry an address, a name or a path")
  void diagnosticsNeverCarryAnAddressANameOrAPath() {
    assertEveryValueIsANumber(CLIENT.run(DiagnosticsCommandHandler.COMMAND), "diagnostics");
  }

  @Test
  @DisplayName("Served requests move the request counters of a running client")
  void servedRequestsMoveTheRequestCounters() {
    long before = CLIENT.diagnostics().get().requests().total();

    for (int i = 0; i < PROBE_REQUEST_COUNT; i++) {
      CLIENT.run(StatusCommandHandler.COMMAND);
    }

    long after = CLIENT.diagnostics().get().requests().total();

    Assertions.assertTrue(
        after >= before + PROBE_REQUEST_COUNT,
        "The request counter did not move from " + before + " to at least " + after + ".");
  }

  @Test
  @DisplayName("Diagnostics report the snapshot the client keeps publishing")
  void diagnosticsReportThePublishedSnapshot() throws InterruptedException {
    CLIENT.run(ScreenStateCommandHandler.COMMAND);

    DiagnosticsSnapshot snapshot = snapshotAfterPublication();

    Assertions.assertTrue(
        snapshot.sequence() > 0L,
        "The client published no snapshot while a session was reading state.");
    Assertions.assertTrue(snapshot.ageMillis() >= 0L);
  }
}
