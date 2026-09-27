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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RecordingApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api.RunApi;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertOutcome;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.AssertionFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RecordingStartResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.RunEndResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class VerificationClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String RUN_NAME = "evidence bundle";
  private static final String CHECKPOINT_NAME = "Before the assertion";
  private static final String FAILURE_REASON = "the client test asked for a failing run";
  private static final String UNREACHABLE_SCREEN = "clientruntimeinterfacetoolkit:nowhere";
  private static final String UNREACHABLE_BLOCK = "clientruntimeinterfacetoolkit:no_block";
  private static final String MARKER_LABEL = "first marker";
  private static final String MARKER_FILE_PREFIX = "marker-01";

  private static final Duration FILE_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration FILE_POLL_INTERVAL = Duration.ofMillis(100);
  private static final Duration SNAPSHOT_TICKS_TIMEOUT = Duration.ofSeconds(15);
  private static final long SNAPSHOT_TICKS = 2L;

  private static AssertOutcome failedCondition(Until condition) {
    CommandFailedException failure =
        Assertions.assertThrows(CommandFailedException.class, () -> CLIENT.assertState(condition));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.ASSERTION_FAILED), failure.errorCode(), failure.getMessage());

    return AssertionFailure.from(failure.data()).conditions().get(0);
  }

  private static RunEndResult end(RunStatus status, String reason) {
    Parameters parameters = Parameters.of("status", status.name());

    return CLIENT.api().run().end(reason == null ? parameters : parameters.with("reason", reason));
  }

  private static Path bundleOf(RunEndResult ended) {
    String evidencePath = ended.evidencePath().orElseThrow();

    Assertions.assertFalse(Path.of(evidencePath).isAbsolute(), evidencePath);

    Path bundle = CLIENT.evidence(evidencePath);

    Assertions.assertTrue(Files.isDirectory(bundle), bundle + " is no evidence bundle.");

    return bundle;
  }

  private static JsonValue firstSnapshotState(Path bundle) throws IOException {
    List<String> snapshots =
        Files.readAllLines(bundle.resolve(EvidenceWriter.FILE_SNAPSHOTS), StandardCharsets.UTF_8);
    Assertions.assertFalse(snapshots.isEmpty(), "The bundle " + bundle + " holds no snapshot.");

    return JsonValue.parse(snapshots.get(0)).get("state");
  }

  private static boolean awaitFile(Path bundle, String fileNamePrefix)
      throws IOException, InterruptedException {
    long deadline = System.nanoTime() + FILE_TIMEOUT.toNanos();
    while (System.nanoTime() < deadline) {
      try (Stream<Path> files = Files.list(bundle)) {
        if (files.anyMatch(file -> file.getFileName().toString().startsWith(fileNamePrefix))) {
          return true;
        }
      }

      Thread.sleep(FILE_POLL_INTERVAL.toMillis());
    }

    return false;
  }

  private static void assertNoSecretIn(Path bundle) throws IOException {
    try (Stream<Path> files = Files.list(bundle)) {
      for (Path file : files.toList()) {
        Assertions.assertFalse(
            Files.readString(file, StandardCharsets.ISO_8859_1).contains(CLIENT.session().secret()),
            "The session secret reached " + file + ".");
      }
    }
  }

  private static void assertRefusedWithoutARun(String command, Parameters parameters) {
    CommandFailedException failure =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.run(command, parameters));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.POLICY_DENIED), failure.errorCode(), failure.getMessage());
  }

  @AfterEach
  void endEveryRun() {
    try {
      end(RunStatus.PASS, null);
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }
  }

  @Test
  @DisplayName("A failed run leaves a complete evidence bundle that never names the secret")
  void failedRunLeavesACompleteBundle() throws IOException {
    String runId = CLIENT.api().run().begin(Parameters.of("name", RUN_NAME)).runId();

    Assertions.assertTrue(
        CLIENT.await(SNAPSHOT_TICKS_TIMEOUT, Until.ticksElapsed(SNAPSHOT_TICKS)).flag("satisfied"),
        "No tick passed inside the run, so it recorded no snapshot.");

    String checkpointFile =
        CLIENT
            .api()
            .run()
            .checkpoint(Parameters.of("name", CHECKPOINT_NAME).with("screenshot", true))
            .screenshot()
            .orElseThrow();

    AssertOutcome condition = failedCondition(Until.screen(UNREACHABLE_SCREEN));

    Assertions.assertEquals(UNREACHABLE_SCREEN, condition.expected());
    Assertions.assertNotEquals(UNREACHABLE_SCREEN, condition.actual());

    RunEndResult ended = end(RunStatus.FAIL, FAILURE_REASON);

    Assertions.assertEquals(runId, ended.runId());

    Path bundle = bundleOf(ended);
    for (String fileName :
        List.of(
            EvidenceWriter.FILE_RUN,
            EvidenceWriter.FILE_ACTIONS,
            EvidenceWriter.FILE_EVENTS,
            EvidenceWriter.FILE_SNAPSHOTS,
            EvidenceWriter.FILE_FAILURE,
            EvidenceWriter.FILE_SCREENSHOT,
            checkpointFile)) {
      Assertions.assertTrue(
          Files.isRegularFile(bundle.resolve(fileName)),
          fileName + " is missing in the evidence bundle " + bundle + ".");
    }

    JsonValue run = JsonValue.parse(Files.readString(bundle.resolve(EvidenceWriter.FILE_RUN)));

    Assertions.assertEquals(runId, run.string("runId"));
    Assertions.assertEquals(RunStatus.FAIL.name(), run.string("status"));
    Assertions.assertEquals(FAILURE_REASON, run.string("reason"));
    Assertions.assertEquals(CHECKPOINT_NAME, run.list("checkpoints").get(0).string("name"));
    Assertions.assertEquals(
        RunFailure.SOURCE_ASSERTION,
        JsonValue.parse(Files.readString(bundle.resolve(EvidenceWriter.FILE_FAILURE)))
            .string("source"));
    Assertions.assertTrue(
        Files.readString(bundle.resolve(EvidenceWriter.FILE_ACTIONS), StandardCharsets.UTF_8)
            .contains(RunCheckpointCommandHandler.COMMAND),
        "The recorded actions name no command of the run.");

    JsonValue state = firstSnapshotState(bundle);
    for (String section : state.names()) {
      Assertions.assertTrue(
          state.find(section).isPresent(),
          "The section " + section + " of a snapshot is empty in " + bundle + ".");
    }

    Assertions.assertEquals(
        state.has("player"),
        state.has("hotbar"),
        "A snapshot of " + bundle + " carries the player without the hotbar.");

    assertNoSecretIn(bundle);
  }

  @Test
  @DisplayName("An assertion on a block nobody looks at names the block it read instead")
  void assertionOnATargetBlockNamesWhatItRead() {
    AssertOutcome condition = failedCondition(Until.targetBlock(UNREACHABLE_BLOCK));

    Assertions.assertEquals("targetBlock", condition.condition());
    Assertions.assertEquals(UNREACHABLE_BLOCK, condition.expected());
    Assertions.assertNotEquals(UNREACHABLE_BLOCK, condition.actual());
  }

  @Test
  @DisplayName("A recording marker leaves its screenshot in the bundle of a passing run")
  void recordingMarkerLeavesItsScreenshot() throws IOException, InterruptedException {
    CLIENT.api().run().begin(Parameters.of("name", RUN_NAME));

    RecordingStartResult started = CLIENT.recording().start();

    Assertions.assertEquals(ScreenshotOnlyProvider.PROVIDER_ID, started.provider());
    Assertions.assertEquals(RecordingState.ACTIVE.wireName(), started.state(), started.toString());
    Assertions.assertEquals(
        1L, CLIENT.recording().marker(Parameters.of("label", MARKER_LABEL)).markers());
    Assertions.assertEquals(RecordingState.IDLE.wireName(), CLIENT.recording().stop().state());

    Path bundle = bundleOf(end(RunStatus.PASS, null));

    Assertions.assertTrue(
        awaitFile(bundle, MARKER_FILE_PREFIX),
        "The marker screenshot never reached the evidence bundle " + bundle + ".");
    assertNoSecretIn(bundle);
  }

  @Test
  @DisplayName("A passing run without evidence on disk leaves no bundle behind")
  void passingRunLeavesNoBundle() {
    CLIENT.api().run().begin(Parameters.of("name", RUN_NAME));

    RunEndResult ended = end(RunStatus.PASS, null);

    Assertions.assertEquals(RunStatus.PASS.name(), ended.status());
    Assertions.assertEquals(Optional.empty(), ended.evidencePath());
  }

  @Test
  @DisplayName("A checkpoint, an end or a marker without a run of its own is refused")
  void commandsWithoutARunAreRefused() {
    assertRefusedWithoutARun(RunApi.COMMAND_CHECKPOINT, Parameters.of("name", CHECKPOINT_NAME));
    assertRefusedWithoutARun(RunApi.COMMAND_END, Parameters.of("status", RunStatus.PASS.name()));
    assertRefusedWithoutARun(RecordingApi.COMMAND_MARKER, Parameters.of("label", MARKER_LABEL));
  }
}
