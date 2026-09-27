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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.contract.Contributor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunBundle;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunCheckpoint;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunNote;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.security.SessionSecret;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EvidenceWriterTest {

  private static final Instant STARTED_AT = Instant.parse("2026-09-12T10:11:12Z");
  private static final Instant ENDED_AT = Instant.parse("2026-09-12T10:12:13Z");
  private static final int KEEP_RUNS = 3;

  @TempDir private Path gameDirectory;

  private Path evidenceDirectory;
  private EvidenceWriter evidenceWriter;

  private static JsonObject readJson(Path file) throws IOException {
    return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
  }

  private static List<String> fileNames(Path directory) throws IOException {
    try (Stream<Path> entries = Files.list(directory)) {
      List<String> names =
          new ArrayList<>(entries.map(entry -> entry.getFileName().toString()).toList());
      names.sort(String::compareTo);

      return names;
    }
  }

  @BeforeEach
  void createWriter() throws IOException {
    this.evidenceDirectory =
        Files.createDirectories(
            this.gameDirectory
                .resolve("config")
                .resolve("client_runtime_interface_toolkit")
                .resolve(EvidenceWriter.DIRECTORY_NAME));
    this.evidenceWriter =
        new EvidenceWriter(this.evidenceDirectory, this.gameDirectory, null, KEEP_RUNS);
  }

  @AfterEach
  void stopWriter() {
    this.evidenceWriter.stop();
  }

  @Test
  @DisplayName("A failed run writes the complete bundle into a dated run folder")
  void failedRunWritesTheCompleteBundle() throws Exception {
    Path directory = this.write(this.bundle(RunStatus.FAIL, this.failure()));

    Assertions.assertEquals(this.runDirectory("101112-abcd"), directory);
    Assertions.assertEquals(
        List.of(
            EvidenceWriter.FILE_ACTIONS,
            EvidenceWriter.FILE_EVENTS,
            EvidenceWriter.FILE_FAILURE,
            EvidenceWriter.FILE_RUN,
            EvidenceWriter.FILE_SNAPSHOTS),
        fileNames(directory));
  }

  @Test
  @DisplayName("Run notes are written one per line and name their contributor")
  void runNotesAreWrittenOnePerLine() throws Exception {
    JsonObject data = new JsonObject();
    data.addProperty("frames", 3);
    RunNote note = new RunNote(ENDED_AT, Contributor.extension("sample_addon"), "stats", data);
    Path directory =
        this.write(
            this.bundle(
                RunStatus.PASS, null, "101112-abcd", SnapshotFixtures.inWorld(), List.of(note)));

    List<String> lines = Files.readAllLines(directory.resolve(EvidenceWriter.FILE_NOTES));
    JsonObject written = JsonParser.parseString(lines.get(0)).getAsJsonObject();
    JsonObject counts =
        readJson(directory.resolve(EvidenceWriter.FILE_RUN)).getAsJsonObject("counts");

    Assertions.assertEquals(1, lines.size());
    Assertions.assertEquals("extension:sample_addon", written.get("contributedBy").getAsString());
    Assertions.assertEquals("stats", written.get("name").getAsString());
    Assertions.assertEquals(3, written.getAsJsonObject("data").get("frames").getAsInt());
    Assertions.assertEquals(1, counts.get("notes").getAsInt());
  }

  @Test
  @DisplayName("A passing run without a failure leaves out the failure file")
  void passingRunLeavesOutTheFailureFile() throws Exception {
    Path directory = this.write(this.bundle(RunStatus.PASS, null));

    Assertions.assertFalse(Files.exists(directory.resolve(EvidenceWriter.FILE_FAILURE)));
  }

  @Test
  @DisplayName("The run description carries the status, the checkpoints and the counts")
  void runDescriptionCarriesStatusCheckpointsAndCounts() throws Exception {
    Path directory = this.write(this.bundle(RunStatus.FAIL, this.failure()));
    JsonObject run = readJson(directory.resolve(EvidenceWriter.FILE_RUN));

    Assertions.assertEquals("101112-abcd", run.get("runId").getAsString());
    Assertions.assertEquals("hotbar", run.get("name").getAsString());
    Assertions.assertEquals("FAIL", run.get("status").getAsString());
    Assertions.assertEquals("the hotbar stayed empty", run.get("reason").getAsString());
    Assertions.assertEquals(1, run.getAsJsonArray("checkpoints").size());
    Assertions.assertEquals(
        "checkpoint-01-opened.png",
        run.getAsJsonArray("checkpoints").get(0).getAsJsonObject().get("screenshot").getAsString());

    JsonObject counts = run.getAsJsonObject("counts");
    Assertions.assertEquals(2, counts.get("actions").getAsInt());
    Assertions.assertEquals(1, counts.get("events").getAsInt());
    Assertions.assertEquals(1, counts.get("snapshots").getAsInt());
    Assertions.assertEquals(7, counts.get("droppedSnapshots").getAsInt());
  }

  @Test
  @DisplayName("Every recorded action and event is one line of its file")
  void everyActionAndEventIsOneLine() throws Exception {
    Path directory = this.write(this.bundle(RunStatus.FAIL, this.failure()));

    List<String> actions = Files.readAllLines(directory.resolve(EvidenceWriter.FILE_ACTIONS));
    Assertions.assertEquals(2, actions.size());
    Assertions.assertEquals(
        "gui.click",
        JsonParser.parseString(actions.get(1)).getAsJsonObject().get("command").getAsString());

    List<String> events = Files.readAllLines(directory.resolve(EvidenceWriter.FILE_EVENTS));
    Assertions.assertEquals(1, events.size());
    Assertions.assertEquals(
        "screen.changed",
        JsonParser.parseString(events.get(0)).getAsJsonObject().get("event").getAsString());
  }

  @Test
  @DisplayName("A snapshot line carries every section the snapshot holds")
  void snapshotLineCarriesEverySectionItHolds() throws Exception {
    Path directory = this.write(this.bundle(RunStatus.FAIL, this.failure()));

    Assertions.assertEquals(
        Set.of(
            "player",
            "hotbar",
            "inventory",
            "target",
            "screen",
            "window",
            "cursor",
            "presentation",
            "world"),
        this.firstSnapshotState(directory).keySet());
  }

  @Test
  @DisplayName("A snapshot line leaves out the sections the client could not read")
  void snapshotLineLeavesOutUnreadableSections() throws Exception {
    Path directory =
        this.write(this.bundle(RunStatus.FAIL, null, "101112-abcd", SnapshotFixtures.atMenu()));

    Assertions.assertEquals(
        Set.of("screen", "window", "cursor", "presentation"),
        this.firstSnapshotState(directory).keySet());
  }

  @Test
  @DisplayName("No file of a bundle carries a session secret")
  void noFileOfABundleCarriesASessionSecret() throws Exception {
    String secret = SessionSecret.generate().value();
    Path directory =
        this.write(
            this.bundle(
                RunStatus.FAIL,
                new RunFailure(
                    ENDED_AT,
                    RunFailure.SOURCE_ASSERTION,
                    "the request with token " + secret + " failed",
                    ApiError.internal())));

    for (String fileName : fileNames(directory)) {
      String text = Files.readString(directory.resolve(fileName), StandardCharsets.UTF_8);
      Assertions.assertFalse(text.contains(secret), fileName + " carries the session secret");
    }
    Assertions.assertTrue(
        Files.readString(directory.resolve(EvidenceWriter.FILE_FAILURE))
            .contains(SecretRedactor.REPLACEMENT));
  }

  @Test
  @DisplayName("Retention keeps the newest runs and removes the rest")
  void retentionKeepsTheNewestRuns() throws Exception {
    for (String olderRun : List.of("2026-09-01-090000-0001", "2026-09-02-090000-0002")) {
      Path older = Files.createDirectories(this.evidenceDirectory.resolve(olderRun));
      Files.writeString(older.resolve(EvidenceWriter.FILE_RUN), "{}");
    }
    List<String> kept = new ArrayList<>(KEEP_RUNS);
    for (int run = 0; run < KEEP_RUNS; run++) {
      String runId = "10111" + run + "-abc" + run;
      this.write(this.bundle(RunStatus.FAIL, null, runId));
      kept.add(this.runDirectory(runId).getFileName().toString());
    }

    Assertions.assertEquals(kept, fileNames(this.evidenceDirectory));
  }

  @Test
  @DisplayName("Retention leaves the captures folder untouched")
  void retentionLeavesTheCapturesFolderUntouched() throws Exception {
    String captureName = "capture-20260912-101112-0001.png";
    Path captures = Files.createDirectories(this.evidenceWriter.capturesDirectory());
    Files.write(captures.resolve(captureName), new byte[] {1, 2, 3});
    for (int run = 0; run < KEEP_RUNS + 2; run++) {
      this.write(this.bundle(RunStatus.FAIL, null, "10111" + run + "-abc" + run));
    }

    Assertions.assertEquals(List.of(captureName), fileNames(captures));
    Assertions.assertEquals(KEEP_RUNS + 1, fileNames(this.evidenceDirectory).size());
  }

  @Test
  @DisplayName("A screenshot is written into the run folder of its descriptor")
  void screenshotIsWrittenIntoTheRunFolder() throws Exception {
    byte[] image = {1, 2, 3};
    Path target =
        this.evidenceWriter
            .writeScreenshot(this.descriptor("101112-abcd"), EvidenceWriter.FILE_SCREENSHOT, image)
            .get();

    Assertions.assertArrayEquals(image, Files.readAllBytes(target));
    Assertions.assertEquals(this.runDirectory("101112-abcd"), target.getParent());
  }

  @Test
  @DisplayName("A write into an unusable directory reports the directory it could not write")
  void unusableDirectoryIsReported() throws IOException {
    Path blocked = this.gameDirectory.resolve("blocked");
    Files.writeString(blocked, "not a directory");
    EvidenceWriter blockedWriter = new EvidenceWriter(blocked, this.gameDirectory, null, KEEP_RUNS);
    try {
      ExecutionException thrown =
          Assertions.assertThrows(
              ExecutionException.class,
              () -> blockedWriter.write(this.bundle(RunStatus.FAIL, null)).get());

      Assertions.assertInstanceOf(EvidenceWriteException.class, thrown.getCause());
    } finally {
      blockedWriter.stop();
    }
  }

  @Test
  @DisplayName("The reported path of a run folder is relative to the game directory")
  void reportedPathIsRelativeToTheGameDirectory() {
    Assertions.assertEquals(
        "config/client_runtime_interface_toolkit/evidence/2026-09-12-101112-abcd",
        this.evidenceWriter.reportedPath(this.evidenceDirectory.resolve("2026-09-12-101112-abcd")));
    Assertions.assertEquals(
        "2026-09-12-101112-abcd",
        this.evidenceWriter.reportedPath(
            Path.of("elsewhere").toAbsolutePath().resolve("2026-09-12-101112-abcd")));
  }

  private Path write(RunBundle bundle) throws Exception {
    return this.evidenceWriter.write(bundle).get();
  }

  private Path runDirectory(String runId) {
    return this.evidenceWriter.directoryFor(this.descriptor(runId));
  }

  private RunBundle bundle(RunStatus status, RunFailure failure) {
    return this.bundle(status, failure, "101112-abcd");
  }

  private RunBundle bundle(RunStatus status, RunFailure failure, String runId) {
    return this.bundle(status, failure, runId, SnapshotFixtures.inWorld());
  }

  private RunBundle bundle(
      RunStatus status, RunFailure failure, String runId, RuntimeSnapshot snapshot) {
    return this.bundle(status, failure, runId, snapshot, List.of());
  }

  private RunBundle bundle(
      RunStatus status,
      RunFailure failure,
      String runId,
      RuntimeSnapshot snapshot,
      List<RunNote> notes) {
    return new RunBundle(
        this.descriptor(runId),
        status,
        "the hotbar stayed empty",
        ENDED_AT,
        List.of(new RunCheckpoint("opened", STARTED_AT, 12L, 100L, "checkpoint-01-opened.png")),
        List.of(
            new RecordedAction(STARTED_AT, "1", "run.begin", RecordedAction.OUTCOME_OK),
            new RecordedAction(STARTED_AT, "2", "gui.click", RecordedAction.OUTCOME_PENDING)),
        List.of(new RecordedEvent(STARTED_AT, "screen.changed", 13L, 101L)),
        List.of(snapshot),
        notes,
        failure,
        0L,
        0L,
        7L,
        0L);
  }

  private RunDescriptor descriptor(String runId) {
    return new RunDescriptor(runId, "hotbar", List.of("smoke"), "s1", STARTED_AT);
  }

  private RunFailure failure() {
    return new RunFailure(ENDED_AT, RunFailure.SOURCE_ASSERTION, "screen was closed", null);
  }

  private JsonObject firstSnapshotState(Path directory) throws IOException {
    List<String> snapshots = Files.readAllLines(directory.resolve(EvidenceWriter.FILE_SNAPSHOTS));

    return JsonParser.parseString(snapshots.get(0)).getAsJsonObject().getAsJsonObject("state");
  }
}
