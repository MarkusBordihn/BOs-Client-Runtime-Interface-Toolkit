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

package de.markusbordihn.clientruntimeinterfacetoolkit.wait;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.condition.ClientInspectors;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandContext;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.ConditionSet;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.ToolkitEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockAvailability;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockStateSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityListSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntityQuery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.EntitySnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.event.ChatMessageQueue;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.CaptureSchedule;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ClientTaskExecutor;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.BlockInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.EntityInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.LocalProfileService;
import de.markusbordihn.clientruntimeinterfacetoolkit.state.RuntimeStateService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WaitServiceTest {

  private static final String DECLARED_EXTENSION_EVENT = "sample_addon.done";

  private static final int TIMEOUT_MILLIS = 1000;

  private static final BlockPositionSnapshot LEVER_POSITION = new BlockPositionSnapshot(-4, 64, 7);
  private static final EntitySnapshot VILLAGER =
      SnapshotFixtures.entity("00000000-0000-0000-0000-000000000001", "minecraft:villager", 3.5d);

  private final AtomicLong clock = new AtomicLong();
  private final RuntimeStateService runtimeStateService = new RuntimeStateService();
  private final CountingScreenInspector screenInspector = new CountingScreenInspector();
  private final CommandContext context = CommandFixtures.context();
  private final Map<BlockPositionSnapshot, BlockStateSnapshot> blocks = new HashMap<>();
  private final List<EntitySnapshot> entities = new ArrayList<>();

  private WaitService waitService;

  @BeforeEach
  void publishFirstSnapshot() {
    this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.waitService =
        this.waitService(this.screenInspector, this::inspectBlock, this::inspectEntity);
  }

  @Test
  @DisplayName("A condition that already holds is answered without waiting")
  void conditionThatAlreadyHoldsIsAnsweredWithoutWaiting() {
    JsonObject result =
        CommandFixtures.resultOf(this.submit(new StateCondition.WorldLoaded(true), TIMEOUT_MILLIS));

    Assertions.assertTrue(result.get("satisfied").getAsBoolean());
    Assertions.assertEquals(0L, result.get("elapsedMillis").getAsLong());
    Assertions.assertFalse(this.waitService.hasPending());
  }

  @Test
  @DisplayName("A widget condition waits for the next tick so the screen can be inspected")
  void widgetConditionWaitsForTheNextTick() {
    CommandResult result = this.submit(this.presentWidget(), TIMEOUT_MILLIS);

    Assertions.assertInstanceOf(CommandResult.Deferred.class, result);
    Assertions.assertTrue(this.waitService.hasPending());
  }

  @Test
  @DisplayName("A widget condition is refused while no screen inspector is installed")
  void widgetConditionIsRefusedWithoutScreenInspector() {
    this.waitService = this.waitService(null, this::inspectBlock, this::inspectEntity);

    this.assertFailed(
        this.submit(this.presentWidget(), TIMEOUT_MILLIS), ApiErrorCode.CAPABILITY_UNAVAILABLE);
  }

  @Test
  @DisplayName("A block condition waits until the inspected block has the named properties")
  void blockConditionWaitsForTheNamedProperties() {
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(this.poweredLever(), TIMEOUT_MILLIS));

    this.evaluate(List.of());
    Assertions.assertNull(future.getNow(null));

    this.blocks.put(LEVER_POSITION, this.lever("false"));
    this.evaluate(List.of());
    Assertions.assertNull(future.getNow(null));

    this.blocks.put(LEVER_POSITION, this.lever("true"));
    this.evaluate(List.of());
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("A block condition is refused while no block inspector is installed")
  void blockConditionIsRefusedWithoutBlockInspector() {
    this.waitService = this.waitService(this.screenInspector, null, this::inspectEntity);

    this.assertFailed(
        this.submit(this.poweredLever(), TIMEOUT_MILLIS), ApiErrorCode.CAPABILITY_UNAVAILABLE);
  }

  @Test
  @DisplayName("An entity condition waits until a matching entity appears")
  void entityConditionWaitsUntilTheEntityAppears() {
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(this.villagerPresent(true), TIMEOUT_MILLIS));

    this.evaluate(List.of());
    Assertions.assertNull(future.getNow(null));

    this.entities.add(VILLAGER);
    this.evaluate(List.of());
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("An absent entity condition waits until no matching entity is left")
  void absentEntityConditionWaitsUntilTheEntityIsGone() {
    this.entities.add(VILLAGER);
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(this.villagerPresent(false), TIMEOUT_MILLIS));

    this.evaluate(List.of());
    Assertions.assertNull(future.getNow(null));

    this.entities.clear();
    this.evaluate(List.of());
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("An entity condition is refused while no entity inspector is installed")
  void entityConditionIsRefusedWithoutEntityInspector() {
    this.waitService = this.waitService(this.screenInspector, this::inspectBlock, null);

    this.assertFailed(
        this.submit(this.villagerPresent(true), TIMEOUT_MILLIS),
        ApiErrorCode.CAPABILITY_UNAVAILABLE);
  }

  @Test
  @DisplayName("A movement wait counts from the position at the request")
  void movementWaitCountsFromThePositionAtTheRequest() {
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(new StateCondition.MovedBeyond(2.0, null), TIMEOUT_MILLIS));

    this.evaluate(List.of());
    Assertions.assertFalse(future.isDone());

    PlayerSnapshot player = SnapshotFixtures.player();
    PlayerSnapshot movedPlayer =
        SnapshotFixtures.player(
            new PositionSnapshot(15.0, 64.0, -7.25), player.vitals(), player.movement());
    RuntimeSnapshot published =
        this.runtimeStateService.publish(
            SnapshotFixtures.snapshot(
                SnapshotFixtures.SEQUENCE,
                ConnectionMode.SINGLEPLAYER,
                movedPlayer,
                SnapshotFixtures.hotbar(),
                SnapshotFixtures.containerScreen()));
    this.waitService.evaluate(published, List.of());

    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("A movement wait without a player is refused")
  void movementWaitWithoutPlayerIsRefused() {
    this.runtimeStateService.publish(SnapshotFixtures.atMenu());

    this.assertFailed(
        this.submit(new StateCondition.MovedBeyond(2.0, null), TIMEOUT_MILLIS),
        ApiErrorCode.CAPABILITY_UNAVAILABLE);
    Assertions.assertFalse(this.waitService.hasPending());
  }

  @Test
  @DisplayName("A pending wait is completed by a later snapshot")
  void pendingWaitIsCompletedByLaterSnapshot() {
    long startedSequence = this.runtimeStateService.published().sequence();
    CompletableFuture<CommandResult> future =
        this.deferred(
            this.submit(new StateCondition.SequenceAbove(startedSequence), TIMEOUT_MILLIS));

    this.clock.set(TimeUnit.MILLISECONDS.toNanos(250));
    this.evaluate(List.of());

    JsonObject result = CommandFixtures.resultOf(future.getNow(null));
    Assertions.assertEquals(startedSequence + 1L, result.get("sequence").getAsLong());
    Assertions.assertEquals(250L, result.get("elapsedMillis").getAsLong());
    Assertions.assertFalse(this.waitService.hasPending());
  }

  @Test
  @DisplayName("An event condition only counts the events seen since the wait started")
  void eventConditionCountsEventsSinceTheWaitStarted() {
    CompletableFuture<CommandResult> future =
        this.deferred(
            this.submit(
                StateCondition.EventReceived.of(EventName.of(EventFamily.HOTBAR)),
                TIMEOUT_MILLIS));

    this.evaluate(List.of(EventFixtures.screenChanged(2L)));
    Assertions.assertNull(future.getNow(null));

    this.evaluate(List.of(EventFixtures.event(EventName.HOTBAR_CHANGED, 3L)));
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("A chat message condition only counts the messages arriving after the request")
  void chatMessageConditionCountsMessagesSinceTheWaitStarted() {
    CompletableFuture<CommandResult> future =
        this.deferred(
            this.submit(
                new StateCondition.ChatMessageReceived("joined", null, false), TIMEOUT_MILLIS));
    ChatMessageQueue chatMessageQueue = new ChatMessageQueue();

    chatMessageQueue.offer("Dev joined", true);
    chatMessageQueue.offer("Dev left", false);
    this.evaluate(chatMessageQueue.drain(2L, SnapshotFixtures.GAME_TICK));
    Assertions.assertNull(future.getNow(null));

    chatMessageQueue.offer("Dev joined the game", false);
    this.evaluate(chatMessageQueue.drain(3L, SnapshotFixtures.GAME_TICK));
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("An event condition naming one event is not satisfied by a sibling")
  void eventConditionNamingOneEventIsNotSatisfiedBySibling() {
    CompletableFuture<CommandResult> future =
        this.deferred(
            this.submit(
                StateCondition.EventReceived.of(Set.of(EventName.WORLD_CHANGED)), TIMEOUT_MILLIS));

    this.evaluate(List.of(EventFixtures.event(EventName.WORLD_TIME_CHANGED, 2L)));
    Assertions.assertNull(future.getNow(null));

    this.evaluate(List.of(EventFixtures.event(EventName.WORLD_CHANGED, 3L)));
    Assertions.assertTrue(
        CommandFixtures.resultOf(future.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("An overdue wait is answered with a timeout error")
  void overdueWaitIsAnsweredWithTimeout() {
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));

    this.waitService.expireOverdue();
    Assertions.assertNull(future.getNow(null));

    this.clock.set(TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MILLIS));
    this.waitService.expireOverdue();

    this.assertFailed(future.getNow(null), ApiErrorCode.TIMEOUT);
    Assertions.assertFalse(this.waitService.hasPending());
  }

  @Test
  @DisplayName("A session cannot wait on more conditions than the limit allows")
  void sessionCannotWaitOnMoreConditionsThanTheLimit() {
    for (int wait = 0; wait < WaitService.MAX_PENDING_WAITS_PER_SESSION; wait++) {
      Assertions.assertInstanceOf(
          CommandResult.Deferred.class,
          this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));
    }

    this.assertFailed(
        this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS),
        ApiErrorCode.QUEUE_FULL);
  }

  @Test
  @DisplayName("A closed session only loses its own waits")
  void closedSessionOnlyLosesItsOwnWaits() {
    CompletableFuture<CommandResult> own =
        this.deferred(this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));
    CompletableFuture<CommandResult> other =
        this.deferred(
            this.waitService.submit(
                CommandFixtures.context("s2", ConnectionMode.SINGLEPLAYER),
                this.conditions(new StateCondition.WorldLoaded(false)),
                Set.of(),
                TIMEOUT_MILLIS));

    this.waitService.sessionClosed(this.context.session().id());

    this.assertFailed(own.getNow(null), ApiErrorCode.POLICY_DENIED);
    Assertions.assertNull(other.getNow(null));
  }

  @Test
  @DisplayName("Cancelling ends only the pending waits of the calling session")
  void cancelEndsOnlyThePendingWaitsOfTheCallingSession() {
    CompletableFuture<CommandResult> first =
        this.deferred(this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));
    CompletableFuture<CommandResult> second =
        this.deferred(this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));
    CompletableFuture<CommandResult> other =
        this.deferred(
            this.waitService.submit(
                CommandFixtures.context("s2", ConnectionMode.SINGLEPLAYER),
                this.conditions(new StateCondition.WorldLoaded(false)),
                Set.of(),
                TIMEOUT_MILLIS));

    Assertions.assertEquals(2, this.waitService.cancel(this.context.session().id()));
    Assertions.assertEquals(0, this.waitService.cancel(this.context.session().id()));

    this.assertFailed(first.getNow(null), ApiErrorCode.POLICY_DENIED);
    this.assertFailed(second.getNow(null), ApiErrorCode.POLICY_DENIED);
    Assertions.assertNull(other.getNow(null));
  }

  @Test
  @DisplayName("Stopping answers every pending wait")
  void stoppingAnswersEveryPendingWait() {
    CompletableFuture<CommandResult> future =
        this.deferred(this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS));

    this.waitService.stop();

    this.assertFailed(future.getNow(null), ApiErrorCode.CAPABILITY_UNAVAILABLE);
    Assertions.assertFalse(this.waitService.hasPending());
  }

  @Test
  @DisplayName("The open screen is inspected only every fifth tick")
  void openScreenIsInspectedOnlyEveryFifthTick() {
    this.submit(this.widgetWithText("Nowhere"), TIMEOUT_MILLIS);
    for (int tick = 0; tick < 10; tick++) {
      this.evaluate(List.of());
    }

    Assertions.assertEquals(2, this.screenInspector.inspections);
  }

  @Test
  @DisplayName("A newly opened screen is inspected on the tick it opens")
  void newlyOpenedScreenIsInspectedAtOnce() {
    this.submit(this.widgetWithText("Nowhere"), TIMEOUT_MILLIS);
    this.evaluate(List.of());
    this.evaluate(List.of());
    RuntimeSnapshot published = this.runtimeStateService.publish(SnapshotFixtures.atMenu());
    this.waitService.evaluate(published, List.of());

    Assertions.assertEquals(2, this.screenInspector.inspections);
  }

  @Test
  @DisplayName("No screen is inspected while no wait asks for one")
  void noScreenIsInspectedWithoutWidgetCondition() {
    this.submit(new StateCondition.WorldLoaded(false), TIMEOUT_MILLIS);
    this.evaluate(List.of());

    Assertions.assertEquals(0, this.screenInspector.inspections);
  }

  private WaitService waitService(
      ScreenInspector screenInspector,
      BlockInspector blockInspector,
      EntityInspector entityInspector) {
    return new WaitService(
        ToolkitConfig.DEFAULT,
        this.runtimeStateService,
        new LocalProfileService(),
        new CaptureSchedule(),
        new ClientInspectors(screenInspector, blockInspector, entityInspector),
        new ClientTaskExecutor(),
        DECLARED_EXTENSION_EVENT::equals,
        this.clock::get);
  }

  private CommandResult submit(StateCondition condition, int timeoutMillis) {
    return this.waitService.submit(
        this.context, this.conditions(condition), Set.of(), timeoutMillis);
  }

  private ConditionSet conditions(StateCondition condition) {
    return new ConditionSet(List.of(condition), true);
  }

  private BlockStateSnapshot inspectBlock(BlockPositionSnapshot position) {
    return this.blocks.getOrDefault(
        position, BlockStateSnapshot.unavailable(position, BlockAvailability.UNLOADED));
  }

  private EntityListSnapshot inspectEntity(EntityQuery query) {
    return EntityInspector.nearest(this.entities, query);
  }

  private StateCondition villagerPresent(boolean present) {
    return new StateCondition.EntityPresent(
        new EntityQuery(EntityQuery.DEFAULT_RADIUS, "minecraft:villager", null, 1), present);
  }

  private BlockStateSnapshot lever(String powered) {
    return new BlockStateSnapshot(
        LEVER_POSITION,
        BlockAvailability.LOADED,
        "minecraft:lever",
        Map.of("face", "wall", "facing", "north", "powered", powered));
  }

  private StateCondition poweredLever() {
    return new StateCondition.BlockStateIs(
        LEVER_POSITION, "minecraft:lever", Map.of("powered", "true"));
  }

  private StateCondition presentWidget() {
    return this.widgetWithText(GuiFixtures.BUTTON_TEXT);
  }

  private StateCondition widgetWithText(String text) {
    return new StateCondition.WidgetPresent(
        new WidgetTarget.ByText(text, WidgetTarget.NO_INDEX), null);
  }

  private void evaluate(List<ToolkitEvent> events) {
    RuntimeSnapshot published = this.runtimeStateService.publish(SnapshotFixtures.inWorld());
    this.waitService.evaluate(published, events);
  }

  private CompletableFuture<CommandResult> deferred(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
  }

  private void assertFailed(CommandResult result, ApiErrorCode code) {
    CommandResult.Failed failed = Assertions.assertInstanceOf(CommandResult.Failed.class, result);
    Assertions.assertEquals(code, failed.error().code());
  }

  private static final class CountingScreenInspector implements ScreenInspector {

    private int inspections;

    @Override
    public GuiSnapshot inspect(GuiQuery query) {
      this.inspections++;
      return GuiFixtures.screen();
    }
  }

  @Test
  @DisplayName("An extension event condition completes on the declared event or its family")
  void extensionEventConditionCompletesOnTheDeclaredEvent() {
    CompletableFuture<CommandResult> named =
        this.deferred(
            this.submit(
                new StateCondition.EventReceived(Set.of(DECLARED_EXTENSION_EVENT)),
                TIMEOUT_MILLIS));
    CompletableFuture<CommandResult> family =
        this.deferred(
            this.submit(
                StateCondition.EventReceived.of(EventName.of(EventFamily.EXTENSION)),
                TIMEOUT_MILLIS));

    this.evaluate(List.of(EventFixtures.event(EventName.HOTBAR_CHANGED, 2L)));
    Assertions.assertNull(named.getNow(null));
    Assertions.assertNull(family.getNow(null));

    this.evaluate(
        List.of(
            new ToolkitEvent(
                EventName.EXTENSION_EVENT,
                DECLARED_EXTENSION_EVENT,
                3L,
                SnapshotFixtures.GAME_TICK,
                new JsonObject(),
                false)));
    Assertions.assertTrue(
        CommandFixtures.resultOf(named.getNow(null)).get("satisfied").getAsBoolean());
    Assertions.assertTrue(
        CommandFixtures.resultOf(family.getNow(null)).get("satisfied").getAsBoolean());
  }

  @Test
  @DisplayName("An extension event no extension declares is refused")
  void undeclaredExtensionEventIsRefused() {
    CommandResult result =
        this.submit(
            new StateCondition.EventReceived(Set.of("sample_addon.unknown")), TIMEOUT_MILLIS);

    Assertions.assertEquals(
        ApiErrorCode.INVALID_PARAMS,
        Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code());
    Assertions.assertFalse(this.waitService.hasPending());
  }
}
