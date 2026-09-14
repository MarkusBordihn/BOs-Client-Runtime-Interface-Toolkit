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

package de.markusbordihn.clientruntimeinterfacetoolkit.action;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionRuntimeTest {

  private static final ClientAction SELECT_SLOT = new HotbarSelectAction(3);
  private static final ClientAction WALK_FORWARD =
      new PlayerMoveAction(1, 0, false, false, false, 20);
  private static final InputDelivery FORWARD_RELEASED =
      new InputDelivery.PlayerControlState(PlayerControl.FORWARD, false);

  private final RecordingGateway gateway = new RecordingGateway();
  private long nanoTime;

  @Test
  @DisplayName("Answers only once the executed action reached a published snapshot")
  void answersAfterThePublication() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));

    runtime.drain();
    Assertions.assertFalse(answer.isDone());
    Assertions.assertTrue(runtime.awaitsPublication());

    runtime.completePublished(17L);
    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals("a1", result.get("actionId").getAsString());
    Assertions.assertTrue(result.get("accepted").getAsBoolean());
    Assertions.assertEquals(InputFixtures.GAME_TICK, result.get("executedAtTick").getAsLong());
    Assertions.assertEquals(17L, result.get("sequenceAfter").getAsLong());
    Assertions.assertFalse(runtime.awaitsPublication());
  }

  @Test
  @DisplayName("Hands the routed input to the gateway")
  void deliversTheRoutedInput() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, SELECT_SLOT);

    runtime.drain();

    Assertions.assertEquals(
        List.of(new InputDelivery.SelectHotbarSlot(3)), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Refuses every action while no input gateway is installed")
  void refusesWithoutAGateway() {
    ActionRuntime runtime = new ActionRuntime(ToolkitConfig.DEFAULT, null);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        this.failure(runtime.submit(CommandFixtures.context(), SELECT_SLOT)));
  }

  @Test
  @DisplayName("Denies an action on a multiplayer server before it is queued")
  void deniesOnAMultiplayerServer() {
    ActionRuntime runtime = this.runtime();

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        this.failure(
            runtime.submit(CommandFixtures.context(ConnectionMode.MULTIPLAYER), SELECT_SLOT)));
  }

  @Test
  @DisplayName("Accepts an action on a multiplayer server once control is opted in")
  void acceptsOnAMultiplayerServerWhenOptedIn() {
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ToolkitConfig.KEY_ALLOW_MULTIPLAYER_CONTROL, true));

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        runtime.submit(CommandFixtures.context(ConnectionMode.MULTIPLAYER), SELECT_SLOT));
  }

  @Test
  @DisplayName("Denies the chat screen of a multiplayer server when the action runs")
  void deniesTheChatScreenWhenTheActionRuns() {
    this.gateway.environment(InputFixtures.chatScreen(ConnectionMode.MULTIPLAYER));
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ToolkitConfig.KEY_ALLOW_MULTIPLAYER_CONTROL, true));
    CompletableFuture<CommandResult> answer =
        this.deferred(
            runtime.submit(
                CommandFixtures.context(ConnectionMode.MULTIPLAYER), new TextInputAction("hi")));

    runtime.drain();

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, this.failure(answer.join()));
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Refuses an action once the queue is full")
  void refusesAFullQueue() {
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ToolkitConfig.KEY_ACTION_QUEUE_CAPACITY, "1"));
    this.submit(runtime, SELECT_SLOT);

    Assertions.assertEquals(
        ApiErrorCode.QUEUE_FULL, this.failure(this.submit(runtime, SELECT_SLOT)));
  }

  @Test
  @DisplayName("Fails an action that waited past its deadline")
  void failsAnOverdueAction() {
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ToolkitConfig.KEY_ACTION_DEADLINE_MILLIS, "1"));
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));
    this.nanoTime = 2_000_000L;

    runtime.drain();

    Assertions.assertEquals(ApiErrorCode.TIMEOUT, this.failure(answer.join()));
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Executes at most eight actions per drain")
  void executesABoundedBatch() {
    ActionRuntime runtime = this.runtime();
    for (int i = 0; i <= ActionRuntime.MAX_ACTIONS_PER_TICK; i++) {
      this.submit(runtime, SELECT_SLOT);
    }

    runtime.drain();
    Assertions.assertEquals(ActionRuntime.MAX_ACTIONS_PER_TICK, this.gateway.deliveries().size());

    runtime.drain();
    Assertions.assertEquals(
        ActionRuntime.MAX_ACTIONS_PER_TICK + 1, this.gateway.deliveries().size());
  }

  @Test
  @DisplayName("Releases a hold once its lifetime ran out")
  void releasesAnExpiredHold() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, new PlayerMoveAction(1, 0, false, false, false, 2));

    runtime.drain();
    Assertions.assertTrue(
        this.gateway
            .deliveries()
            .contains(new InputDelivery.PlayerControlState(PlayerControl.FORWARD, true)));
    this.gateway.deliveries().clear();

    runtime.drain();
    Assertions.assertEquals(List.of(), this.gateway.deliveries());

    runtime.drain();
    Assertions.assertEquals(List.of(FORWARD_RELEASED), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Releases the holds of a session that closed")
  void releasesTheHoldsOfAClosedSession() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, WALK_FORWARD);
    runtime.drain();
    this.gateway.deliveries().clear();

    runtime.sessionClosed("s1");
    runtime.drain();

    Assertions.assertEquals(List.of(FORWARD_RELEASED), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Releases every hold when the connection mode changes")
  void releasesTheHoldsOnAConnectionModeChange() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, WALK_FORWARD);
    runtime.drain();
    this.gateway.deliveries().clear();

    this.gateway.environment(InputFixtures.menu());
    runtime.drain();

    Assertions.assertEquals(List.of(FORWARD_RELEASED), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Fails the queued actions of a session that closed")
  void failsTheQueuedActionsOfAClosedSession() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));

    runtime.sessionClosed("s1");

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, this.failure(answer.join()));
  }

  @Test
  @DisplayName("Keeps the actions of the other sessions when one closes")
  void keepsTheActionsOfTheOtherSessions() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            runtime.submit(
                CommandFixtures.context("s2", ConnectionMode.SINGLEPLAYER), SELECT_SLOT));

    runtime.sessionClosed("s1");
    runtime.drain();
    runtime.completePublished(1L);

    Assertions.assertInstanceOf(CommandResult.Ok.class, answer.join());
  }

  @Test
  @DisplayName("Releases the holds and fails the pending actions when it stops")
  void stopsCleanly() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, WALK_FORWARD);
    runtime.drain();
    this.gateway.deliveries().clear();
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));

    runtime.stop();

    Assertions.assertEquals(List.of(FORWARD_RELEASED), this.gateway.deliveries());
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, this.failure(answer.join()));
  }

  @Test
  @DisplayName("Reports the virtual cursor in the snapshot")
  void reportsTheVirtualCursor() {
    this.gateway.environment(InputFixtures.screen());
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, new MouseMoveAction(MoveMode.ABSOLUTE, 50.0d, 60.0d));

    runtime.drain();

    Assertions.assertEquals(
        new CursorSnapshot(50.0d, 60.0d, CoordinateSpace.GUI),
        runtime.applyVirtualCursor(RuntimeSnapshot.EMPTY).cursor());
  }

  @Test
  @DisplayName("Leaves the snapshot cursor alone until the virtual cursor moved")
  void leavesTheSnapshotCursorAlone() {
    ActionRuntime runtime = this.runtime();

    Assertions.assertSame(RuntimeSnapshot.EMPTY, runtime.applyVirtualCursor(RuntimeSnapshot.EMPTY));
  }

  private ActionRuntime runtime() {
    return this.runtime(ToolkitConfig.DEFAULT);
  }

  private ActionRuntime runtime(ToolkitConfig config) {
    return new ActionRuntime(config, this.gateway, () -> this.nanoTime);
  }

  private CommandResult submit(ActionRuntime runtime, ClientAction action) {
    return runtime.submit(CommandFixtures.context(), action);
  }

  private CompletableFuture<CommandResult> deferred(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
  }

  private ApiErrorCode failure(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Failed.class, result).error().code();
  }

  private static final class RecordingGateway implements InputGateway {

    private final List<InputDelivery> deliveries = new ArrayList<>();
    private InputEnvironment environment = InputFixtures.world();

    @Override
    public InputEnvironment environment() {
      return this.environment;
    }

    @Override
    public void deliver(InputDelivery delivery) {
      this.deliveries.add(delivery);
    }

    private void environment(InputEnvironment environment) {
      this.environment = environment;
    }

    private List<InputDelivery> deliveries() {
      return this.deliveries;
    }
  }
}
