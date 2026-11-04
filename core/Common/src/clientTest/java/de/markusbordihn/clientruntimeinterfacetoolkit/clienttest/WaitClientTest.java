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

import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.By;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.ConditionNotMetException;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.Position;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.StatusGetResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.WaitUntilResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class WaitClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String CHAT_SCREEN_ID = "minecraft:chat";
  private static final String CHAT_BINDING = "key.chat";
  private static final String RETURN_TO_GAME_TRANSLATION_KEY = "menu.returnToGame";
  private static final String UNREACHABLE_DIMENSION = "clientruntimeinterfacetoolkit:nowhere";
  private static final String LAST_STATE_MARKER = "last state";
  private static final String CHAT_LINE_PREFIX = "toolkit chat probe ";
  private static final String SPEED_EFFECT = "minecraft:speed";
  private static final String UNKNOWN_COMMAND = "clientruntimeinterfacetoolkit_unknown";

  private static final double UNREACHABLE_HEALTH = 1000.0d;
  private static final double TELEPORT_OFFSET_BLOCKS = 1.0d;
  private static final double TELEPORT_RADIUS_BLOCKS = 0.6d;

  private static final long ELAPSED_TICKS = 5L;
  private static final long UNREACHABLE_TICKS = 1_000L;

  private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(30);
  private static final Duration UNREACHABLE_TIMEOUT = Duration.ofSeconds(2);
  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static void awaitScenarioWorld() {
    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static WaitUntilResult awaitSatisfied(Duration timeout, Until condition) {
    WaitUntilResult result = WaitUntilResult.from(CLIENT.await(timeout, condition));

    Assertions.assertTrue(result.satisfied(), result.toString());

    return result;
  }

  private static ConditionNotMetException timedOut(Until condition) {
    return Assertions.assertThrows(
        ConditionNotMetException.class, () -> CLIENT.await(UNREACHABLE_TIMEOUT, condition));
  }

  private static Optional<ApiErrorCode> timedOutCode(Until condition) {
    CommandFailedException cause =
        Assertions.assertInstanceOf(CommandFailedException.class, timedOut(condition).getCause());

    return cause.errorCode();
  }

  private static WaitUntilResult satisfiedInASecondSession(Until condition, Runnable driver)
      throws InterruptedException {
    CountDownLatch submitted = new CountDownLatch(1);
    try (GameClient waiter = CLIENT.openSession()) {
      Assertions.assertNotEquals(CLIENT.sessionId(), waiter.sessionId());

      CompletableFuture<WaitUntilResult> waiting =
          CompletableFuture.supplyAsync(
              () -> {
                submitted.countDown();

                return WaitUntilResult.from(waiter.await(WAIT_TIMEOUT, condition));
              });

      Assertions.assertTrue(
          submitted.await(OBSERVATION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS),
          "The second session never started to wait.");
      driver.run();

      WaitUntilResult result = waiting.join();

      Assertions.assertTrue(result.satisfied(), result.toString());
      Assertions.assertTrue(result.elapsedMillis() >= 0L, result.toString());

      return result;
    }
  }

  private static void openPauseScreen() {
    Assertions.assertTrue(CLIENT.input().key(Parameters.of("key", KeyNames.KEY_ESCAPE)).accepted());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(PAUSE_SCREEN_ID));
  }

  private static void closeOpenScreen() {
    if (!CLIENT.state().screenGet().screen().open()) {
      return;
    }

    try {
      CLIENT.gui().close();
    } catch (CommandFailedException e) {
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), e.errorCode(), e.getMessage());
    }

    CLIENT.await(OBSERVATION_TIMEOUT, Until.noScreen());
  }

  private static void runChatCommand(String command) {
    submitInChat("/" + command);
  }

  private static void submitInChat(String text) {
    Assertions.assertTrue(CLIENT.input().key(Parameters.of("binding", CHAT_BINDING)).accepted());
    CLIENT.await(OBSERVATION_TIMEOUT, Until.screen(CHAT_SCREEN_ID));

    Assertions.assertTrue(
        CLIENT.gui().type(Parameters.of("text", text).with("submit", true)).accepted());
  }

  private static Position playerPosition() {
    return CLIENT.state().playerGet().player().orElseThrow().position();
  }

  @Test
  @DisplayName("A condition that already holds is answered right away")
  void conditionThatAlreadyHoldsIsAnsweredRightAway() {
    boolean worldLoaded = StatusGetResult.from(CLIENT.status()).worldLoaded();

    WaitUntilResult result = awaitSatisfied(WAIT_TIMEOUT, Until.worldLoaded(worldLoaded));

    Assertions.assertTrue(result.sequence() > 0L, result.toString());
  }

  @Test
  @DisplayName("A wait for loaded resources resolves once the loading overlay is gone")
  void waitForLoadedResourcesResolvesWithoutOverlay() {
    awaitSatisfied(WAIT_TIMEOUT, Until.resourcesLoaded());

    Assertions.assertFalse(CLIENT.state().screenGet().screen().loadingOverlay());
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.TIMEOUT),
        timedOutCode(new Until(Parameters.of().with("resourcesLoaded", false))));
  }

  @Test
  @DisplayName("A wait for elapsed ticks resolves once they passed")
  void waitForElapsedTicksResolvesOnceTheyPassed() {
    long start = CLIENT.state().screenGet().sequence();

    WaitUntilResult result = awaitSatisfied(WAIT_TIMEOUT, Until.ticksElapsed(ELAPSED_TICKS));

    Assertions.assertTrue(result.sequence() - start >= ELAPSED_TICKS - 1, result.toString());
    Assertions.assertEquals(
        Optional.of(ApiErrorCode.TIMEOUT), timedOutCode(Until.ticksElapsed(UNREACHABLE_TICKS)));
  }

  @Test
  @DisplayName("A wait nothing satisfies ends in a timeout naming the last state")
  void waitNothingSatisfiesEndsInATimeout() {
    ConditionNotMetException failure = timedOut(Until.healthAtLeast(UNREACHABLE_HEALTH));

    Assertions.assertEquals(UNREACHABLE_TIMEOUT, failure.timeout());
    Assertions.assertTrue(failure.getMessage().contains(LAST_STATE_MARKER), failure.getMessage());
  }

  @Test
  @DisplayName("Cancelling ends the pending wait of the own session with POLICY_DENIED")
  void cancelEndsThePendingWaitOfTheOwnSession() {
    try (GameClient waiter = CLIENT.openSession()) {
      CompletableFuture<JsonValue> waiting =
          CompletableFuture.supplyAsync(
              () -> waiter.await(WAIT_TIMEOUT, Until.healthAtLeast(UNREACHABLE_HEALTH)));

      CLIENT.awaitValue(
          "the pending wait of the second session cancelled",
          () -> waiter.api().waits().cancel().cancelled(),
          cancelled -> cancelled > 0L,
          OBSERVATION_TIMEOUT);

      CompletionException ended =
          Assertions.assertThrows(
              CompletionException.class,
              () -> waiting.orTimeout(OBSERVATION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS).join());
      CommandFailedException cause =
          Assertions.assertInstanceOf(CommandFailedException.class, ended.getCause());
      Assertions.assertEquals(
          Optional.of(ApiErrorCode.POLICY_DENIED), cause.errorCode(), cause.getMessage());
      Assertions.assertEquals(0L, waiter.api().waits().cancel().cancelled());
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A failed command leaves no wait for its effect pending")
  void failedCommandLeavesNoWaitForItsEffectPending() {
    awaitScenarioWorld();

    Assertions.assertThrows(
        CommandFailedException.class,
        () -> CLIENT.runCommand(UNKNOWN_COMMAND, Until.chatMessage(CHAT_LINE_PREFIX + "never")));

    Assertions.assertEquals(0L, CLIENT.api().waits().cancel().cancelled());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for the dimension of the player holds, another dimension times out")
  void waitForTheDimensionOfThePlayerHolds() {
    awaitScenarioWorld();

    String dimension = CLIENT.state().worldGet().world().orElseThrow().dimension();
    awaitSatisfied(WAIT_TIMEOUT, Until.dimension(dimension));

    ConditionNotMetException failure = timedOut(Until.dimension(UNREACHABLE_DIMENSION));

    Assertions.assertTrue(failure.getMessage().contains(dimension), failure.getMessage());
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for rendered chunks and the crosshair target holds in the scenario world")
  void waitForRenderedChunksAndTargetKindHolds() {
    awaitScenarioWorld();

    awaitSatisfied(WAIT_TIMEOUT, Until.chunksRendered());
    Assertions.assertTrue(CLIENT.state().worldGet().world().orElseThrow().chunksRendered());

    String targetKind = CLIENT.state().targetGet().target().orElseThrow().type();
    awaitSatisfied(WAIT_TIMEOUT, Until.targetKind(targetKind));
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for the pause screen resolves once the screen opens")
  void waitForThePauseScreenResolvesOnceTheScreenOpens() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();

    try {
      satisfiedInASecondSession(Until.screen(PAUSE_SCREEN_ID), WaitClientTest::openPauseScreen);
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for a widget of the pause screen resolves once the screen opens")
  void waitForAWidgetOfThePauseScreenResolves() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();

    try {
      satisfiedInASecondSession(
          Until.widgetPresent(By.translationKey(RETURN_TO_GAME_TRANSLATION_KEY)),
          WaitClientTest::openPauseScreen);
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for a position resolves once the player was teleported")
  void waitForAPositionResolvesOnceThePlayerWasTeleported() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();

    Position start = playerPosition();
    Until arrived =
        Until.positionWithin(
            start.x() + TELEPORT_OFFSET_BLOCKS, start.y(), start.z(), TELEPORT_RADIUS_BLOCKS);

    try {
      satisfiedInASecondSession(
          arrived, () -> runChatCommand(ClientScenarios.STEP_FORWARD_COMMAND));
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for a chat message resolves once the line arrives in the chat")
  void waitForAChatMessageResolvesOnceTheLineArrives() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();
    String line = CHAT_LINE_PREFIX + System.nanoTime();

    try {
      satisfiedInASecondSession(Until.chatMessage(line), () -> submitInChat(line));
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for a chat message resolves once a system message arrives in the chat")
  void waitForAChatMessageResolvesOnceASystemMessageArrives() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();
    String line = CHAT_LINE_PREFIX + System.nanoTime();

    try {
      satisfiedInASecondSession(
          Until.chatMessage(line), () -> runChatCommand("tellraw @s \"" + line + "\""));
    } finally {
      closeOpenScreen();
    }
  }

  @Test
  @EnabledInScenario(ScenarioRequirement.INPUT)
  @DisplayName("A wait for a player effect resolves once given and once cleared again")
  void waitForAPlayerEffectResolvesOnceGivenAndCleared() throws InterruptedException {
    awaitScenarioWorld();
    closeOpenScreen();

    try {
      satisfiedInASecondSession(
          Until.playerEffect(SPEED_EFFECT),
          () -> runChatCommand("effect give @s " + SPEED_EFFECT + " 30 0 true"));
      closeOpenScreen();
      satisfiedInASecondSession(
          Until.playerEffectAbsent(SPEED_EFFECT),
          () -> runChatCommand("effect clear @s " + SPEED_EFFECT));
    } finally {
      closeOpenScreen();
    }
  }
}
