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
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.runtime.ThreadAffinity;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.verification.RunStatus;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import de.markusbordihn.clientruntimeinterfacetoolkit.verification.evidence.EvidenceWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AssertionServiceTest {

  private static final String SESSION_ID = "s1";
  private static final BlockPositionSnapshot LEVER_POSITION = new BlockPositionSnapshot(-4, 64, 7);
  private static final EntitySnapshot VILLAGER =
      SnapshotFixtures.entity("00000000-0000-0000-0000-000000000001", "minecraft:villager", 3.5d);

  private final CommandContext context =
      CommandFixtures.context(SESSION_ID, ConnectionMode.SINGLEPLAYER);
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final CaptureSchedule captureSchedule = new CaptureSchedule();
  private final ClientTaskExecutor clientTaskExecutor = new ClientTaskExecutor();
  @TempDir private Path gameDirectory;
  private RunService runService;
  private AssertionService assertionService;

  @BeforeEach
  void createService() throws IOException {
    Path evidenceDirectory =
        Files.createDirectories(
            this.gameDirectory
                .resolve("config")
                .resolve("client_runtime_interface_toolkit")
                .resolve(EvidenceWriter.DIRECTORY_NAME));
    this.runService =
        new RunService(
            ToolkitConfig.DEFAULT,
            this.runtimeStateService,
            new EvidenceWriter(evidenceDirectory, this.gameDirectory, null, 20),
            () -> CompletableFuture.completedFuture(new byte[0]));
    this.assertionService =
        new AssertionService(
            ToolkitConfig.DEFAULT,
            this.runtimeStateService,
            this.clientTaskExecutor,
            this.captureSchedule,
            new ClientInspectors(
                null,
                position ->
                    new BlockStateSnapshot(
                        position,
                        BlockAvailability.LOADED,
                        "minecraft:lever",
                        Map.of("face", "wall", "powered", "false")),
                query -> EntityInspector.nearest(List.of(VILLAGER), query)),
            this.runService);
  }

  @AfterEach
  void stopService() {
    this.runService.stop();
  }

  @Test
  @DisplayName("A condition that watches a span of time is refused")
  void conditionWatchingASpanOfTimeIsRefused() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    for (StateCondition condition :
        List.<StateCondition>of(
            new StateCondition.Settled(5L),
            new StateCondition.TicksElapsed(5L),
            new StateCondition.PlayerStill(5L, 0L),
            StateCondition.EventReceived.of(Set.of(EventName.SCREEN_CHANGED)),
            new StateCondition.ChatMessageReceived("joined", null, null))) {
      CommandResult result =
          this.assertionService.evaluate(this.context, this.all(condition), true);

      Assertions.assertInstanceOf(CommandResult.Failed.class, result);
      Assertions.assertEquals(
          ApiErrorCode.INVALID_PARAMS, ((CommandResult.Failed) result).error().code());
      Assertions.assertEquals(
          "assert.state reads the current state only, eventReceived, chatMessage, movedBeyond,"
              + " ticksElapsed, settled and playerStill need wait.until.",
          ((CommandResult.Failed) result).error().message());
    }
  }

  @Test
  @DisplayName("A condition on an inventory slot waits for the next capture with an inventory")
  void inventoryConditionWaitsForTheNextCapture() {
    this.runtimeStateService.publish(
        SnapshotFixtures.snapshot(
            SnapshotFixtures.SEQUENCE,
            ConnectionMode.SINGLEPLAYER,
            SnapshotFixtures.player(),
            SnapshotFixtures.hotbar(),
            SnapshotFixtures.containerScreen()));

    CommandResult result =
        this.assertionService.evaluate(
            this.context,
            this.all(new StateCondition.ItemInSlot(13, "minecraft:cobblestone", 42)),
            true);

    Assertions.assertTrue(this.captureSchedule.inventoryDemanded(Set.of(), Set.of()));

    CompletableFuture<CommandResult> deferred =
        Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
    Assertions.assertFalse(deferred.isDone());

    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    JsonObject answer =
        Assertions.assertInstanceOf(CommandResult.Ok.class, deferred.join())
            .result()
            .getAsJsonObject();
    Assertions.assertTrue(
        answer.getAsJsonArray("conditions").get(0).getAsJsonObject().get("matched").getAsBoolean());
  }

  @Test
  @DisplayName("A condition on a hotbar slot is answered without an inventory")
  void hotbarConditionIsAnsweredWithoutAnInventory() {
    this.runtimeStateService.publish(
        SnapshotFixtures.snapshot(
            SnapshotFixtures.SEQUENCE,
            ConnectionMode.SINGLEPLAYER,
            SnapshotFixtures.player(),
            SnapshotFixtures.hotbar(),
            SnapshotFixtures.containerScreen()));

    CommandResult result =
        this.assertionService.evaluate(
            this.context,
            this.all(new StateCondition.ItemInSlot(0, "minecraft:stone_sword", 1)),
            true);

    Assertions.assertFalse(this.captureSchedule.inventoryDemanded(Set.of(), Set.of()));
    Assertions.assertTrue(
        Assertions.assertInstanceOf(CommandResult.Ok.class, result)
            .result()
            .getAsJsonObject()
            .getAsJsonArray("conditions")
            .get(0)
            .getAsJsonObject()
            .get("matched")
            .getAsBoolean());
  }

  @Test
  @DisplayName("A block condition is checked against the block read on the client tick")
  void blockConditionIsCheckedOnTheClientTick() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    CompletableFuture<CommandResult> matching =
        this.deferred(Map.of("face", "wall"), "minecraft:lever");
    CompletableFuture<CommandResult> differing =
        this.deferred(Map.of("powered", "true"), "minecraft:lever");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertInstanceOf(CommandResult.Ok.class, matching.join());
    CommandResult.Failed failed =
        Assertions.assertInstanceOf(CommandResult.Failed.class, differing.join());
    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, failed.error().code());
  }

  @Test
  @DisplayName("An entity condition is checked against the entities read on the client tick")
  void entityConditionIsCheckedOnTheClientTick() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());

    CompletableFuture<CommandResult> villager = this.deferredEntity("minecraft:villager");
    CompletableFuture<CommandResult> zombie = this.deferredEntity("minecraft:zombie");
    this.clientTaskExecutor.drain(ThreadAffinity.CLIENT_TICK);

    Assertions.assertInstanceOf(CommandResult.Ok.class, villager.join());
    CommandResult.Failed failed =
        Assertions.assertInstanceOf(CommandResult.Failed.class, zombie.join());
    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, failed.error().code());
  }

  private CompletableFuture<CommandResult> deferredEntity(String type) {
    CommandResult result =
        this.assertionService.evaluate(
            this.context,
            this.all(
                new StateCondition.EntityPresent(
                    new EntityQuery(EntityQuery.DEFAULT_RADIUS, type, null, 1), true)),
            true);

    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
  }

  private CompletableFuture<CommandResult> deferred(Map<String, String> properties, String id) {
    CommandResult result =
        this.assertionService.evaluate(
            this.context,
            this.all(new StateCondition.BlockStateIs(LEVER_POSITION, id, properties)),
            true);

    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
  }

  private ConditionSet all(StateCondition condition) {
    return new ConditionSet(List.of(condition), true);
  }

  @Test
  @DisplayName("Only a recording check becomes the failure of the open run")
  void onlyARecordingCheckBecomesTheFailureOfTheRun() throws IOException {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.runService.begin(this.context, "walkthrough", List.of());

    this.assertionService.evaluate(
        this.context, this.all(new StateCondition.HotbarSlotIs(7)), false);
    this.assertionService.evaluate(
        this.context, this.all(new StateCondition.DimensionIs("minecraft:the_end")), true);
    CommandResult.Deferred ended =
        Assertions.assertInstanceOf(
            CommandResult.Deferred.class,
            this.runService.end(this.context, RunStatus.FAIL, "failed", true));
    ended.future().join();

    try (Stream<Path> files = Files.walk(this.gameDirectory)) {
      Path failure =
          files
              .filter(file -> file.getFileName().toString().equals(EvidenceWriter.FILE_FAILURE))
              .findFirst()
              .orElseThrow();
      String recorded = Files.readString(failure);
      Assertions.assertTrue(recorded.contains("minecraft:the_end"), recorded);
      Assertions.assertFalse(recorded.contains("hotbarSlot"), recorded);
    }
  }
}
