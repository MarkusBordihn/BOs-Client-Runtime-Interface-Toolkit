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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.event.EventName;
import de.markusbordihn.clientruntimeinterfacetoolkit.input.KeyNames;
import de.markusbordihn.clientruntimeinterfacetoolkit.scenario.ClientScenarios;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.EventRecorder;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClientExtension;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.Parameters;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.transport.RuntimeEvent;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport.CommandFailedException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.parallel.ResourceLock;

@ResourceLock(GameClientExtension.RESOURCE_KEY)
class MultiClientClientTest {

  @RegisterExtension
  static final GameClientExtension CLIENT = GameClientExtension.attachIfAvailable();

  private static final String PAUSE_SCREEN_ID = "minecraft:pause";
  private static final String SCREEN_CHANGED = EventName.SCREEN_CHANGED.wireName();
  private static final String FIELD_TO = "to";
  private static final String FIELD_ID = "id";

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(3);
  private static final Duration OBSERVATION_TIMEOUT = Duration.ofSeconds(15);

  private static void assumeInputScenario() {
    Assumptions.assumeTrue(
        ClientScenarios.INPUT.equals(ClientScenarios.requested()),
        "The input client test scenario is not running, start it with -D"
            + ClientScenarios.SCENARIO_PROPERTY
            + "="
            + ClientScenarios.INPUT.id());

    CLIENT.await(SCENARIO_TIMEOUT, Until.worldLoaded(true), Until.playerAvailable(true));
  }

  private static boolean opensScreen(RuntimeEvent event, String screenId) {
    if (!SCREEN_CHANGED.equals(event.name())) {
      return false;
    }

    return event
        .data()
        .find(FIELD_TO)
        .flatMap(screen -> screen.optionalString(FIELD_ID))
        .filter(screenId::equals)
        .isPresent();
  }

  private static void openPauseScreen() {
    CLIENT.input().key(Parameters.of("key", KeyNames.KEY_ESCAPE));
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

  @AfterEach
  void endEverySubscription() {
    if (!ClientScenarios.INPUT.equals(ClientScenarios.requested())) {
      return;
    }

    CLIENT.events().unsubscribe();
    closeOpenScreen();
  }

  @Test
  @DisplayName("A second session watches the screen the first session opens")
  void aSecondSessionWatchesTheScreenTheFirstSessionOpens() throws InterruptedException {
    assumeInputScenario();
    closeOpenScreen();

    CountDownLatch pauseScreenSeen = new CountDownLatch(1);
    try (GameClient observer = CLIENT.openSession()) {
      observer.subscribe(SCREEN_CHANGED);
      observer.onEvent(
          event -> {
            if (opensScreen(event, PAUSE_SCREEN_ID)) {
              pauseScreenSeen.countDown();
            }
          });

      openPauseScreen();

      Assertions.assertTrue(
          pauseScreenSeen.await(OBSERVATION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS),
          "The second session never saw the screen the first session opened.");
    }
  }

  @Test
  @DisplayName("Closing the second session leaves the first session subscribed")
  void closingTheSecondSessionLeavesTheFirstSessionSubscribed() {
    assumeInputScenario();
    closeOpenScreen();

    CLIENT.subscribe(SCREEN_CHANGED);
    try (EventRecorder events = CLIENT.record()) {
      GameClient observer = CLIENT.openSession();
      observer.subscribe(SCREEN_CHANGED);
      observer.close();

      openPauseScreen();

      Optional<RuntimeEvent> received =
          events.poll(event -> opensScreen(event, PAUSE_SCREEN_ID), OBSERVATION_TIMEOUT);
      Assertions.assertTrue(
          received.isPresent(), "Closing the second session ended the first session's events.");
    }
  }
}
