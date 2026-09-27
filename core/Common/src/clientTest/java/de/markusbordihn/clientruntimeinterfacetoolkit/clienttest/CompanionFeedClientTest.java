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

import de.markusbordihn.clientruntimeinterfacetoolkit.companion.CompanionFeedService;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.action.CameraLookAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventFamily;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.input.MoveMode;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EventRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CompanionState;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.CompanionSubscribeResult;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CompanionFeedClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PARAMETER_RATE_PER_SECOND = "ratePerSecond";
  private static final String PARAMETER_FAMILIES = "families";
  private static final String PARAMETER_MODE = "mode";
  private static final String PARAMETER_YAW = "yaw";
  private static final String PARAMETER_PITCH = "pitch";
  private static final String PARAMETER_TICKS = "ticks";

  private static final long RATE_PER_SECOND = 2L;
  private static final long RATE_BEYOND_THE_CAP = 1000L;
  private static final double GROUND_PITCH_DEGREES = 45.0d;
  private static final double SWEEP_DEGREES = 360.0d;
  private static final long TOLERATED_EXTRA_FRAMES = 2L;
  private static final long MINIMUM_OBSERVED_FRAMES = 2L;

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration SILENCE_TIMEOUT = Duration.ofSeconds(3);
  private static final Duration SWEEP_DURATION =
      Duration.ofMillis(CameraLookAction.MAX_TICKS * 1000L / 20L);

  private static CompanionSubscribeResult subscribe(long ratePerSecond) {
    return CLIENT
        .companion()
        .subscribe(Parameters.of().with(PARAMETER_RATE_PER_SECOND, ratePerSecond));
  }

  private static long maximumRatePerSecond() {
    return CLIENT.api().status().get().limits().companionFeedMaxRatePerSecond();
  }

  private static void lookAtTheGround() {
    CLIENT
        .camera()
        .look(
            Parameters.of(PARAMETER_MODE, MoveMode.ABSOLUTE.wireName())
                .with(PARAMETER_YAW, 0.0d)
                .with(PARAMETER_PITCH, GROUND_PITCH_DEGREES));
  }

  private static void sweepAround() {
    CLIENT
        .camera()
        .look(
            Parameters.of(PARAMETER_MODE, MoveMode.RELATIVE.wireName())
                .with(PARAMETER_YAW, SWEEP_DEGREES)
                .with(PARAMETER_TICKS, CameraLookAction.MAX_TICKS));
  }

  private static List<RuntimeEvent> collectDuringSweep(EventRecorder events) {
    sweepAround();
    sleep(SWEEP_DURATION);

    return events.recorded().stream()
        .filter(event -> event.name().equals(EventName.COMPANION_STATE.wireName()))
        .toList();
  }

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static void sleep(Duration duration) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while watching the companion feed.", e);
    }
  }

  @AfterEach
  void endEveryFeedAndSubscription() {
    CLIENT.companion().unsubscribe();
    CLIENT.events().unsubscribe();
  }

  @Test
  @DisplayName("Subscribing answers with the companion event, the rate and the queue capacity")
  void subscribingAnswersWithEventRateAndCapacity() {
    CompanionSubscribeResult result = subscribe(RATE_PER_SECOND);

    Assertions.assertEquals(EventName.COMPANION_STATE.wireName(), result.event());
    Assertions.assertEquals(RATE_PER_SECOND, result.ratePerSecond());
    Assertions.assertTrue(result.queueCapacity() > 0L, result.toString());
  }

  @Test
  @DisplayName("Subscribing without a rate falls back to the default rate")
  void subscribingWithoutRateFallsBackToTheDefault() {
    CompanionSubscribeResult result = CLIENT.companion().subscribe();

    Assertions.assertEquals(CompanionFeedService.DEFAULT_RATE_PER_SECOND, result.ratePerSecond());
  }

  @Test
  @DisplayName("A rate above the cap is clamped and the cap is the one the status reports")
  void rateAboveTheCapIsClamped() {
    long cap = maximumRatePerSecond();
    CompanionSubscribeResult result = subscribe(RATE_BEYOND_THE_CAP);

    Assertions.assertEquals(cap, result.ratePerSecond());
  }

  @Test
  @DisplayName("A rate below one frame per second is refused")
  void rateBelowOneFrameIsRefused() {
    CommandFailedException refused =
        Assertions.assertThrows(CommandFailedException.class, () -> subscribe(0L));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
  }

  @Test
  @DisplayName("The feed stays within the requested rate while the scene keeps changing")
  void feedStaysWithinTheRequestedRate() {
    assumeInputScenario();
    lookAtTheGround();
    subscribe(RATE_PER_SECOND);

    try (EventRecorder events = CLIENT.record()) {
      List<RuntimeEvent> frames = collectDuringSweep(events);
      long allowed =
          RATE_PER_SECOND * SWEEP_DURATION.toMillis() / 1000L + 1L + TOLERATED_EXTRA_FRAMES;

      Assertions.assertTrue(
          frames.size() <= allowed,
          "The feed sent " + frames.size() + " frames, at most " + allowed + " were allowed.");
      Assertions.assertTrue(
          frames.size() >= MINIMUM_OBSERVED_FRAMES,
          "The feed sent only " + frames.size() + " frames although the camera kept turning.");
    }
  }

  @Test
  @DisplayName("A companion frame carries the screen and the own player of the session")
  void companionFrameCarriesScreenAndOwnPlayer() {
    assumeInputScenario();
    lookAtTheGround();
    subscribe(maximumRatePerSecond());

    try (EventRecorder events = CLIENT.record()) {
      sweepAround();

      RuntimeEvent frame = events.await(EventName.COMPANION_STATE.wireName(), OBSERVATION_TIMEOUT);
      CompanionState state = CompanionState.from(frame.data());

      Assertions.assertTrue(frame.gameTick() > 0L, frame.toString());
      Assertions.assertTrue(state.dimension().isPresent(), state.toString());
      Assertions.assertTrue(state.vitals().isPresent(), state.toString());
      Assertions.assertTrue(state.profile().isPresent(), state.toString());
    }
  }

  @Test
  @DisplayName("An ordinary event subscription does not end the companion feed")
  void ordinaryEventSubscriptionDoesNotEndTheFeed() {
    assumeInputScenario();
    lookAtTheGround();
    subscribe(maximumRatePerSecond());

    CLIENT
        .events()
        .subscribe(
            Parameters.of()
                .withStrings(PARAMETER_FAMILIES, List.of(EventFamily.SCREEN.wireName())));

    try (EventRecorder events = CLIENT.record()) {
      sweepAround();

      Assertions.assertNotNull(
          events.await(EventName.COMPANION_STATE.wireName(), OBSERVATION_TIMEOUT));
    }
  }

  @Test
  @DisplayName("Unsubscribing ends the feed")
  void unsubscribingEndsTheFeed() {
    assumeInputScenario();
    lookAtTheGround();
    subscribe(maximumRatePerSecond());

    Assertions.assertEquals(
        EventName.COMPANION_STATE.wireName(), CLIENT.companion().unsubscribe().event());

    try (EventRecorder events = CLIENT.record()) {
      sweepAround();

      Assertions.assertTrue(
          events.poll(EventName.COMPANION_STATE.wireName(), SILENCE_TIMEOUT).isEmpty(),
          "The feed kept sending after companion.unsubscribe.");
    }
  }

  @Test
  @DisplayName("The companion family cannot be subscribed with events.subscribe")
  void companionFamilyCannotBeSubscribedWithEvents() {
    Parameters parameters =
        Parameters.of().withStrings(PARAMETER_FAMILIES, List.of(EventFamily.COMPANION.wireName()));
    CommandFailedException refused =
        Assertions.assertThrows(
            CommandFailedException.class, () -> CLIENT.events().subscribe(parameters));

    Assertions.assertEquals(
        Optional.of(ApiErrorCode.INVALID_PARAMS), refused.errorCode(), refused.getMessage());
  }
}
