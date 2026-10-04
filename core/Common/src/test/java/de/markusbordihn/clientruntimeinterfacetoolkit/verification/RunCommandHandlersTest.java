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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.command.CommandHandler;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunCommandHandlersTest {

  private static final byte[] IMAGE = {(byte) 0x89, 'P', 'N', 'G'};

  private final CommandContext context = CommandFixtures.context();
  @TempDir private Path gameDirectory;
  private RunService runService;
  private RunBeginCommandHandler beginHandler;
  private RunCheckpointCommandHandler checkpointHandler;
  private RunEndCommandHandler endHandler;

  private static JsonObject completed(CommandResult result) {
    return CommandFixtures.resultOf(
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future().join());
  }

  @BeforeEach
  void createHandlers() throws IOException {
    RuntimeStateService runtimeStateService = new RuntimeStateService();
    runtimeStateService.publish(SnapshotFixtures.inWorld());
    Path evidenceDirectory =
        Files.createDirectories(this.gameDirectory.resolve(EvidenceWriter.DIRECTORY_NAME));
    this.runService =
        new RunService(
            ToolkitConfig.DEFAULT,
            runtimeStateService,
            new EvidenceWriter(evidenceDirectory, this.gameDirectory, null, 20),
            () -> CompletableFuture.completedFuture(IMAGE));
    this.beginHandler = new RunBeginCommandHandler(this.runService);
    this.checkpointHandler = new RunCheckpointCommandHandler(this.runService);
    this.endHandler = new RunEndCommandHandler(this.runService);
  }

  @AfterEach
  void stopService() {
    this.runService.stop();
  }

  private CommandResult handled(CommandHandler handler, JsonObject params) {
    return CommandFixtures.handled(handler, this.context, params);
  }

  private CommandResult handled(CommandHandler handler, String json) {
    return this.handled(handler, CommandFixtures.params(json));
  }

  private boolean hasActiveRun() {
    return this.runService.activeRun(this.context.session().id()) != null;
  }

  @Test
  @DisplayName("Beginning passes the name and the tags to the run")
  void beginningPassesNameAndTags() {
    JsonObject begun =
        CommandFixtures.resultOf(
            this.handled(this.beginHandler, "{\"name\":\"hotbar\",\"tags\":[\"smoke\",\"ui\"]}"));

    Assertions.assertEquals("hotbar", begun.get("name").getAsString());
    JsonArray tags = begun.getAsJsonArray("tags");
    Assertions.assertEquals(2, tags.size());
    Assertions.assertEquals("ui", tags.get(1).getAsString());
    Assertions.assertTrue(this.hasActiveRun());
  }

  @Test
  @DisplayName("Beginning without a name, with an overlong name or too many tags is invalid")
  void beginningValidatesNameAndTags() {
    JsonArray tooManyTags = new JsonArray();
    for (int i = 0; i <= RunService.MAXIMUM_TAGS; i++) {
      tooManyTags.add("tag" + i);
    }
    JsonObject tooManyTagsParams = CommandFixtures.params("name", "hotbar");
    tooManyTagsParams.add("tags", tooManyTags);
    JsonObject overlongName =
        CommandFixtures.params("name", "n".repeat(RunService.MAXIMUM_NAME_LENGTH + 1));

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.beginHandler, "{}")));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.beginHandler, overlongName)));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.beginHandler, tooManyTagsParams)));
    Assertions.assertFalse(this.hasActiveRun());
  }

  @Test
  @DisplayName("A checkpoint takes no screenshot unless it asks for one")
  void checkpointTakesAScreenshotOnlyOnRequest() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");

    JsonObject plain =
        CommandFixtures.resultOf(this.handled(this.checkpointHandler, "{\"name\":\"opened\"}"));
    JsonObject withScreenshot =
        completed(
            this.handled(this.checkpointHandler, "{\"name\":\"closed\",\"screenshot\":true}"));

    Assertions.assertEquals("opened", plain.get("name").getAsString());
    Assertions.assertFalse(plain.has("screenshot"));
    Assertions.assertEquals("closed", withScreenshot.get("name").getAsString());
    Assertions.assertTrue(withScreenshot.has("screenshot"));
  }

  @Test
  @DisplayName("A checkpoint without a name or with a screenshot flag that is no flag is invalid")
  void checkpointValidatesItsParameters() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.checkpointHandler, "{}")));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(
            this.handled(this.checkpointHandler, "{\"name\":\"opened\",\"screenshot\":\"x\"}")));
  }

  @Test
  @DisplayName("Ending without a status passes and keeps no evidence")
  void endingWithoutAStatusPasses() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");

    JsonObject ended = CommandFixtures.resultOf(this.handled(this.endHandler, "{}"));

    Assertions.assertEquals("PASS", ended.get("status").getAsString());
    Assertions.assertFalse(ended.has("evidencePath"));
    Assertions.assertFalse(this.hasActiveRun());
  }

  @Test
  @DisplayName("A failed run or a passing one asked to keep evidence writes its evidence")
  void failedOrKeptRunWritesEvidence() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");
    JsonObject failed =
        completed(this.handled(this.endHandler, "{\"status\":\"FAIL\",\"reason\":\"no hotbar\"}"));
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");
    JsonObject kept = completed(this.handled(this.endHandler, "{\"keepEvidence\":true}"));

    Assertions.assertEquals("FAIL", failed.get("status").getAsString());
    Assertions.assertTrue(failed.has("evidencePath"));
    Assertions.assertEquals("PASS", kept.get("status").getAsString());
    Assertions.assertTrue(kept.has("evidencePath"));
  }

  @Test
  @DisplayName("A status is accepted in any case and answered in upper case")
  void statusIgnoresCase() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");

    JsonObject aborted = completed(this.handled(this.endHandler, "{\"status\":\" aborted \"}"));

    Assertions.assertEquals("ABORTED", aborted.get("status").getAsString());
    Assertions.assertFalse(this.hasActiveRun());
  }

  @Test
  @DisplayName("An unknown status or an overlong reason is invalid and keeps the run active")
  void endingValidatesStatusAndReason() {
    this.handled(this.beginHandler, "{\"name\":\"hotbar\"}");
    JsonObject overlongReason =
        CommandFixtures.params(
            "reason", "r".repeat(RunEndCommandHandler.MAXIMUM_REASON_LENGTH + 1));

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.endHandler, "{\"status\":\"MAYBE\"}")));
    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        CommandFixtures.errorCodeOf(this.handled(this.endHandler, overlongReason)));
    Assertions.assertTrue(this.hasActiveRun());
  }
}
