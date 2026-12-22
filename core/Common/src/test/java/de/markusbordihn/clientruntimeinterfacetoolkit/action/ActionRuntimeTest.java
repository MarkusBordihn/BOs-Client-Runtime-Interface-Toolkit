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

import static de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures.errorCodeOf;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.ClientAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiClickAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.GuiCloseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.HotbarSelectAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.KeyInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseButtonAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.MouseMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.PlayerMoveAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.TextInputAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiError;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.command.CommandResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.condition.StateCondition;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ConfigKey;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.GuiSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.gui.WidgetTarget;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.CursorMotion;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.Easing;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputDelivery;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputEnvironment;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.InputFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeyBindingResolution;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.KeySource;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MouseButton;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.PlayerControl;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.security.ConnectionMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CoordinateSpace;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.CursorSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.PresentationSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.RuntimeSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.SnapshotFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.WindowSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.gui.ScreenInspector;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.CameraTurn;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.InputGateway;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
  private static final WidgetTarget DONE_BUTTON = new WidgetTarget.ById(GuiFixtures.BUTTON_ID);
  private static final ClientAction CLICK_DONE =
      new GuiClickAction(
          DONE_BUTTON,
          MouseButton.LEFT,
          List.of(),
          0,
          GuiAction.ANY_SCREEN,
          GuiClickAction.NO_EXPECTED_SCREEN);
  private static final String CHAT_BINDING_NAME = "key.chat";
  private static final String CHAT_KEY_NAME = "t";
  private static final ClientAction PRESS_CHAT_BINDING =
      new KeyInputAction(
          CHAT_BINDING_NAME,
          KeyNames.UNKNOWN_GLFW_KEY_CODE,
          KeySource.BINDING,
          KeyAction.TAP,
          List.of(),
          0);

  private final RecordingGateway gateway = new RecordingGateway();
  private final ScreenInspector inspector = query -> this.gui;
  private GuiSnapshot gui = GuiSnapshot.CLOSED;
  private long nanoTime;

  private static RuntimeSnapshot published(long sequence) {
    return new RuntimeSnapshot(
        sequence,
        Instant.EPOCH,
        null,
        ConnectionMode.SINGLEPLAYER,
        null,
        null,
        null,
        null,
        null,
        SnapshotFixtures.titleScreen(),
        WindowSnapshot.EMPTY,
        CursorSnapshot.ORIGIN,
        PresentationSnapshot.DEFAULT);
  }

  @Test
  @DisplayName("Answers only once the executed action reached a published snapshot")
  void answersAfterThePublication() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));

    runtime.drain();
    Assertions.assertFalse(answer.isDone());
    Assertions.assertTrue(runtime.awaitsPublication());

    runtime.completePublished(published(17L));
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
    ActionRuntime runtime = new ActionRuntime(ToolkitConfig.DEFAULT, null, null, () -> false);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(runtime.submit(CommandFixtures.context(), SELECT_SLOT)));
  }

  @Test
  @DisplayName("Refuses a GUI action while no screen inspector is installed")
  void refusesWithoutAnInspector() {
    ActionRuntime runtime =
        new ActionRuntime(ToolkitConfig.DEFAULT, this.gateway, null, () -> false);

    Assertions.assertEquals(
        ApiErrorCode.CAPABILITY_UNAVAILABLE,
        errorCodeOf(runtime.submit(CommandFixtures.context(), new GuiCloseAction(0))));
  }

  @Test
  @DisplayName("Answers a GUI action with the resolved target and the screen after it ran")
  void answersAGuiActionWithItsTarget() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, CLICK_DONE));

    runtime.drain();
    runtime.completePublished(published(5L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals(
        GuiFixtures.BUTTON_ID, result.getAsJsonObject("target").get("id").getAsString());
    Assertions.assertTrue(result.getAsJsonObject("screenAfter").get("open").getAsBoolean());
  }

  @Test
  @DisplayName("Answers a click that reached the expected screen")
  void answersAClickThatReachedTheExpectedScreen() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickExpecting("minecraft:title")));

    runtime.drain();
    runtime.completePublished(published(5L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertTrue(result.get("accepted").getAsBoolean());
  }

  @Test
  @DisplayName("Fails a click that led to another screen than the expected one")
  void failsAClickThatMissedTheExpectedScreen() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickExpecting("minecraft:inventory")));

    runtime.drain();
    runtime.completePublished(published(5L));

    ApiError error = Assertions.assertInstanceOf(CommandResult.Failed.class, answer.join()).error();
    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, error.code());
    JsonObject condition = error.data().getAsJsonArray("conditions").get(0).getAsJsonObject();
    Assertions.assertEquals("screen", condition.get("condition").getAsString());
    Assertions.assertEquals("minecraft:inventory", condition.get("expected").getAsString());
    Assertions.assertEquals("minecraft:title", condition.get("actual").getAsString());
    Assertions.assertFalse(runtime.awaitsPublication());
  }

  @Test
  @DisplayName("Fails a click that expected the closed screen while a screen stayed open")
  void failsAClickThatExpectedTheClosedScreen() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickExpecting(StateCondition.NO_SCREEN)));

    runtime.drain();
    runtime.completePublished(published(5L));

    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, errorCodeOf(answer.join()));
  }

  @Test
  @DisplayName("Clicks when the required screen is the open one")
  void clicksOnTheRequiredScreen() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickOn("minecraft:title")));

    runtime.drain();
    runtime.completePublished(published(5L));

    Assertions.assertTrue(CommandFixtures.resultOf(answer.join()).get("accepted").getAsBoolean());
    Assertions.assertNotEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Fails a click on another screen than the required one without any input")
  void failsAClickOnAnotherScreenWithoutInput() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickOn("minecraft:inventory")));

    runtime.drain();
    Assertions.assertFalse(answer.isDone());
    runtime.completePublished(published(5L));

    ApiError error = Assertions.assertInstanceOf(CommandResult.Failed.class, answer.join()).error();
    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, error.code());
    Assertions.assertEquals(5L, error.data().get("sequence").getAsLong());
    JsonObject condition = error.data().getAsJsonArray("conditions").get(0).getAsJsonObject();
    Assertions.assertEquals("minecraft:inventory", condition.get("expected").getAsString());
    Assertions.assertEquals("minecraft:title", condition.get("actual").getAsString());
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Fails a click that requires the closed screen while a screen is open")
  void failsAClickThatRequiresTheClosedScreen() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, this.clickOn(StateCondition.NO_SCREEN)));

    runtime.drain();
    runtime.completePublished(published(5L));

    Assertions.assertEquals(ApiErrorCode.ASSERTION_FAILED, errorCodeOf(answer.join()));
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Answers a key binding with the key the client has bound to it")
  void answersAKeyBindingWithTheBoundKey() {
    this.gateway.bindKey(CHAT_BINDING_NAME, KeyNames.glfwCodeOf(CHAT_KEY_NAME));
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, PRESS_CHAT_BINDING));

    runtime.drain();
    runtime.completePublished(published(3L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals(CHAT_KEY_NAME, result.get("key").getAsString());
    Assertions.assertTrue(result.getAsJsonArray("keySharedWith").isEmpty(), result.toString());
    Assertions.assertNotEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Clicks the mouse button a key binding is bound to")
  void clicksTheMouseButtonOfAMouseBinding() {
    this.gateway.bindMouseButton("key.attack", MouseButton.LEFT);
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            this.submit(
                runtime,
                new KeyInputAction(
                    "key.attack",
                    KeyNames.UNKNOWN_GLFW_KEY_CODE,
                    KeySource.BINDING,
                    KeyAction.TAP,
                    List.of(),
                    0)));

    runtime.drain();
    runtime.completePublished(published(3L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals("mouse.left", result.get("key").getAsString());
    Assertions.assertEquals(
        List.of(
            new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), true),
            new InputDelivery.BoundMouseButtonClick(MouseButton.LEFT.code()),
            new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), false)),
        this.gateway.deliveries());
  }

  @Test
  @DisplayName("Names the other bindings that sit on the same key")
  void namesTheBindingsSharingTheKey() {
    this.gateway.bindKey(CHAT_BINDING_NAME, KeyNames.glfwCodeOf(CHAT_KEY_NAME));
    this.gateway.bindKey("command", KeyNames.glfwCodeOf(CHAT_KEY_NAME));
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, PRESS_CHAT_BINDING));

    runtime.drain();
    runtime.completePublished(published(3L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals(
        "command", result.getAsJsonArray("keySharedWith").get(0).getAsString(), result.toString());
  }

  @Test
  @DisplayName("Refuses a key binding the client has not bound")
  void refusesAnUnboundKeyBinding() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(this.submit(runtime, PRESS_CHAT_BINDING));

    runtime.drain();

    Assertions.assertEquals(ApiErrorCode.INVALID_PARAMS, errorCodeOf(answer.join()));
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Holds a GUI answer back until the requested wait ticks passed")
  void waitsForTheRequestedTicks() {
    this.gateway.environment(InputFixtures.screen());
    this.gui = GuiFixtures.screen();
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            this.submit(
                runtime,
                new GuiClickAction(
                    DONE_BUTTON,
                    MouseButton.LEFT,
                    List.of(),
                    1,
                    GuiAction.ANY_SCREEN,
                    GuiClickAction.NO_EXPECTED_SCREEN)));

    runtime.drain();
    runtime.completePublished(published(1L));
    Assertions.assertFalse(answer.isDone());

    runtime.drain();
    runtime.completePublished(published(2L));

    JsonObject result = CommandFixtures.resultOf(answer.join());
    Assertions.assertEquals(2L, result.get("sequenceAfter").getAsLong());
  }

  @Test
  @DisplayName("Denies an action on a multiplayer server before it is queued")
  void deniesOnAMultiplayerServer() {
    ActionRuntime runtime = this.runtime();

    Assertions.assertEquals(
        ApiErrorCode.POLICY_DENIED,
        errorCodeOf(
            runtime.submit(CommandFixtures.context(ConnectionMode.MULTIPLAYER), SELECT_SLOT)));
  }

  @Test
  @DisplayName("Accepts an action on a multiplayer server that consents")
  void acceptsOnAMultiplayerServerWithConsent() {
    ActionRuntime runtime = this.consentedRuntime();

    Assertions.assertInstanceOf(
        CommandResult.Deferred.class,
        runtime.submit(CommandFixtures.context(ConnectionMode.MULTIPLAYER), SELECT_SLOT));
  }

  @Test
  @DisplayName("Denies the chat screen of a multiplayer server when the action runs")
  void deniesTheChatScreenWhenTheActionRuns() {
    this.gateway.environment(InputFixtures.chatScreen(ConnectionMode.MULTIPLAYER));
    ActionRuntime runtime = this.consentedRuntime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            runtime.submit(
                CommandFixtures.context(ConnectionMode.MULTIPLAYER),
                new TextInputAction("hi", false)));

    runtime.drain();

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, errorCodeOf(answer.join()));
    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Refuses an action once the queue is full")
  void refusesAFullQueue() {
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ConfigKey.ACTION_QUEUE_CAPACITY, "1"));
    this.submit(runtime, SELECT_SLOT);

    Assertions.assertEquals(
        ApiErrorCode.QUEUE_FULL, errorCodeOf(this.submit(runtime, SELECT_SLOT)));
  }

  @Test
  @DisplayName("Fails an action that waited past its deadline")
  void failsAnOverdueAction() {
    ActionRuntime runtime =
        this.runtime(ToolkitConfig.DEFAULT.with(ConfigKey.ACTION_DEADLINE_MILLIS, "1"));
    CompletableFuture<CommandResult> answer = this.deferred(this.submit(runtime, SELECT_SLOT));
    this.nanoTime = 2_000_000L;

    runtime.drain();

    Assertions.assertEquals(ApiErrorCode.TIMEOUT, errorCodeOf(answer.join()));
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
  @DisplayName("An explicit mouse release ends the hold, so its lifetime sends no second release")
  void anExplicitMouseReleaseEndsTheHold() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, new MouseButtonAction(MouseButton.LEFT, MouseAction.PRESS, null, null, 2));
    runtime.drain();
    this.submit(
        runtime, new MouseButtonAction(MouseButton.LEFT, MouseAction.RELEASE, null, null, 0));
    runtime.drain();
    Assertions.assertEquals(
        List.of(new InputDelivery.BoundMouseButton(MouseButton.LEFT.code(), false)),
        this.gateway.deliveries().stream()
            .filter(InputDelivery.BoundMouseButton.class::isInstance)
            .filter(delivery -> !((InputDelivery.BoundMouseButton) delivery).pressed())
            .toList());
    this.gateway.deliveries().clear();

    runtime.drain();
    runtime.drain();

    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Drags while a screen mouse button is pressed and stops after its release")
  void dragsUntilTheScreenButtonIsReleased() {
    this.gateway.environment(InputFixtures.screen());
    ActionRuntime runtime = this.runtime();
    ClientAction moveRight = new MouseMoveAction(MoveMode.RELATIVE, 5.0d, 0.0d);
    this.submit(runtime, new MouseButtonAction(MouseButton.LEFT, MouseAction.PRESS, null, null, 0));
    runtime.drain();
    this.submit(runtime, moveRight);
    runtime.drain();
    Assertions.assertTrue(
        this.gateway.deliveries().stream()
            .anyMatch(InputDelivery.ScreenMouseDrag.class::isInstance),
        this.gateway.deliveries().toString());
    this.gateway.deliveries().clear();

    this.submit(
        runtime, new MouseButtonAction(MouseButton.LEFT, MouseAction.RELEASE, null, null, 0));
    runtime.drain();
    this.submit(runtime, moveRight);
    runtime.drain();
    Assertions.assertFalse(
        this.gateway.deliveries().stream()
            .anyMatch(InputDelivery.ScreenMouseDrag.class::isInstance),
        this.gateway.deliveries().toString());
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

    Assertions.assertEquals(ApiErrorCode.POLICY_DENIED, errorCodeOf(answer.join()));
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
    runtime.completePublished(published(1L));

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
    Assertions.assertEquals(ApiErrorCode.CAPABILITY_UNAVAILABLE, errorCodeOf(answer.join()));
  }

  @Test
  @DisplayName("Spreads a turn over the five ticks after it started and answers then")
  void spreadsATurnOverFiveTicks() {
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            this.submit(runtime, new CameraLookAction(MoveMode.RELATIVE, 90.0d, 0.0d, null, 5)));

    for (long tick = 1L; tick <= 5L; tick++) {
      runtime.drain();
      runtime.completePublished(published(tick));
      Assertions.assertFalse(answer.isDone());
    }
    runtime.drain();
    runtime.completePublished(published(6L));

    Assertions.assertInstanceOf(CommandResult.Ok.class, answer.join());
    Assertions.assertEquals(5, this.gateway.deliveries().size());
    Assertions.assertEquals(
        CameraTurn.turnUnitsForDegrees(90.0d),
        this.gateway.deliveries().stream()
            .map(InputDelivery.TurnPlayer.class::cast)
            .mapToDouble(InputDelivery.TurnPlayer::yawTurnUnits)
            .sum(),
        1.0e-9d);
  }

  @Test
  @DisplayName("Moves a turn in every rendered frame between two ticks")
  void movesATurnInEveryRenderedFrame() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, new CameraLookAction(MoveMode.RELATIVE, 90.0d, 0.0d, null, 4));
    runtime.drain();

    runtime.renderFrame(0.25f);
    runtime.renderFrame(0.5f);
    runtime.renderFrame(0.5f);

    Assertions.assertEquals(2, this.gateway.deliveries().size());
    double turnedYawTurnUnits =
        this.gateway.deliveries().stream()
            .map(InputDelivery.TurnPlayer.class::cast)
            .mapToDouble(InputDelivery.TurnPlayer::yawTurnUnits)
            .sum();
    Assertions.assertTrue(turnedYawTurnUnits > 0.0d);
    Assertions.assertTrue(turnedYawTurnUnits < CameraTurn.turnUnitsForDegrees(90.0d) / 8.0d);
  }

  @Test
  @DisplayName("Drops the remaining turn steps of a session that closed")
  void dropsTheTurnStepsOfAClosedSession() {
    ActionRuntime runtime = this.runtime();
    this.submit(runtime, new CameraLookAction(MoveMode.RELATIVE, 90.0d, 0.0d, null, 5));
    runtime.drain();
    this.gateway.deliveries().clear();

    runtime.sessionClosed("s1");
    runtime.drain();

    Assertions.assertEquals(List.of(), this.gateway.deliveries());
  }

  @Test
  @DisplayName("Glides the cursor over four ticks and answers on arrival")
  void glidesTheCursorOverFourTicks() {
    this.gateway.environment(InputFixtures.screen());
    ActionRuntime runtime = this.runtime();
    CompletableFuture<CommandResult> answer =
        this.deferred(
            this.submit(
                runtime,
                new MouseMoveAction(
                    MoveMode.ABSOLUTE, 50.0d, 60.0d, new CursorMotion(4, Easing.LINEAR))));

    for (long tick = 1L; tick <= 3L; tick++) {
      runtime.drain();
      runtime.completePublished(published(tick));
      Assertions.assertFalse(answer.isDone());
    }
    runtime.drain();
    runtime.completePublished(published(4L));

    Assertions.assertInstanceOf(CommandResult.Ok.class, answer.join());
    Assertions.assertEquals(4, this.gateway.deliveries().size());
    Assertions.assertEquals(
        new CursorSnapshot(50.0d, 60.0d, CoordinateSpace.GUI),
        runtime.applyVirtualCursor(RuntimeSnapshot.EMPTY).cursor());
  }

  @Test
  @DisplayName("Finishes a running glide before the next cursor action")
  void finishesARunningGlideBeforeTheNextCursorAction() {
    this.gateway.environment(InputFixtures.screen());
    ActionRuntime runtime = this.runtime();
    this.submit(
        runtime,
        new MouseMoveAction(MoveMode.ABSOLUTE, 50.0d, 60.0d, new CursorMotion(10, Easing.LINEAR)));
    runtime.drain();
    this.submit(runtime, new MouseButtonAction(MouseButton.LEFT, MouseAction.CLICK, null, null, 0));

    runtime.drain();

    List<InputDelivery> deliveries = this.gateway.deliveries();
    int pressIndex =
        deliveries.indexOf(
            new InputDelivery.ScreenMouseButton(50.0d, 60.0d, MouseButton.LEFT.code(), true));
    Assertions.assertEquals(3, pressIndex);
    Assertions.assertEquals(
        new InputDelivery.ScreenMouseMove(50.0d, 60.0d), deliveries.get(pressIndex - 1));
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
    return new ActionRuntime(
        config, this.gateway, this.inspector, () -> false, () -> this.nanoTime);
  }

  private ActionRuntime consentedRuntime() {
    return new ActionRuntime(
        ToolkitConfig.DEFAULT, this.gateway, this.inspector, () -> true, () -> this.nanoTime);
  }

  private ClientAction clickExpecting(String screen) {
    return new GuiClickAction(
        DONE_BUTTON, MouseButton.LEFT, List.of(), 0, GuiAction.ANY_SCREEN, screen);
  }

  private ClientAction clickOn(String screen) {
    return new GuiClickAction(
        DONE_BUTTON, MouseButton.LEFT, List.of(), 0, screen, GuiClickAction.NO_EXPECTED_SCREEN);
  }

  private CommandResult submit(ActionRuntime runtime, ClientAction action) {
    return runtime.submit(CommandFixtures.context(), action);
  }

  private CompletableFuture<CommandResult> deferred(CommandResult result) {
    return Assertions.assertInstanceOf(CommandResult.Deferred.class, result).future();
  }

  private static final class RecordingGateway implements InputGateway {

    private final List<InputDelivery> deliveries = new ArrayList<>();
    private final Map<String, Integer> boundKeyCodes = new HashMap<>();
    private final Map<String, MouseButton> boundMouseButtons = new HashMap<>();
    private InputEnvironment environment = InputFixtures.world();

    @Override
    public InputEnvironment environment() {
      return this.environment;
    }

    @Override
    public KeyBindingResolution resolveKeyBinding(String bindingName) {
      MouseButton mouseButton = this.boundMouseButtons.get(bindingName);
      if (mouseButton != null) {
        return new KeyBindingResolution(KeyNames.UNKNOWN_GLFW_KEY_CODE, mouseButton, List.of());
      }

      int keyCode = this.boundKeyCodes.getOrDefault(bindingName, KeyNames.UNKNOWN_GLFW_KEY_CODE);
      return new KeyBindingResolution(keyCode, null, this.sharedBindings(bindingName, keyCode));
    }

    private List<String> sharedBindings(String bindingName, int keyCode) {
      if (keyCode == KeyNames.UNKNOWN_GLFW_KEY_CODE) {
        return List.of();
      }

      return this.boundKeyCodes.entrySet().stream()
          .filter(bound -> !bound.getKey().equals(bindingName) && bound.getValue() == keyCode)
          .map(Map.Entry::getKey)
          .toList();
    }

    @Override
    public void deliver(InputDelivery delivery) {
      this.deliveries.add(delivery);
    }

    private void environment(InputEnvironment environment) {
      this.environment = environment;
    }

    private void bindKey(String bindingName, int keyCode) {
      this.boundKeyCodes.put(bindingName, keyCode);
    }

    private void bindMouseButton(String bindingName, MouseButton mouseButton) {
      this.boundMouseButtons.put(bindingName, mouseButton);
    }

    private List<InputDelivery> deliveries() {
      return this.deliveries;
    }
  }
}
