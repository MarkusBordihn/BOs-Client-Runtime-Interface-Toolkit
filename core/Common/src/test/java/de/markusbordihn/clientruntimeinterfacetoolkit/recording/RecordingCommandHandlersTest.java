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

package de.markusbordihn.clientruntimeinterfacetoolkit.recording;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingDisplayMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.recording.RecordingPreset;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.RunService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecordingCommandHandlersTest {

  private final CommandContext context = CommandFixtures.context();
  private final FakeRecordingProvider builtIn = new FakeRecordingProvider("built-in");
  private final FakeRecordingProvider other = new FakeRecordingProvider("other");
  private final FakeRecordingDisplayController displayController =
      new FakeRecordingDisplayController();
  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  private final RecordingDisplayService displayService =
      new RecordingDisplayService(
          this.clientTaskExecutor, this.displayController, RecordingDisplayMode.BORDERLESS);
  private final RecordingRegistry registry =
      new RecordingRegistry(this.builtIn, status -> {}, this.displayService::release);
  @TempDir private Path gameDirectory;
  private RunService runService;
  private RecordingStartCommandHandler startHandler;
  private RecordingMarkerCommandHandler markerHandler;
  private RecordingSelectCommandHandler selectHandler;

  private static JsonObject completed(CommandResult result) {
    return CommandFixtures.resultOf(
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join());
  }

  @BeforeEach
  void createHandlers() throws IOException {
    this.registry.register(this.other);
    RuntimeStateService runtimeStateService = new RuntimeStateService();
    runtimeStateService.publish(SnapshotFixtures.inWorld());
    Path evidenceDirectory =
        Files.createDirectories(this.gameDirectory.resolve(EvidenceWriter.DIRECTORY_NAME));
    this.runService =
        new RunService(
            ToolkitConfig.DEFAULT,
            runtimeStateService,
            new EvidenceWriter(evidenceDirectory, this.gameDirectory, null, 20),
            () -> CompletableFuture.completedFuture(new byte[0]));
    this.startHandler =
        new RecordingStartCommandHandler(
            this.registry, this.runService, this.displayService, RecordingPreset.FULL_HD);
    this.markerHandler = new RecordingMarkerCommandHandler(this.registry, this.runService);
    this.selectHandler = new RecordingSelectCommandHandler(this.registry);
  }

  @AfterEach
  void stopService() {
    this.runService.stop();
  }

  private String beginRun() {
    return CommandFixtures.resultOf(this.runService.begin(this.context, "hotbar", List.of()))
        .get("runId")
        .getAsString();
  }

  @Test
  @DisplayName("Starting records the run with the preferred provider and lists all providers")
  void startingRecordsTheRun() {
    String runId = this.beginRun();

    JsonObject started =
        completed(CommandFixtures.handled(this.startHandler, this.context, new JsonObject()));

    Assertions.assertEquals("built-in", started.get("provider").getAsString());
    Assertions.assertEquals("active", started.get("state").getAsString());
    Assertions.assertEquals(runId, started.get("runId").getAsString());
    Assertions.assertEquals(2, started.getAsJsonArray("providers").size());
    Assertions.assertEquals("unchanged", started.get("preset").getAsString());
    Assertions.assertTrue(started.get("displayMode").isJsonNull());
    Assertions.assertTrue(this.registry.isRecording());
    Assertions.assertNull(this.displayController.takenPreset);
  }

  @Test
  @DisplayName("A preset is refused for a provider that only records frames")
  void presetIsRefusedForAFramesOnlyProvider() {
    this.beginRun();

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.startHandler, this.context, CommandFixtures.params("preset", "1080p"))));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A game window recording takes the display over and gives it back on stop")
  void gameWindowRecordingTakesTheDisplayOver() {
    this.other.recordsGameWindow = true;
    this.beginRun();

    CommandResult result =
        CommandFixtures.handled(
            this.startHandler, this.context, CommandFixtures.params("provider", "other"));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);
    JsonObject started = completed(result);
    this.registry.stop().join();
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals("1080p", started.get("preset").getAsString());
    Assertions.assertEquals("borderless", started.get("displayMode").getAsString());
    Assertions.assertEquals(RecordingPreset.FULL_HD, this.displayController.takenPreset);
    Assertions.assertTrue(this.displayController.released);
  }

  @Test
  @DisplayName("A refused display starts no recording")
  void refusedDisplayStartsNoRecording() {
    this.other.recordsGameWindow = true;
    this.displayController.refusal = "The monitor is too small.";
    this.beginRun();

    CommandResult result =
        CommandFixtures.handled(
            this.startHandler, this.context, CommandFixtures.params("provider", "other"));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join()));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("A minimized game window starts no recording, even with an unchanged preset")
  void minimizedGameWindowStartsNoRecording() {
    this.other.recordsGameWindow = true;
    this.displayController.minimized = true;
    this.beginRun();

    CommandResult result =
        CommandFixtures.handled(
            this.startHandler,
            this.context,
            CommandFixtures.params("{\"provider\": \"other\", \"preset\": \"unchanged\"}"));
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        CommandFixtures.errorCodeOf(
            Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join()));
    Assertions.assertFalse(this.registry.isRecording());
    Assertions.assertNull(this.displayController.takenPreset);
  }

  @Test
  @DisplayName("A minimized game window does not block a provider that only records frames")
  void minimizedGameWindowDoesNotBlockAFramesOnlyProvider() {
    this.displayController.minimized = true;
    this.beginRun();

    completed(CommandFixtures.handled(this.startHandler, this.context, new JsonObject()));

    Assertions.assertTrue(this.registry.isRecording());
  }

  @Test
  @DisplayName("Starting needs an active run of the session")
  void startingNeedsAnActiveRun() {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.startHandler, this.context, new JsonObject())));
    Assertions.assertFalse(this.registry.isRecording());
  }

  @Test
  @DisplayName("Starting an unknown or overlong provider is refused before the run is checked")
  void startingAnUnknownProviderIsRefused() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.startHandler, this.context, CommandFixtures.params("provider", "missing"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.startHandler,
                this.context,
                CommandFixtures.params(
                    "provider",
                    "p".repeat(RecordingStartCommandHandler.MAXIMUM_PROVIDER_LENGTH + 1)))));
  }

  @Test
  @DisplayName("A marker names its label and keeps the evidence of a passing run")
  void markerKeepsTheEvidenceOfAPassingRun() {
    this.beginRun();
    completed(CommandFixtures.handled(this.startHandler, this.context, new JsonObject()));

    JsonObject marked =
        completed(
            CommandFixtures.handled(
                this.markerHandler, this.context, CommandFixtures.params("label", "click")));
    JsonObject ended = completed(this.runService.end(this.context, RunStatus.PASS, null, false));

    Assertions.assertEquals("click", marked.get("label").getAsString());
    Assertions.assertEquals(1, marked.get("markers").getAsInt());
    Assertions.assertTrue(ended.has("evidencePath"));
  }

  @Test
  @DisplayName("A marker without a recording is denied and one without a label is invalid")
  void markerNeedsARecordingAndALabel() {
    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.markerHandler, this.context, CommandFixtures.params("label", "click"))));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(this.markerHandler, this.context, new JsonObject())));
  }

  @Test
  @DisplayName("Selecting a provider makes it record the next run started without a name")
  void selectedProviderRecordsTheNextRun() {
    JsonObject selected =
        CommandFixtures.resultOf(
            CommandFixtures.handled(
                this.selectHandler, this.context, CommandFixtures.params("provider", "other")));
    this.beginRun();
    JsonObject started =
        completed(CommandFixtures.handled(this.startHandler, this.context, new JsonObject()));

    Assertions.assertEquals("other", selected.get("provider").getAsString());
    Assertions.assertEquals("idle", selected.get("state").getAsString());
    Assertions.assertEquals("other", started.get("provider").getAsString());
  }

  @Test
  @DisplayName("Selecting an unknown provider or one during a recording is refused")
  void selectingIsRefusedForUnknownProvidersAndDuringARecording() {
    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.selectHandler, this.context, CommandFixtures.params("provider", "missing"))));

    this.beginRun();
    completed(CommandFixtures.handled(this.startHandler, this.context, new JsonObject()));

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        CommandFixtures.errorCodeOf(
            CommandFixtures.handled(
                this.selectHandler, this.context, CommandFixtures.params("provider", "other"))));
    Assertions.assertNull(this.registry.selectedProviderId());
  }
}
