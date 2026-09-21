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

package de.markusbordihn.clientruntimeinterfacetoolkit.verification;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RecordedAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunDescriptor;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunFailure;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunServiceTest {

  private static final String SESSION_ID = "s1";
  private static final byte[] IMAGE = {(byte) 0x89, 'P', 'N', 'G'};
  private final CommandContext context =
      CommandFixtures.context(SESSION_ID, ConnectionMode.SINGLEPLAYER);
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  @TempDir private Path gameDirectory;
  private Path evidenceDirectory;
  private EvidenceWriter evidenceWriter;
  private RunService runService;

  private static ApiErrorCode failureOf(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private static JsonObject readJson(Path file) throws IOException {
    return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
  }

  @BeforeEach
  void createService() throws IOException {
    this.evidenceDirectory =
        Files.createDirectories(
            this.gameDirectory
                .resolve("config")
                .resolve("client_runtime_interface_toolkit")
                .resolve(EvidenceWriter.DIRECTORY_NAME));
    this.evidenceWriter = new EvidenceWriter(this.evidenceDirectory, this.gameDirectory, null, 20);
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.runService =
        new RunService(
            ToolkitConfig.DEFAULT,
            this.runtimeStateService,
            this.evidenceWriter,
            () -> CompletableFuture.completedFuture(IMAGE));
  }

  @AfterEach
  void stopService() {
    this.runService.stop();
  }

  @Test
  @DisplayName("A begun run carries its name, its tags and a run id that sorts by time")
  void begunRunCarriesNameTagsAndRunId() {
    JsonObject begun = CommandFixtures.resultOf(this.begin());

    Assertions.assertEquals("hotbar", begun.get("name").getAsString());
    Assertions.assertEquals("smoke", begun.getAsJsonArray("tags").get(0).getAsString());
    Assertions.assertTrue(begun.get("runId").getAsString().matches("\\d{6}-[0-9a-f]{4}"));
    Assertions.assertTrue(this.runService.hasActiveRun());
  }

  @Test
  @DisplayName("A session runs only one test at a time")
  void aSessionRunsOnlyOneTest() {
    this.begin();

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, failureOf(this.begin()));
  }

  @Test
  @DisplayName("A checkpoint or an end without a run is refused")
  void checkpointAndEndWithoutARunAreRefused() {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        failureOf(this.runService.checkpoint(this.context, "opened", false)));
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        failureOf(this.runService.end(this.context, RunStatus.PASS, null, false)));
  }

  @Test
  @DisplayName("A checkpoint without a screenshot reports the published sequence and game tick")
  void checkpointWithoutAScreenshotReportsTheSequence() {
    this.begin();
    JsonObject checkpoint =
        CommandFixtures.resultOf(this.runService.checkpoint(this.context, "opened", false));

    Assertions.assertEquals("opened", checkpoint.get("name").getAsString());
    Assertions.assertEquals(1L, checkpoint.get("sequence").getAsLong());
    Assertions.assertEquals(SnapshotFixtures.GAME_TICK, checkpoint.get("gameTick").getAsLong());
    Assertions.assertFalse(checkpoint.has("screenshot"));
  }

  @Test
  @DisplayName("A checkpoint with a screenshot names its file and stores the image")
  void checkpointWithAScreenshotNamesItsFile() throws Exception {
    RunDescriptor descriptor = this.begunRun();
    JsonObject checkpoint =
        CommandFixtures.resultOf(
            this.awaited(this.runService.checkpoint(this.context, "Opened", true)));

    Assertions.assertEquals("checkpoint-01-opened.png", checkpoint.get("screenshot").getAsString());
    Assertions.assertArrayEquals(
        IMAGE,
        Files.readAllBytes(
            this.evidenceWriter.directoryFor(descriptor).resolve("checkpoint-01-opened.png")));
  }

  @Test
  @DisplayName("A passing run without stored evidence answers no path and writes no bundle")
  void passingRunWritesNoBundle() throws IOException {
    this.begin();
    JsonObject ended =
        CommandFixtures.resultOf(this.runService.end(this.context, RunStatus.PASS, null, false));

    Assertions.assertEquals("PASS", ended.get("status").getAsString());
    Assertions.assertFalse(ended.has("evidencePath"));
    Assertions.assertEquals(0, this.runFolders());
    Assertions.assertFalse(this.runService.hasActiveRun());
  }

  @Test
  @DisplayName("A passing run that was asked to keep its evidence writes a bundle")
  void passingRunWithKeepEvidenceWritesABundle() throws Exception {
    this.begin();
    JsonObject ended =
        CommandFixtures.resultOf(
            this.awaited(this.runService.end(this.context, RunStatus.PASS, null, true)));

    Assertions.assertTrue(ended.has("evidencePath"));
    Assertions.assertEquals(1, this.runFolders());
  }

  @Test
  @DisplayName("A passing run that already stored a screenshot keeps its bundle")
  void passingRunWithAStoredScreenshotKeepsItsBundle() throws Exception {
    this.begin();
    this.awaited(this.runService.checkpoint(this.context, "opened", true));
    JsonObject ended =
        CommandFixtures.resultOf(
            this.awaited(this.runService.end(this.context, RunStatus.PASS, null, false)));

    Assertions.assertTrue(ended.has("evidencePath"));
  }

  @Test
  @DisplayName("A failed run writes the bundle with a screenshot, the reason and the counts")
  void failedRunWritesTheBundleWithTheReason() throws Exception {
    RunDescriptor descriptor = this.begunRun();
    this.runService.recordAction(SESSION_ID, "r1", "gui.click", RecordedAction.OUTCOME_OK);
    this.runService.tick(this.runtimeStateService.published(), List.of());
    JsonObject ended =
        CommandFixtures.resultOf(
            this.awaited(
                this.runService.end(
                    this.context, RunStatus.FAIL, "the hotbar stayed empty", false)));

    Path folder = this.evidenceWriter.directoryFor(descriptor);
    Assertions.assertEquals(
        this.evidenceWriter.reportedPath(folder), ended.get("evidencePath").getAsString());
    Assertions.assertArrayEquals(
        IMAGE, Files.readAllBytes(folder.resolve(EvidenceWriter.FILE_SCREENSHOT)));

    JsonObject run = readJson(folder.resolve(EvidenceWriter.FILE_RUN));
    Assertions.assertEquals("FAIL", run.get("status").getAsString());
    Assertions.assertEquals("the hotbar stayed empty", run.get("reason").getAsString());
    Assertions.assertEquals(1, run.getAsJsonObject("counts").get("actions").getAsInt());
    Assertions.assertEquals(1, run.getAsJsonObject("counts").get("snapshots").getAsInt());

    JsonObject failure = readJson(folder.resolve(EvidenceWriter.FILE_FAILURE));
    Assertions.assertEquals(RunFailure.SOURCE_RUN_END, failure.get("source").getAsString());
  }

  @Test
  @DisplayName("The reported evidence path stays relative to the game directory")
  void reportedEvidencePathStaysRelative() throws Exception {
    RunDescriptor descriptor = this.begunRun();
    JsonObject ended =
        CommandFixtures.resultOf(
            this.awaited(this.runService.end(this.context, RunStatus.ABORTED, null, false)));

    String evidencePath = ended.get("evidencePath").getAsString();

    Assertions.assertFalse(Path.of(evidencePath).isAbsolute());
    Assertions.assertTrue(evidencePath.endsWith("/" + EvidenceWriter.directoryName(descriptor)));
  }

  @Test
  @DisplayName("An assertion failure of a session is kept as the failure of its run")
  void assertionFailureIsKeptAsTheFailureOfItsRun() throws Exception {
    RunDescriptor descriptor = this.begunRun();
    this.runService.recordFailure(
        SESSION_ID, RunFailure.SOURCE_ASSERTION, "the screen was closed", null);
    this.awaited(this.runService.end(this.context, RunStatus.FAIL, null, false));

    JsonObject failure =
        readJson(this.evidenceWriter.directoryFor(descriptor).resolve(EvidenceWriter.FILE_FAILURE));

    Assertions.assertEquals(RunFailure.SOURCE_ASSERTION, failure.get("source").getAsString());
    Assertions.assertEquals("the screen was closed", failure.get("reason").getAsString());
  }

  @Test
  @DisplayName("The failure sources naming a command stay spelled like that command")
  void failureSourcesNamingACommandStaySpelledLikeThatCommand() {
    Assertions.assertEquals(AssertStateCommandHandler.COMMAND, RunFailure.SOURCE_ASSERTION);
    Assertions.assertEquals(RunEndCommandHandler.COMMAND, RunFailure.SOURCE_RUN_END);
  }

  @Test
  @DisplayName("Recording an action, a failure or a tick without an active run changes nothing")
  void recordingWithoutAnActiveRunChangesNothing() {
    this.runService.recordAction(SESSION_ID, "r1", "gui.click", RecordedAction.OUTCOME_OK);
    this.runService.recordFailure(SESSION_ID, RunFailure.SOURCE_ASSERTION, "no run", null);
    this.runService.tick(this.runtimeStateService.published(), List.of());

    Assertions.assertFalse(this.runService.hasActiveRun());
    Assertions.assertNull(this.runService.activeRun(SESSION_ID));
  }

  @Test
  @DisplayName("A closed session ends its run as aborted and writes the bundle")
  void closedSessionEndsItsRunAsAborted() throws IOException {
    RunDescriptor descriptor = this.begunRun();
    this.runService.sessionClosed(SESSION_ID);
    this.evidenceWriter.stop();

    Assertions.assertFalse(this.runService.hasActiveRun());
    Assertions.assertEquals(1, this.runFolders());

    Path folder = this.evidenceWriter.directoryFor(descriptor);
    Assertions.assertEquals(
        "ABORTED", readJson(folder.resolve(EvidenceWriter.FILE_RUN)).get("status").getAsString());
    Assertions.assertEquals(
        RunFailure.SOURCE_SESSION_CLOSED,
        readJson(folder.resolve(EvidenceWriter.FILE_FAILURE)).get("source").getAsString());
  }

  @Test
  @DisplayName("A run is refused while evidence is turned off")
  void runIsRefusedWhileEvidenceIsOff() {
    RunService disabled =
        new RunService(
            ToolkitConfig.DEFAULT.with(ConfigKey.EVIDENCE_ENABLED, false),
            this.runtimeStateService,
            this.evidenceWriter,
            null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        failureOf(disabled.begin(this.context, "hotbar", List.of())));
  }

  private CommandResult begin() {
    return this.runService.begin(this.context, "hotbar", List.of("smoke"));
  }

  private RunDescriptor begunRun() {
    Assertions.assertInstanceOf(CommandResult.Ok.class, this.begin());

    return this.runService.activeRun(SESSION_ID);
  }

  private CommandResult awaited(CommandResult result) throws Exception {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().get();
  }

  private int runFolders() throws IOException {
    try (Stream<Path> entries = Files.list(this.evidenceDirectory)) {
      return (int) entries.count();
    }
  }
}
