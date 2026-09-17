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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingState;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingMarkerCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStartCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.RecordingStopCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.recording.ScreenshotOnlyProvider;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.AssertStateCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunBeginCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunCheckpointCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunEndCommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import de.markusbordihn.clientruntimeinterfacetoolkit.wait.WaitCommandHandler;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VerificationClientTest {

  private static final String RUN_NAME = "evidence bundle";
  private static final String CHECKPOINT_NAME = "Before the assertion";
  private static final String FAILURE_REASON = "the client test asked for a failing run";
  private static final String UNREACHABLE_SCREEN = "clientruntimeinterfacetoolkit:nowhere";
  private static final String UNREACHABLE_BLOCK = "clientruntimeinterfacetoolkit:no_block";
  private static final String MARKER_LABEL = "first marker";
  private static final String MARKER_FILE_PREFIX = "marker-01";

  private static final long FILE_TIMEOUT_MILLIS = 15_000L;
  private static final long FILE_POLL_MILLIS = 100L;
  private static final long SNAPSHOT_TICKS = 2L;
  private static final long SNAPSHOT_TICKS_TIMEOUT_MILLIS = 15_000L;

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private RunningClient client;

  private static JsonObject result(JsonObject message) {
    Assertions.assertEquals("response", message.get("type").getAsString(), message.toString());

    return message.getAsJsonObject("result");
  }

  private static JsonObject error(JsonObject message, ApiErrorCode code) {
    Assertions.assertEquals("error", message.get("type").getAsString(), message.toString());

    JsonObject error = message.getAsJsonObject("error");
    Assertions.assertEquals(code.name(), error.get("code").getAsString(), message.toString());

    return error;
  }

  private static JsonObject named(String key, String value) {
    JsonObject params = new JsonObject();
    params.addProperty(key, value);

    return params;
  }

  private static JsonObject screenCondition(String screenId) {
    JsonArray all = new JsonArray();
    all.add(named("screen", screenId));
    JsonObject params = new JsonObject();
    params.add("all", all);

    return params;
  }

  private static JsonObject targetBlockCondition(String blockId) {
    JsonArray all = new JsonArray();
    all.add(named("targetBlock", named("id", blockId)));
    JsonObject params = new JsonObject();
    params.add("all", all);

    return params;
  }

  private static JsonObject named(String key, JsonObject value) {
    JsonObject params = new JsonObject();
    params.add(key, value);

    return params;
  }

  private static JsonObject snapshotTicksParams() {
    JsonObject condition = new JsonObject();
    condition.addProperty("ticksElapsed", SNAPSHOT_TICKS);
    JsonArray all = new JsonArray();
    all.add(condition);
    JsonObject params = new JsonObject();
    params.add("all", all);
    params.addProperty("timeoutMillis", SNAPSHOT_TICKS_TIMEOUT_MILLIS);

    return params;
  }

  private static JsonObject endParams(RunStatus status, String reason) {
    JsonObject params = named("status", status.name());
    if (reason != null) {
      params.addProperty("reason", reason);
    }

    return params;
  }

  private static JsonObject readJson(Path file) throws IOException {
    return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
  }

  private static JsonObject firstSnapshotState(Path bundle) throws IOException {
    List<String> snapshots =
        Files.readAllLines(bundle.resolve(EvidenceWriter.FILE_SNAPSHOTS), StandardCharsets.UTF_8);
    Assertions.assertFalse(snapshots.isEmpty(), "The bundle " + bundle + " holds no snapshot.");

    return JsonParser.parseString(snapshots.get(0)).getAsJsonObject().getAsJsonObject("state");
  }

  @BeforeEach
  void requireRunningClient() {
    this.client = RunningClient.required();
  }

  @Test
  @DisplayName("A failed run leaves a complete evidence bundle that never names the secret")
  void failedRunLeavesACompleteBundle() throws IOException, InterruptedException {
    try (ClientWebSocket session = this.session()) {
      session.sendRequest("begin", RunBeginCommandHandler.COMMAND, named("name", RUN_NAME));
      String runId = result(session.receive()).get("runId").getAsString();

      session.sendRequest("ticks", WaitCommandHandler.COMMAND, snapshotTicksParams());
      Assertions.assertTrue(
          result(session.receive()).get("satisfied").getAsBoolean(),
          "No tick passed inside the run, so it recorded no snapshot.");

      JsonObject checkpointParams = named("name", CHECKPOINT_NAME);
      checkpointParams.addProperty("screenshot", true);
      session.sendRequest("checkpoint", RunCheckpointCommandHandler.COMMAND, checkpointParams);
      String checkpointFile = result(session.receive()).get("screenshot").getAsString();

      session.sendRequest(
          "assert", AssertStateCommandHandler.COMMAND, screenCondition(UNREACHABLE_SCREEN));
      JsonObject condition =
          error(session.receive(), ApiErrorCode.ASSERTION_FAILED)
              .getAsJsonObject("data")
              .getAsJsonArray("conditions")
              .get(0)
              .getAsJsonObject();

      Assertions.assertEquals(UNREACHABLE_SCREEN, condition.get("expected").getAsString());
      Assertions.assertNotEquals(UNREACHABLE_SCREEN, condition.get("actual").getAsString());

      session.sendRequest(
          "end", RunEndCommandHandler.COMMAND, endParams(RunStatus.FAIL, FAILURE_REASON));
      JsonObject ended = result(session.receive());

      Assertions.assertEquals(runId, ended.get("runId").getAsString());

      Path bundle = this.bundleOf(ended);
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

      JsonObject run = readJson(bundle.resolve(EvidenceWriter.FILE_RUN));

      Assertions.assertEquals(runId, run.get("runId").getAsString());
      Assertions.assertEquals(RunStatus.FAIL.name(), run.get("status").getAsString());
      Assertions.assertEquals(FAILURE_REASON, run.get("reason").getAsString());
      Assertions.assertEquals(
          CHECKPOINT_NAME,
          run.getAsJsonArray("checkpoints").get(0).getAsJsonObject().get("name").getAsString());
      Assertions.assertEquals(
          RunFailure.SOURCE_ASSERTION,
          readJson(bundle.resolve(EvidenceWriter.FILE_FAILURE)).get("source").getAsString());
      Assertions.assertTrue(
          Files.readString(bundle.resolve(EvidenceWriter.FILE_ACTIONS), StandardCharsets.UTF_8)
              .contains(RunCheckpointCommandHandler.COMMAND),
          "The recorded actions name no command of the run.");

      JsonObject state = firstSnapshotState(bundle);
      for (Map.Entry<String, JsonElement> section : state.entrySet()) {
        Assertions.assertFalse(
            section.getValue().isJsonNull(),
            "The section " + section.getKey() + " of a snapshot is empty in " + bundle + ".");
      }

      Assertions.assertEquals(
          state.has("player"),
          state.has("hotbar"),
          "A snapshot of " + bundle + " carries the player without the hotbar.");

      this.assertNoSecretIn(bundle);
    }
  }

  @Test
  @DisplayName("An assertion on a block nobody looks at names the block it read instead")
  void assertionOnATargetBlockNamesWhatItRead() throws InterruptedException {
    try (ClientWebSocket session = this.session()) {
      session.sendRequest(
          "assert", AssertStateCommandHandler.COMMAND, targetBlockCondition(UNREACHABLE_BLOCK));
      JsonObject condition =
          error(session.receive(), ApiErrorCode.ASSERTION_FAILED)
              .getAsJsonObject("data")
              .getAsJsonArray("conditions")
              .get(0)
              .getAsJsonObject();

      Assertions.assertEquals("targetBlock", condition.get("condition").getAsString());
      Assertions.assertEquals(UNREACHABLE_BLOCK, condition.get("expected").getAsString());
      Assertions.assertNotEquals(UNREACHABLE_BLOCK, condition.get("actual").getAsString());
    }
  }

  @Test
  @DisplayName("A recording marker leaves its screenshot in the bundle of a passing run")
  void recordingMarkerLeavesItsScreenshot() throws IOException, InterruptedException {
    try (ClientWebSocket session = this.session()) {
      session.sendRequest("begin", RunBeginCommandHandler.COMMAND, named("name", RUN_NAME));
      result(session.receive());

      session.sendRequest("start", RecordingStartCommandHandler.COMMAND);
      JsonObject started = result(session.receive());

      Assertions.assertEquals(
          ScreenshotOnlyProvider.PROVIDER_ID, started.get("provider").getAsString());
      Assertions.assertEquals(
          RecordingState.ACTIVE.wireName(), started.get("state").getAsString(), started.toString());

      session.sendRequest(
          "marker", RecordingMarkerCommandHandler.COMMAND, named("label", MARKER_LABEL));

      Assertions.assertEquals(1, result(session.receive()).get("markers").getAsInt());

      session.sendRequest("stop", RecordingStopCommandHandler.COMMAND);

      Assertions.assertEquals(
          RecordingState.IDLE.wireName(), result(session.receive()).get("state").getAsString());

      session.sendRequest("end", RunEndCommandHandler.COMMAND, endParams(RunStatus.PASS, null));
      Path bundle = this.bundleOf(result(session.receive()));

      Assertions.assertTrue(
          this.awaitFile(bundle, MARKER_FILE_PREFIX),
          "The marker screenshot never reached the evidence bundle " + bundle + ".");
      this.assertNoSecretIn(bundle);
    }
  }

  @Test
  @DisplayName("A passing run without evidence on disk leaves no bundle behind")
  void passingRunLeavesNoBundle() throws InterruptedException {
    try (ClientWebSocket session = this.session()) {
      session.sendRequest("begin", RunBeginCommandHandler.COMMAND, named("name", RUN_NAME));
      result(session.receive());

      session.sendRequest("end", RunEndCommandHandler.COMMAND, endParams(RunStatus.PASS, null));
      JsonObject ended = result(session.receive());

      Assertions.assertEquals(RunStatus.PASS.name(), ended.get("status").getAsString());
      Assertions.assertFalse(ended.has("evidencePath"), ended.toString());
    }
  }

  @Test
  @DisplayName("A checkpoint, an end or a marker without a run of its own is refused")
  void commandsWithoutARunAreRefused() throws InterruptedException {
    try (ClientWebSocket session = this.session()) {
      session.sendRequest(
          "checkpoint", RunCheckpointCommandHandler.COMMAND, named("name", CHECKPOINT_NAME));
      error(session.receive(), ApiErrorCode.POLICY_DENIED);

      session.sendRequest("end", RunEndCommandHandler.COMMAND, endParams(RunStatus.PASS, null));
      error(session.receive(), ApiErrorCode.POLICY_DENIED);

      session.sendRequest(
          "marker", RecordingMarkerCommandHandler.COMMAND, named("label", MARKER_LABEL));
      error(session.receive(), ApiErrorCode.POLICY_DENIED);
    }
  }

  private ClientWebSocket session() throws InterruptedException {
    ClientWebSocket session = ClientWebSocket.authenticatedByHeader(this.client, this.httpClient);
    Assertions.assertEquals("auth.ok", session.receive().get("type").getAsString());

    return session;
  }

  private Path bundleOf(JsonObject ended) {
    Assertions.assertTrue(ended.has("evidencePath"), ended.toString());

    String evidencePath = ended.get("evidencePath").getAsString();

    Assertions.assertFalse(Path.of(evidencePath).isAbsolute(), evidencePath);

    Path sessionFile = RunningClient.sessionFile().orElseThrow().toAbsolutePath();
    Path bundle = sessionFile.getParent().getParent().getParent().resolve(evidencePath);

    Assertions.assertTrue(Files.isDirectory(bundle), bundle + " is no evidence bundle.");

    return bundle;
  }

  private boolean awaitFile(Path bundle, String fileNamePrefix)
      throws IOException, InterruptedException {
    long deadline = System.currentTimeMillis() + FILE_TIMEOUT_MILLIS;
    while (System.currentTimeMillis() < deadline) {
      try (Stream<Path> files = Files.list(bundle)) {
        if (files.anyMatch(file -> file.getFileName().toString().startsWith(fileNamePrefix))) {
          return true;
        }
      }
      Thread.sleep(FILE_POLL_MILLIS);
    }

    return false;
  }

  private void assertNoSecretIn(Path bundle) throws IOException {
    try (Stream<Path> files = Files.list(bundle)) {
      for (Path file : files.toList()) {
        Assertions.assertFalse(
            new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1)
                .contains(this.client.secret()),
            "The session secret reached " + file + ".");
      }
    }
  }
}
